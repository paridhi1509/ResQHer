package com.resqher.safety.services;

import android.app.ActivityManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Build;
import android.os.IBinder;
import android.os.SystemClock;
import android.util.Log;

import androidx.core.app.NotificationCompat;

import com.resqher.safety.MainActivity;
import com.resqher.safety.R;
import com.resqher.safety.activities.SOSActivity;
import com.resqher.safety.utils.ShakeToSOSHelper;

import java.util.List;

public class ShakeDetectionService extends Service implements SensorEventListener {
    private static final String TAG = "ShakeDetectionService";

    public static final String ACTION_SHAKE_DETECTED = "com.resqher.safety.ACTION_SHAKE_DETECTED";
    public static final String EXTRA_START_COUNTDOWN_IMMEDIATELY = "start_countdown_immediately";

    private static final String CHANNEL_ID = "ShakeDetectionChannel";
    private static final int NOTIFICATION_ID = 1002;
    private static final int SHAKE_ALERT_NOTIFICATION_ID = 1003;
    private static final float SHAKE_THRESHOLD_G = 2.0f;
    private static final long SHAKE_DEBOUNCE_MS = 400;
    private static final long SHAKE_TRIGGER_COOLDOWN_MS = 3500;

    private SensorManager sensorManager;
    private Sensor accelerometer;
    private long lastShakeAt = 0L;
    private long lastTriggerAt = 0L;

    @Override
    public void onCreate() {
        super.onCreate();

        sensorManager = (SensorManager) getSystemService(SENSOR_SERVICE);
        accelerometer = sensorManager != null
                ? sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
                : null;

        createNotificationChannel();
        Notification notification = createNotification();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            );
        } else {
            startForeground(NOTIFICATION_ID, notification);
        }
        startShakeDetection();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (!ShakeToSOSHelper.isEnabled(this)) {
            stopSelf();
            return START_NOT_STICKY;
        }

        startShakeDetection();
        return START_STICKY;
    }

    private void startShakeDetection() {
        if (sensorManager != null && accelerometer != null) {
            sensorManager.unregisterListener(this);
            sensorManager.registerListener(this, accelerometer, SensorManager.SENSOR_DELAY_GAME);
        }
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        if (event.sensor.getType() != Sensor.TYPE_ACCELEROMETER) {
            return;
        }

        if (!ShakeToSOSHelper.isEnabled(this)) {
            return;
        }

        float x = event.values[0];
        float y = event.values[1];
        float z = event.values[2];
        float gForce = (float) Math.sqrt(x * x + y * y + z * z) / SensorManager.GRAVITY_EARTH;

        long now = SystemClock.elapsedRealtime();
        if (gForce > SHAKE_THRESHOLD_G && now - lastShakeAt > SHAKE_DEBOUNCE_MS) {
            lastShakeAt = now;
            triggerShakeActionIfAllowed(now);
        }
    }

    private void triggerShakeActionIfAllowed(long now) {
        if (now - lastTriggerAt < SHAKE_TRIGGER_COOLDOWN_MS) {
            return;
        }

        lastTriggerAt = now;
        boolean appInForeground = isAppInForeground();
        Log.d(TAG, "Shake trigger accepted. appInForeground=" + appInForeground);

        if (appInForeground) {
            sendBroadcast(new Intent(ACTION_SHAKE_DETECTED));
        }

        if (!appInForeground) {
            showShakeDetectedNotification();
        }

        launchSOSActivity();
    }

    private void launchSOSActivity() {
        Intent intent = new Intent(this, SOSActivity.class);
        intent.putExtra(EXTRA_START_COUNTDOWN_IMMEDIATELY, true);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        try {
            startActivity(intent);
            Log.d(TAG, "SOS activity launch intent sent.");
        } catch (Exception ex) {
            Log.e(TAG, "Unable to open SOS activity from service", ex);
        }
    }

    private void showShakeDetectedNotification() {
        Intent sosIntent = new Intent(this, SOSActivity.class);
        sosIntent.putExtra(EXTRA_START_COUNTDOWN_IMMEDIATELY, true);
        sosIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);

        PendingIntent pendingIntent = PendingIntent.getActivity(
                this,
                1,
                sosIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        Notification notification = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_launcher)
                .setContentTitle("Shake detected")
                .setContentText("Tap to open SOS now")
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_ALARM)
                .setAutoCancel(true)
                .setContentIntent(pendingIntent)
                .build();

        NotificationManager manager = getSystemService(NotificationManager.class);
        if (manager != null) {
            manager.notify(SHAKE_ALERT_NOTIFICATION_ID, notification);
        }
    }

    private boolean isAppInForeground() {
        ActivityManager activityManager = (ActivityManager) getSystemService(ACTIVITY_SERVICE);
        if (activityManager == null) {
            return false;
        }

        List<ActivityManager.RunningAppProcessInfo> appProcesses = activityManager.getRunningAppProcesses();
        if (appProcesses == null) {
            return false;
        }

        for (ActivityManager.RunningAppProcessInfo processInfo : appProcesses) {
            if (!getPackageName().equals(processInfo.processName)) {
                continue;
            }

            int importance = processInfo.importance;
            return importance == ActivityManager.RunningAppProcessInfo.IMPORTANCE_FOREGROUND
                    || importance == ActivityManager.RunningAppProcessInfo.IMPORTANCE_VISIBLE;
        }

        return false;
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    getString(R.string.shake_detection_channel_name),
                    NotificationManager.IMPORTANCE_LOW
            );
            channel.setDescription(getString(R.string.shake_detection_channel_desc));
            NotificationManager manager = getSystemService(NotificationManager.class);
            if (manager != null) {
                manager.createNotificationChannel(channel);
            }
        }
    }

    private Notification createNotification() {
        Intent notificationIntent = new Intent(this, MainActivity.class);
        PendingIntent pendingIntent = PendingIntent.getActivity(
                this,
                0,
                notificationIntent,
                PendingIntent.FLAG_IMMUTABLE
        );

        return new NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle(getString(R.string.shake_detection_notif_title))
                .setContentText(getString(R.string.shake_detection_notif_text))
                .setSmallIcon(R.drawable.ic_launcher)
                .setContentIntent(pendingIntent)
                .setOngoing(true)
                .build();
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
        // No-op
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        if (sensorManager != null) {
            sensorManager.unregisterListener(this);
        }
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
