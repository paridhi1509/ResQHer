package com.resqher.safety.utils;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.SystemClock;
import android.widget.Toast;

import com.resqher.safety.activities.SOSActivity;
import com.resqher.safety.services.ShakeDetectionService;

public class ShakeToSOSHelper implements SensorEventListener {

    public interface OnShakeDetectedListener {
        void onShakeDetected();
    }

    private static final float SHAKE_THRESHOLD_G = 2.0f;
    private static final long SHAKE_DEBOUNCE_MS = 400;
    private static final long SOS_TRIGGER_COOLDOWN_MS = 3500;
    private static final String PREFS_NAME = "resqher_settings";
    private static final String KEY_SHAKE_TO_SOS_ENABLED = "shake_to_sos_enabled";

    private static long lastSOSTriggerAt = 0L;

    private final Activity activity;
    private final SensorManager sensorManager;
    private final Sensor accelerometer;
    private final OnShakeDetectedListener onShakeDetectedListener;
    private long lastShakeAt = 0L;

    public ShakeToSOSHelper(Activity activity) {
        this(activity, null);
    }

    public ShakeToSOSHelper(Activity activity, OnShakeDetectedListener onShakeDetectedListener) {
        this.activity = activity;
        this.onShakeDetectedListener = onShakeDetectedListener;
        sensorManager = (SensorManager) activity.getSystemService(Activity.SENSOR_SERVICE);
        accelerometer = sensorManager != null
                ? sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
                : null;
    }

    public void start() {
        if (!isEnabled(activity)) {
            stop();
            return;
        }

        if (sensorManager != null && accelerometer != null) {
            sensorManager.registerListener(this, accelerometer, SensorManager.SENSOR_DELAY_GAME);
        }
    }

    public void stop() {
        if (sensorManager != null) {
            sensorManager.unregisterListener(this);
        }
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        if (event.sensor.getType() != Sensor.TYPE_ACCELEROMETER) {
            return;
        }

        if (!isEnabled(activity)) {
            return;
        }

        float x = event.values[0];
        float y = event.values[1];
        float z = event.values[2];
        float gForce = (float) Math.sqrt(x * x + y * y + z * z) / SensorManager.GRAVITY_EARTH;

        long now = SystemClock.elapsedRealtime();
        if (gForce > SHAKE_THRESHOLD_G && now - lastShakeAt > SHAKE_DEBOUNCE_MS) {
            lastShakeAt = now;
            triggerSOSIfAllowed(now);
        }
    }

    private void triggerSOSIfAllowed(long now) {
        if (now - lastSOSTriggerAt < SOS_TRIGGER_COOLDOWN_MS) {
            return;
        }

        lastSOSTriggerAt = now;
        if (onShakeDetectedListener != null) {
            onShakeDetectedListener.onShakeDetected();
            return;
        }

        Toast.makeText(activity, "Shake detected. Opening SOS...", Toast.LENGTH_SHORT).show();
        Intent sosIntent = new Intent(activity, SOSActivity.class);
        sosIntent.putExtra(ShakeDetectionService.EXTRA_START_COUNTDOWN_IMMEDIATELY, true);
        sosIntent.addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        activity.startActivity(sosIntent);
    }

    public static boolean isEnabled(Context context) {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getBoolean(KEY_SHAKE_TO_SOS_ENABLED, true);
    }

    public static void setEnabled(Context context, boolean enabled) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putBoolean(KEY_SHAKE_TO_SOS_ENABLED, enabled)
                .apply();
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
        // No-op
    }
}