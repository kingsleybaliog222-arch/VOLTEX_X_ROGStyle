package com.voltex.gaming;

import android.app.Activity;
import android.app.ActivityManager;
import android.os.Bundle;
import android.os.BatteryManager;
import android.os.Build;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import rikka.shizuku.Shizuku;

public class MainActivity extends Activity {

    private static final int REQUEST_CODE = 1001;

    private TextView deviceInfo;
    private TextView performanceInfo;
    private TextView shizukuStatus;

    private final Shizuku.OnRequestPermissionResultListener
            permissionListener = (requestCode, grantResult) -> {

        if (requestCode == REQUEST_CODE) {
            updateShizukuStatus();

            Toast.makeText(
                    this,
                    grantResult == PackageManager.PERMISSION_GRANTED
                            ? "Shizuku permission granted!"
                            : "Shizuku permission denied",
                    Toast.LENGTH_SHORT
            ).show();
        }
    };

    private final Shizuku.OnBinderReceivedListener binderReceived =
            this::updateShizukuStatus;

    private final Shizuku.OnBinderDeadListener binderDead =
            this::updateShizukuStatus;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        deviceInfo = findViewById(R.id.deviceInfo);
        performanceInfo = findViewById(R.id.performanceInfo);
        shizukuStatus = findViewById(R.id.shizukuStatus);

        Button boostButton = findViewById(R.id.boostButton);
        Button shizukuButton = findViewById(R.id.shizukuButton);

        Shizuku.addRequestPermissionResultListener(
                permissionListener
        );

        Shizuku.addBinderReceivedListener(binderReceived);
        Shizuku.addBinderDeadListener(binderDead);

        loadDeviceInfo();
        loadPerformanceInfo();
        updateShizukuStatus();

        boostButton.setOnClickListener(v ->
                Toast.makeText(
                        this,
                        "Turbo engine is coming in the next update!",
                        Toast.LENGTH_SHORT
                ).show()
        );

        shizukuButton.setOnClickListener(v ->
                connectShizuku()
        );
    }

    private void loadDeviceInfo() {
        String model = Build.MODEL;
        String manufacturer = Build.MANUFACTURER;
        String androidVersion = Build.VERSION.RELEASE;

        deviceInfo.setText(
                manufacturer.toUpperCase() + " " + model
                        + "\nAndroid " + androidVersion
                        + "\nVOLTEX ENGINE V1"
        );
    }

    private void loadPerformanceInfo() {

        ActivityManager manager =
                (ActivityManager) getSystemService(
                        Context.ACTIVITY_SERVICE
                );

        ActivityManager.MemoryInfo memory =
                new ActivityManager.MemoryInfo();

        manager.getMemoryInfo(memory);

        long totalRam = memory.totalMem / (1024 * 1024);
        long availableRam = memory.availMem / (1024 * 1024);

        int cores = Runtime.getRuntime()
                .availableProcessors();

        Intent battery = registerReceiver(
                null,
                new IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        );

        String batteryText = "Unavailable";

        if (battery != null) {
            int temperature = battery.getIntExtra(
                    BatteryManager.EXTRA_TEMPERATURE, -1
            );

            if (temperature >= 0) {
                batteryText = (temperature / 10.0) + " °C";
            }
        }

        performanceInfo.setText(
                "TOTAL RAM: " + totalRam + " MB"
                + "\nAVAILABLE RAM: " + availableRam + " MB"
                + "\nCPU CORES: " + cores
                + "\nBATTERY TEMPERATURE: " + batteryText
        );
    }

    private void updateShizukuStatus() {

        if (!Shizuku.pingBinder()) {
            shizukuStatus.setText("● DISCONNECTED");
            shizukuStatus.setTextColor(
                    getColor(R.color.voltex_red)
            );
            return;
        }

        if (Shizuku.isPreV11()) {
            shizukuStatus.setText(
                    "● UNSUPPORTED SHIZUKU VERSION"
            );
            return;
        }

        if (Shizuku.checkSelfPermission()
                == PackageManager.PERMISSION_GRANTED) {

            shizukuStatus.setText("● CONNECTED - AUTHORIZED");
            shizukuStatus.setTextColor(
                    getColor(R.color.voltex_green)
            );

        } else {
            shizukuStatus.setText(
                    "● CONNECTED - PERMISSION REQUIRED"
            );
            shizukuStatus.setTextColor(
                    getColor(R.color.voltex_red)
            );
        }
    }

    private void connectShizuku() {

        if (!Shizuku.pingBinder()) {
            Toast.makeText(
                    this,
                    "Start Shizuku first!",
                    Toast.LENGTH_LONG
            ).show();
            return;
        }

        if (Shizuku.isPreV11()) {
            Toast.makeText(
                    this,
                    "Please update Shizuku.",
                    Toast.LENGTH_LONG
            ).show();
            return;
        }

        if (Shizuku.checkSelfPermission()
                == PackageManager.PERMISSION_GRANTED) {

            updateShizukuStatus();
            return;
        }

        Shizuku.requestPermission(REQUEST_CODE);
    }

    @Override
    protected void onResume() {
        super.onResume();

        if (shizukuStatus != null) {
            updateShizukuStatus();
        }
    }

    @Override
    protected void onDestroy() {

        Shizuku.removeRequestPermissionResultListener(
                permissionListener
        );

        Shizuku.removeBinderReceivedListener(binderReceived);
        Shizuku.removeBinderDeadListener(binderDead);

        super.onDestroy();
    }
}
