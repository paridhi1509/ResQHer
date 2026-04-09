package com.resqher.safety;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Build;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.TypedValue;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SwitchCompat;
import androidx.cardview.widget.CardView;
import androidx.core.content.ContextCompat;

import com.resqher.safety.activities.EmergencyContactsActivity;
import com.resqher.safety.activities.HelplineActivity;
import com.resqher.safety.activities.LegalRightsActivity;
import com.resqher.safety.activities.SOSActivity;
import com.resqher.safety.activities.SafetyTipsActivity;
import com.resqher.safety.services.ShakeDetectionService;
import com.resqher.safety.utils.LocationHelper;
import com.resqher.safety.utils.PermissionManager;
import com.resqher.safety.utils.ShakeToSOSHelper;

public class MainActivity extends AppCompatActivity {

    private CardView sosCard, contactsCard, helplineCard, safetyTipsCard, legalRightsCard;
    private CardView quickCallPoliceCard, quickShareLocationCard, quickAlertContactsCard;
    private SwitchCompat shakeSosToggle;
    private LocationHelper locationHelper;
    private boolean isShakeReceiverRegistered = false;

    private final BroadcastReceiver shakeDetectedReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            if (intent != null && ShakeDetectionService.ACTION_SHAKE_DETECTED.equals(intent.getAction())) {
                highlightSosActionFromShake();
                Toast.makeText(MainActivity.this, "Shake detected. Tap SOS to confirm.", Toast.LENGTH_SHORT).show();
            }
        }
    };

    private static final String POLICE_NUMBER = "100";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        locationHelper = new LocationHelper(this);
        bindViews();
        ensurePermissions();
        wireClickListeners();
        setupShakeToggle();
    }

    private void bindViews() {
        sosCard = findViewById(R.id.sosCard);
        contactsCard = findViewById(R.id.contactsCard);
        helplineCard = findViewById(R.id.helplineCard);
        safetyTipsCard = findViewById(R.id.safetyTipsCard);
        legalRightsCard = findViewById(R.id.legalRightsCard);
        quickCallPoliceCard = findViewById(R.id.quickCallPoliceCard);
        quickShareLocationCard = findViewById(R.id.quickShareLocationCard);
        quickAlertContactsCard = findViewById(R.id.quickAlertContactsCard);
        shakeSosToggle = findViewById(R.id.shakeSosToggle);
    }

    private void setupShakeToggle() {
        if (shakeSosToggle == null) {
            return;
        }

        boolean isEnabled = ShakeToSOSHelper.isEnabled(this);
        shakeSosToggle.setChecked(isEnabled);
        updateShakeServiceState(isEnabled);

        shakeSosToggle.setOnCheckedChangeListener((buttonView, checked) -> {
            ShakeToSOSHelper.setEnabled(this, checked);
            updateShakeServiceState(checked);
            if (checked) {
                Toast.makeText(this, "Shake-to-SOS enabled in background", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, "Shake-to-SOS disabled", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void updateShakeServiceState(boolean enabled) {
        Intent serviceIntent = new Intent(this, ShakeDetectionService.class);
        if (enabled) {
            ContextCompat.startForegroundService(this, serviceIntent);
        } else {
            stopService(serviceIntent);
        }
    }

    private void ensurePermissions() {
        if (!PermissionManager.checkPermissions(this)) {
            PermissionManager.requestPermissions(this);
        }
    }

    private void wireClickListeners() {
        sosCard.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, SOSActivity.class);
            startActivity(intent);
        });

        contactsCard.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, EmergencyContactsActivity.class);
            startActivity(intent);
        });

        helplineCard.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, HelplineActivity.class);
            startActivity(intent);
        });

        safetyTipsCard.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, SafetyTipsActivity.class);
            startActivity(intent);
        });

        legalRightsCard.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, LegalRightsActivity.class);
            startActivity(intent);
        });

        quickCallPoliceCard.setOnClickListener(v -> callPolice());
        quickShareLocationCard.setOnClickListener(v -> shareCurrentLocation());
        quickAlertContactsCard.setOnClickListener(v -> openSosScreen());
    }

    private void callPolice() {
        if (!PermissionManager.hasCallPermission(this)) {
            Toast.makeText(this, "Call permission required", Toast.LENGTH_SHORT).show();
            PermissionManager.requestPermissions(this);
            return;
        }

        Intent callIntent = new Intent(Intent.ACTION_CALL);
        callIntent.setData(Uri.parse("tel:" + POLICE_NUMBER));
        startActivity(callIntent);
    }

    private void shareCurrentLocation() {
        if (!PermissionManager.hasLocationPermission(this)) {
            Toast.makeText(this, "Location permission required", Toast.LENGTH_SHORT).show();
            PermissionManager.requestPermissions(this);
            return;
        }

        Toast.makeText(this, "Fetching location...", Toast.LENGTH_SHORT).show();
        locationHelper.getCurrentLocation(new LocationHelper.LocationCallback() {
            @Override
            public void onLocationReceived(String location, double latitude, double longitude) {
                String shareMessage = "My current location:\n" + location +
                        "\n\nShared from ResQHer";

                Intent shareIntent = new Intent(Intent.ACTION_SEND);
                shareIntent.setType("text/plain");
                shareIntent.putExtra(Intent.EXTRA_TEXT, shareMessage);

                startActivity(Intent.createChooser(shareIntent, "Share location via"));
            }

            @Override
            public void onLocationError(String error) {
                Toast.makeText(MainActivity.this, "Unable to get location", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void openSosScreen() {
        Intent intent = new Intent(MainActivity.this, SOSActivity.class);
        startActivity(intent);
    }

    private void highlightSosActionFromShake() {
        if (sosCard == null) {
            return;
        }

        sosCard.requestFocus();
        sosCard.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
        sosCard.announceForAccessibility("Shake detected. SOS focused. Tap to continue.");

        sosCard.animate()
                .scaleX(1.03f)
                .scaleY(1.03f)
                .setDuration(140)
                .withEndAction(() -> sosCard.animate()
                        .scaleX(1f)
                        .scaleY(1f)
                        .setDuration(180)
                        .start())
                .start();

        float originalElevation = sosCard.getCardElevation();
        float highlightElevation = originalElevation + TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            8f,
            getResources().getDisplayMetrics()
        );
        sosCard.setCardElevation(highlightElevation);
        new Handler(Looper.getMainLooper()).postDelayed(
                () -> sosCard.setCardElevation(originalElevation),
                900
        );
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == PermissionManager.PERMISSION_REQUEST_CODE) {
            if (PermissionManager.checkPermissions(this)) {
                Toast.makeText(this, "All permissions granted", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, "Some permissions are required for full functionality",
                        Toast.LENGTH_LONG).show();
            }
        }
    }

    @Override
    protected void onResume() {
        super.onResume();

        if (!isShakeReceiverRegistered) {
            IntentFilter filter = new IntentFilter(ShakeDetectionService.ACTION_SHAKE_DETECTED);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                registerReceiver(shakeDetectedReceiver, filter, Context.RECEIVER_NOT_EXPORTED);
            } else {
                registerReceiver(shakeDetectedReceiver, filter);
            }
            isShakeReceiverRegistered = true;
        }

        if (ShakeToSOSHelper.isEnabled(this)) {
            updateShakeServiceState(true);
        }
    }

    @Override
    protected void onPause() {
        if (isShakeReceiverRegistered) {
            unregisterReceiver(shakeDetectedReceiver);
            isShakeReceiverRegistered = false;
        }
        super.onPause();
    }
}
