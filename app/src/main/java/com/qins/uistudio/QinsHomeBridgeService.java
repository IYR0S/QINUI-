package com.qins.uistudio;

import android.accessibilityservice.AccessibilityService;
import android.app.KeyguardManager;
import android.content.Intent;
import android.os.SystemClock;
import android.view.accessibility.AccessibilityEvent;

import java.util.Collections;
import java.util.Set;

/**
 * Lightweight, zero-polling AccessibilityService (API 19 compatible) that lets QINS UI act as
 * a seamless "software update" over the stock QINS1 launcher without registering a second
 * CATEGORY_HOME launcher in Android.
 *
 * - Reads ONLY {@code TYPE_WINDOW_STATE_CHANGED} package/class names (never window content).
 * - Triggers ONLY when the genuine stock HOME launcher window enters the foreground while
 *   Bridge Mode and Modern UI Update are both enabled.
 * - Immediately goes dormant when Modern UI Update is switched OFF, letting the real stock
 *   QINS1 launcher operate natively.
 */
public class QinsHomeBridgeService extends AccessibilityService {
    private static volatile boolean connected = false;
    private static volatile long pausedUntilElapsedMs = 0L;

    private Set<String> stockLauncherPackages = Collections.emptySet();
    private long lastStockRefreshMs = 0L;
    private long lastLaunchElapsedMs = 0L;

    public static boolean isConnected() {
        return connected;
    }

    public static void pauseBriefly(long durationMs) {
        pausedUntilElapsedMs = SystemClock.elapsedRealtime() + Math.max(0L, durationMs);
    }

    @Override
    protected void onServiceConnected() {
        super.onServiceConnected();
        connected = true;
        refreshStockLaunchers();
        HomeModeManager.applyHomeAliasState(this);
    }

    @Override
    public void onInterrupt() {
        // Nothing to cancel; this service holds no audio/UI feedback state.
    }

    @Override
    public boolean onUnbind(Intent intent) {
        connected = false;
        return super.onUnbind(intent);
    }

    @Override
    public void onDestroy() {
        connected = false;
        super.onDestroy();
    }

    private void refreshStockLaunchers() {
        stockLauncherPackages = HomeModeManager.discoverStockLauncherPackages(this);
        lastStockRefreshMs = SystemClock.elapsedRealtime();
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        if (event == null) return;
        if (event.getEventType() != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return;
        if (!HomeModeManager.isBridgeModeEnabled(this)) return;
        if (!ThemeManager.isModernUiEnabled(this)) return;

        long now = SystemClock.elapsedRealtime();
        if (now < pausedUntilElapsedMs) return;
        if (now - lastLaunchElapsedMs < 220L) return;

        CharSequence pkgCs = event.getPackageName();
        if (pkgCs == null || pkgCs.length() == 0) return;
        String pkg = pkgCs.toString();
        if (getPackageName().equals(pkg)) return;

        if (stockLauncherPackages.isEmpty() || now - lastStockRefreshMs > 60000L) {
            refreshStockLaunchers();
        }
        if (!stockLauncherPackages.contains(pkg)) return;

        // Ignore transient dialogs, toasts, and popup menus inside the stock launcher.
        CharSequence clsCs = event.getClassName();
        if (clsCs != null) {
            String cls = clsCs.toString();
            if (cls.startsWith("android.widget.")
                    || cls.contains("AlertDialog")
                    || cls.contains("PopupWindow")
                    || cls.contains("Toast")
                    || cls.contains("MenuPopup")) {
                return;
            }
        }

        // Never launch over the device lock screen.
        try {
            KeyguardManager km = (KeyguardManager) getSystemService(KEYGUARD_SERVICE);
            if (km != null && km.inKeyguardRestrictedInputMode()) return;
        } catch (RuntimeException ignored) { }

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
