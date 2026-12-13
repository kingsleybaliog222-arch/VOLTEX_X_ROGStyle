
package com.voltex.gaming;

import android.app.*;
import android.os.*;
import android.content.*;
import android.content.pm.*;
import android.provider.Settings;
import android.graphics.Color;
import android.graphics.Typeface;
import android.view.*;
import android.widget.*;
import android.net.Uri;

import rikka.shizuku.Shizuku;
import java.util.*;

public class MainActivity extends Activity {

    private static final int REQUEST_CODE = 1001;

    private LinearLayout panel;
    private TextView shizukuStatus;
    private TextView monitor;

    private final Handler handler =
            new Handler(Looper.getMainLooper());

    private final Runnable monitorUpdater = new Runnable() {
        @Override
        public void run() {
            if (!isFinishing()) {
                refreshMonitor();
                handler.postDelayed(this, 3000);
            }
        }
    };

    private final Shizuku.OnRequestPermissionResultListener permissionListener =
            (code, result) -> updateShizuku();

    private final Shizuku.OnBinderReceivedListener binderReceived =
            this::updateShizuku;

    private final Shizuku.OnBinderDeadListener binderDead =
            this::updateShizuku;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        Shizuku.addRequestPermissionResultListener(permissionListener);
        Shizuku.addBinderReceivedListener(binderReceived);
        Shizuku.addBinderDeadListener(binderDead);

