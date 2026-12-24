package com.qins.uistudio;

import android.app.ActivityManager;
import android.app.KeyguardManager;
import android.app.Service;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.PowerManager;
import android.os.SystemClock;

import java.util.Collections;
import java.util.List;
import java.util.Set;

/**
 * Pure Android 4.4.4 (API 19) zero-setup single-launcher bridge service.
 *
 * Works on Qin 1s+ / Mocor5 devices that strip Accessibility Settings — requires NO root,
 * NO ADB, and NO Accessibility permission:
 * 1. Listens to {@code ACTION_CLOSE_SYSTEM_DIALOGS} ("homekey") for instant <50ms Home
 *    interception without registering a second CATEGORY_HOME launcher.
 * 2. Uses Android 4.4's normal {@code GET_TASKS} permission via {@link ActivityManager#getRunningTasks(int)}
 *    only while the screen is ON (paused completely on {@code ACTION_SCREEN_OFF}) to catch
 *    exits to the stock launcher cleanly.
 * 3. Automatically shuts down when the user turns OFF "Modern UI Update", revealing the
 *    genuine stock QINS1 launcher.
 */
public class QinsHomeWatchService extends Service {
    private static final long POLL_INTERVAL_MS = 260L;
    private static final long LAUNCH_DEBOUNCE_MS = 220L;

    private static volatile boolean running = false;
    private static volatile long pausedUntilElapsedMs = 0L;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private Set<String> stockLauncherPackages = Collections.emptySet();
    private long lastStockRefreshMs = 0L;
    private long lastLaunchElapsedMs = 0L;
    private boolean screenOn = true;
    private boolean receiverRegistered = false;

    public static boolean isRunning() {
        return running;
    }

    public static void pauseBriefly(long durationMs) {
        pausedUntilElapsedMs = SystemClock.elapsedRealtime() + Math.max(0L, durationMs);
    }

    /** Starts or stops the single-launcher watch service according to the current user settings. */
    public static void sync(Context context) {
        if (context == null) return;
        Context app = context.getApplicationContext();
        boolean shouldRun = HomeModeManager.isBridgeModeEnabled(app)
                && ThemeManager.isModernUiEnabled(app);
        try {
            Intent serviceIntent = new Intent(app, QinsHomeWatchService.class);
            if (shouldRun) {
                app.startService(serviceIntent);
            } else {
                app.stopService(serviceIntent);
            }
        } catch (RuntimeException ignored) { }
    }

    private final Runnable pollTask = new Runnable() {
        @Override public void run() {
            if (!running || !screenOn) return;
            if (!HomeModeManager.isBridgeModeEnabled(QinsHomeWatchService.this)
                    || !ThemeManager.isModernUiEnabled(QinsHomeWatchService.this)) {
                stopSelf();
                return;
            }
            checkForegroundStockLauncher(false);
            handler.postDelayed(this, POLL_INTERVAL_MS);
        }
    };

    private final Runnable homeKeyCheck = new Runnable() {
        @Override public void run() {
            if (!running) return;
            checkForegroundStockLauncher(true);
        }
    };

    private final BroadcastReceiver systemReceiver = new BroadcastReceiver() {
        @Override public void onReceive(Context context, Intent intent) {
            if (intent == null) return;
            String action = intent.getAction();
            if (Intent.ACTION_SCREEN_OFF.equals(action)) {
                screenOn = false;
                handler.removeCallbacks(pollTask);
                ScreenSleepController.restoreSavedTimeout(QinsHomeWatchService.this);
                QinsLauncherActivity.dismissSleepCurtainIfActive();
            } else if (Intent.ACTION_SCREEN_ON.equals(action)) {
                screenOn = true;
                ScreenSleepController.restoreSavedTimeout(QinsHomeWatchService.this);
                QinsLauncherActivity.dismissSleepCurtainIfActive();
                handler.removeCallbacks(pollTask);
                handler.post(pollTask);
            } else if (Intent.ACTION_CLOSE_SYSTEM_DIALOGS.equals(action)) {
                String reason = intent.getStringExtra("reason");
                if ("homekey".equals(reason)) {
                    // On Qin 1s+, the Red Hang-Up button also sends homekey:
                    // If the user is ALREADY on the clean Home screen, short-pressing Red turns off the screen!
                    if (QinsLauncherActivity.isOnCleanHomeForAtLeast(500L)) {
                        handler.removeCallbacks(homeKeyCheck);
                        QinsLauncherActivity.requestSleepFromHome();
                        return;
                    }
                    // Otherwise (inside an app, drawer, or quick settings), return cleanly to Home.
                    handler.removeCallbacks(homeKeyCheck);
                    handler.post(homeKeyCheck);
                    handler.postDelayed(homeKeyCheck, 85L);
                    handler.postDelayed(homeKeyCheck, 180L);
                }
            }
        }
    };

