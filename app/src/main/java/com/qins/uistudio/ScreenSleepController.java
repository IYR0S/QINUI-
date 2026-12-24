package com.qins.uistudio;

import android.app.Activity;
import android.app.admin.DevicePolicyManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.provider.Settings;
import android.widget.Toast;

/**
 * Turns off / dims the screen cleanly on Android 4.4.4 (API 19) without root:
 * - Tier 1 (instant 0ms): DevicePolicyManager.lockNow() if optional Device Admin is active.
 * - Tier 2 (zero-setup default using WRITE_SETTINGS): temporarily lowers SCREEN_OFF_TIMEOUT
 *   to 1 second (while persisting the user's real timeout so it can NEVER be lost) paired with
 *   an instant pitch-black curtain & 0.01f brightness override, then restores the real timeout
 *   immediately on SCREEN_OFF / wake / cancel / safety timer.
 */
public final class ScreenSleepController {
    private static final String PREFS = "qins_screen_sleep";
    private static final String KEY_SAVED_TIMEOUT = "saved_timeout_ms";
    private static final int DEFAULT_FALLBACK_TIMEOUT_MS = 30000;
    private static final int QUICK_SLEEP_TIMEOUT_MS = 1000;

    private ScreenSleepController() { }

    public static ComponentName adminComponent(Context context) {
        return new ComponentName(context.getApplicationContext(), QinsDeviceAdminReceiver.class);
    }

    public static boolean isDeviceAdminActive(Context context) {
        if (context == null) return false;
        try {
            DevicePolicyManager dpm = (DevicePolicyManager) context.getSystemService(Context.DEVICE_POLICY_SERVICE);
            return dpm != null && dpm.isAdminActive(adminComponent(context));
        } catch (RuntimeException ignored) {
            return false;
        }
    }

    public static void requestDeviceAdmin(Activity activity) {
        if (activity == null) return;
        try {
            Intent intent = new Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN);
            intent.putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, adminComponent(activity));
            intent.putExtra(DevicePolicyManager.EXTRA_ADD_EXPLANATION,
                    "מאפשר החשכה וכיבוי מסך מיידיים בלחיצה על מקש הניתוק במסך הבית.");
            activity.startActivity(intent);
        } catch (RuntimeException unavailable) {
            Toast.makeText(activity,
                    "מנהל מכשיר אינו זמין בגרסה זו — החשכת המסך האוטומטית כבר פעילה בלעדיו.",
                    Toast.LENGTH_LONG).show();
        }
    }

    /** Attempts instant hardware lock via DevicePolicyManager; returns true if locked immediately. */
    public static boolean tryInstantHardwareLock(Context context) {
        if (context == null) return false;
        try {
            DevicePolicyManager dpm = (DevicePolicyManager) context.getSystemService(Context.DEVICE_POLICY_SERVICE);
            if (dpm != null && dpm.isAdminActive(adminComponent(context))) {
                dpm.lockNow();
                return true;
            }
        } catch (RuntimeException ignored) { }
        return false;
    }

    /**
     * Temporarily sets SCREEN_OFF_TIMEOUT to 1000ms (after safely persisting the user's real timeout)
     * so Android 4.4's PowerManagerService turns off the physical LCD backlight right away.
     */
    public static void engageShortSleepTimeout(Context context) {
        if (context == null) return;
        try {
            SharedPreferences prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
            int alreadySaved = prefs.getInt(KEY_SAVED_TIMEOUT, -1);
            if (alreadySaved < 0) {
                int current = Settings.System.getInt(context.getContentResolver(),
                        Settings.System.SCREEN_OFF_TIMEOUT, DEFAULT_FALLBACK_TIMEOUT_MS);
                if (current < 5000) current = DEFAULT_FALLBACK_TIMEOUT_MS;
                prefs.edit().putInt(KEY_SAVED_TIMEOUT, current).commit();
            }
            Settings.System.putInt(context.getContentResolver(),
                    Settings.System.SCREEN_OFF_TIMEOUT, QUICK_SLEEP_TIMEOUT_MS);
        } catch (RuntimeException ignored) { }
    }

    /** Restores the user's original SCREEN_OFF_TIMEOUT if a temporary sleep timeout was engaged. */
    public static void restoreSavedTimeout(Context context) {
        if (context == null) return;
        try {
            SharedPreferences prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
            int saved = prefs.getInt(KEY_SAVED_TIMEOUT, -1);
            if (saved > 0) {
                Settings.System.putInt(context.getContentResolver(),
                        Settings.System.SCREEN_OFF_TIMEOUT, saved);
                prefs.edit().remove(KEY_SAVED_TIMEOUT).commit();
            }
        } catch (RuntimeException ignored) { }
    }
}