        buildDashboard();
        updateShizuku();
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateShizuku();
        handler.removeCallbacks(monitorUpdater);
        handler.post(monitorUpdater);
    }

    @Override
    protected void onPause() {
        handler.removeCallbacks(monitorUpdater);
        super.onPause();
    }

    private void buildDashboard() {
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(Color.rgb(8, 9, 12));

        panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(22, 30, 22, 30);

        scroll.addView(panel);
        setContentView(scroll);

        addText("V O L T E X", 30, Color.WHITE);
        addText("ROG PERFORMANCE ENGINE", 13, 0xFFFF3030);
        addText("GAMING CONTROL CENTER", 12, 0xFFAAAAAA);

        addText("DEVICE STATUS", 18, Color.WHITE);
        addText(
                Build.MANUFACTURER.toUpperCase() + " " + Build.MODEL
                + "\nAndroid " + Build.VERSION.RELEASE
                + "\nVOLTEX ENGINE V1",
                15, 0xFFBBBBBB
        );

        addText("SHIZUKU ENGINE", 18, Color.WHITE);
        shizukuStatus = addText(
                "SHIZUKU: CHECKING...", 14, 0xFFFF3030
        );

        addButton("CONNECT SHIZUKU", this::connectShizuku);

        addText("LIVE PERFORMANCE MONITOR", 18, Color.WHITE);
        monitor = addText("Loading performance data...", 15, 0xFFBBBBBB);

        addButton("REFRESH MONITOR", this::refreshMonitor);

        addText("QUICK BOOST", 18, Color.WHITE);
        addText(
                "Manage selected apps through Android App Info.",
                13, 0xFFAAAAAA
        );

        addButton("SELECT APPS TO MANAGE", this::showBoostApps);

        addText("GAME LAUNCHER", 18, Color.WHITE);
        addText(
                "Find and launch games installed on your device.",
                13, 0xFFAAAAAA
        );

        addButton("OPEN INSTALLED GAMES", this::showGames);

        addText("GAMING MODE", 18, Color.WHITE);
        addButton("DISPLAY SETTINGS", () ->
                openSettings(Settings.ACTION_DISPLAY_SETTINGS));

        addButton("BATTERY SETTINGS", () ->
                openSettings(Settings.ACTION_BATTERY_SAVER_SETTINGS));

        addButton("WI-FI SETTINGS", () ->
                openSettings(Settings.ACTION_WIFI_SETTINGS));

        addText("VOLTEX V1 | ROG EDITION", 12, 0xFFFF3030);
    }

    private TextView addText(String value, int size, int color) {
        TextView text = new TextView(this);
        text.setText(value);
        text.setTextSize(size);
        text.setTextColor(color);
        text.setPadding(4, 14, 4, 14);

        if (size >= 18) {
            text.setTypeface(null, Typeface.BOLD);
        }

        panel.addView(text);
        return text;
    }

    private void addButton(String label, Runnable action) {
        Button button = new Button(this);
        button.setText(label);
        button.setTextColor(Color.WHITE);
        button.setBackgroundTintList(
                android.content.res.ColorStateList.valueOf(0xFFB82020)
        );
        button.setOnClickListener(v -> action.run());

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(-1, -2);

        params.setMargins(0, 8, 0, 8);
        panel.addView(button, params);
    }

    private void updateShizuku() {
        if (shizukuStatus == null) return;

        if (!Shizuku.pingBinder()) {
            shizukuStatus.setText("● DISCONNECTED");
            shizukuStatus.setTextColor(0xFFFF3030);
            return;
        }

        if (Shizuku.checkSelfPermission()
                == PackageManager.PERMISSION_GRANTED) {
            shizukuStatus.setText("● CONNECTED - AUTHORIZED");
            shizukuStatus.setTextColor(0xFF42D98A);
        } else {
            shizukuStatus.setText("● PERMISSION REQUIRED");
            shizukuStatus.setTextColor(0xFFFF3030);
        }
    }

    private void connectShizuku() {
        if (!Shizuku.pingBinder()) {
            toast("Start Shizuku first!");
            return;
        }

        if (Shizuku.checkSelfPermission()
                == PackageManager.PERMISSION_GRANTED) {
            updateShizuku();
            toast("Shizuku is already authorized!");
        } else {
            Shizuku.requestPermission(REQUEST_CODE);
        }
    }

    private void refreshMonitor() {
        ActivityManager manager =
                (ActivityManager) getSystemService(ACTIVITY_SERVICE);

        ActivityManager.MemoryInfo memory =
                new ActivityManager.MemoryInfo();

        manager.getMemoryInfo(memory);

        long total = memory.totalMem / 1048576;
        long available = memory.availMem / 1048576;
        long used = total - available;

        int cores = Runtime.getRuntime().availableProcessors();

        Intent battery = registerReceiver(
                null,
                new IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        );

        String temperature = "Unavailable";
        String level = "Unavailable";

        if (battery != null) {
            int temp = battery.getIntExtra(
                    BatteryManager.EXTRA_TEMPERATURE, -1
            );

            int percent = battery.getIntExtra(
                    BatteryManager.EXTRA_LEVEL, -1
            );

            if (temp >= 0) {
                temperature = (temp / 10.0) + " °C";
            }

            if (percent >= 0) {
                level = percent + "%";
            }
        }

        monitor.setText(
                "RAM USED: " + used + " MB"
                + "\nRAM AVAILABLE: " + available + " MB"
                + "\nTOTAL RAM: " + total + " MB"
                + "\nCPU CORES: " + cores
                + "\nBATTERY: " + level
                + "\nBATTERY TEMPERATURE: " + temperature
                + "\n\nAUTO REFRESH: 3 SECONDS"
        );
    }

    private List<ApplicationInfo> getLaunchableApps() {
        List<ApplicationInfo> result = new ArrayList<>();
        PackageManager pm = getPackageManager();

        List<ApplicationInfo> apps =
                pm.getInstalledApplications(0);

        for (ApplicationInfo app : apps) {
            if ((app.flags & ApplicationInfo.FLAG_SYSTEM) != 0) {
                continue;
            }

            Intent launch =
                    pm.getLaunchIntentForPackage(app.packageName);

            if (launch != null) {
                result.add(app);
            }
        }

        return result;
    }

    private void showBoostApps() {
        List<ApplicationInfo> apps = getLaunchableApps();
        PackageManager pm = getPackageManager();

        List<String> names = new ArrayList<>();

        for (ApplicationInfo app : apps) {
            names.add(pm.getApplicationLabel(app).toString());
        }

        if (names.isEmpty()) {
            toast("No manageable apps found.");
            return;
        }

        new AlertDialog.Builder(this)
                .setTitle("VOLTEX APP MANAGER")
                .setItems(names.toArray(new String[0]),
                        (dialog, which) -> {
                            ApplicationInfo selected = apps.get(which);

                            Intent intent = new Intent(
                                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                    Uri.parse("package:" + selected.packageName)
                            );

                            startActivity(intent);
                        })
                .setNegativeButton("CANCEL", null)
                .show();
    }

    private void showGames() {
        List<ApplicationInfo> apps = getLaunchableApps();
        PackageManager pm = getPackageManager();

        List<ApplicationInfo> games = new ArrayList<>();
        List<String> names = new ArrayList<>();

        for (ApplicationInfo app : apps) {
            if ((app.flags & ApplicationInfo.FLAG_IS_GAME) != 0) {
                games.add(app);
                names.add(pm.getApplicationLabel(app).toString());
            }
        }

        if (games.isEmpty()) {
            toast("No games detected by Android.");
            return;
        }

        new AlertDialog.Builder(this)
                .setTitle("VOLTEX GAME LAUNCHER")
                .setItems(names.toArray(new String[0]),
                        (dialog, which) -> {
                            Intent launch =
                                    pm.getLaunchIntentForPackage(
                                            games.get(which).packageName
                                    );

                            if (launch != null) {
                                startActivity(launch);
                            }
                        })
                .setNegativeButton("CLOSE", null)
                .show();
    }

    private void openSettings(String action) {
        try {
            startActivity(new Intent(action));
        } catch (Exception e) {
            toast("This setting is unavailable.");
        }
    }

    private void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);

        Shizuku.removeRequestPermissionResultListener(permissionListener);
        Shizuku.removeBinderReceivedListener(binderReceived);
        Shizuku.removeBinderDeadListener(binderDead);

        super.onDestroy();
    }
}