    @Override
    public void onCreate() {
        super.onCreate();
        running = true;
        refreshStockLaunchers();
        HomeModeManager.applyHomeAliasState(this);
        try {
            PowerManager pm = (PowerManager) getSystemService(POWER_SERVICE);
            screenOn = (pm == null) || pm.isScreenOn();
        } catch (RuntimeException ignored) {
            screenOn = true;
        }
        try {
            IntentFilter filter = new IntentFilter();
            filter.addAction(Intent.ACTION_SCREEN_ON);
            filter.addAction(Intent.ACTION_SCREEN_OFF);
            filter.addAction(Intent.ACTION_CLOSE_SYSTEM_DIALOGS);
            registerReceiver(systemReceiver, filter);
            receiverRegistered = true;
        } catch (RuntimeException ignored) { }
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (!HomeModeManager.isBridgeModeEnabled(this) || !ThemeManager.isModernUiEnabled(this)) {
            stopSelf();
            return START_NOT_STICKY;
        }
        running = true;
        refreshStockLaunchers();
        handler.removeCallbacks(pollTask);
        if (screenOn) {
            handler.post(pollTask);
        }
        return START_STICKY;
    }

    @Override
    public void onDestroy() {
        running = false;
        handler.removeCallbacks(pollTask);
        handler.removeCallbacks(homeKeyCheck);
        if (receiverRegistered) {
            try { unregisterReceiver(systemReceiver); } catch (RuntimeException ignored) { }
            receiverRegistered = false;
        }
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    private void refreshStockLaunchers() {
        stockLauncherPackages = HomeModeManager.discoverStockLauncherPackages(this);
        lastStockRefreshMs = SystemClock.elapsedRealtime();
    }

    @SuppressWarnings("deprecation")
    private void checkForegroundStockLauncher(boolean fromHomeKey) {
        if (!HomeModeManager.isBridgeModeEnabled(this) || !ThemeManager.isModernUiEnabled(this)) return;
        long now = SystemClock.elapsedRealtime();
        if (now < pausedUntilElapsedMs) return;
        if (!fromHomeKey && now - lastLaunchElapsedMs < LAUNCH_DEBOUNCE_MS) return;

        // Never cover the device lock screen.
        try {
            KeyguardManager km = (KeyguardManager) getSystemService(KEYGUARD_SERVICE);
            if (km != null && km.inKeyguardRestrictedInputMode()) return;
        } catch (RuntimeException ignored) { }

        if (stockLauncherPackages.isEmpty() || now - lastStockRefreshMs > 60000L) {
            refreshStockLaunchers();
        }
        if (stockLauncherPackages.isEmpty()) return;

        try {
            ActivityManager am = (ActivityManager) getSystemService(ACTIVITY_SERVICE);
            if (am == null) return;
            List<ActivityManager.RunningTaskInfo> tasks = am.getRunningTasks(1);
            if (tasks == null || tasks.isEmpty()) return;
            ComponentName top = tasks.get(0).topActivity;
            if (top == null) return;
            String topPkg = top.getPackageName();
            if (topPkg == null) return;

            if (getPackageName().equals(topPkg)) {
                // If user pressed physical Home while inside our own Studio/Drawer/Quick Settings,
                // bring them cleanly back to QinsLauncherActivity Home screen.
                if (fromHomeKey && QinsLauncherActivity.class.getName().equals(top.getClassName())) {
                    launchQinsHome(now);
                }
                return;
            }
            if (!stockLauncherPackages.contains(topPkg)) return;

            String cls = top.getClassName();
            if (cls != null && (cls.contains("Settings") || cls.contains("Wallpaper"))) return;

            launchQinsHome(now);
        } catch (RuntimeException ignored) { }
    }

    private void launchQinsHome(long now) {
        if (now - lastLaunchElapsedMs < LAUNCH_DEBOUNCE_MS) return;
        lastLaunchElapsedMs = now;
        try {
            Intent launch = new Intent(this, QinsLauncherActivity.class);
            launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                    | Intent.FLAG_ACTIVITY_SINGLE_TOP
                    | Intent.FLAG_ACTIVITY_CLEAR_TOP
                    | Intent.FLAG_ACTIVITY_REORDER_TO_FRONT
                    | Intent.FLAG_ACTIVITY_NO_ANIMATION);
            launch.putExtra(QinsLauncherActivity.EXTRA_FROM_HOME_BRIDGE, true);
            startActivity(launch);
        } catch (RuntimeException ignored) { }
    }
}
