package com.qins.uistudio;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.provider.Settings;
import android.text.TextUtils;
import android.widget.Toast;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Coordinates single-launcher ("Home Update Bridge") mode vs. traditional dual-launcher
 * ("CATEGORY_HOME") mode so devices never have to suffer repeated launcher picker prompts.
 *
 * In default {@link #MODE_BRIDGE}, QINS disables its own {@code QinsHomeAlias} HOME receiver,
 * leaving only ONE launcher registered in Android (the stock QINS1 launcher). When enabled in
 * Accessibility Settings, {@link QinsHomeBridgeService} transparently swaps in
 * {@link QinsLauncherActivity} whenever the stock launcher appears — and turning off the
 * "Modern UI Update" switch reveals the genuine stock QINS1 launcher.
 */
public final class HomeModeManager {
    private static final String PREFS = "qins_home_mode";
    private static final String KEY_MODE = "mode";
    public static final String MODE_BRIDGE = "bridge";
    public static final String MODE_HOME_LAUNCHER = "home";
    private static final String HOME_ALIAS_CLASS = "com.qins.uistudio.QinsHomeAlias";

    private HomeModeManager() { }

    public static String getMode(Context context) {
        if (context == null) return MODE_BRIDGE;
        SharedPreferences prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        String saved = prefs.getString(KEY_MODE, MODE_BRIDGE);
        return MODE_HOME_LAUNCHER.equals(saved) ? MODE_HOME_LAUNCHER : MODE_BRIDGE;
    }

    public static boolean isBridgeModeEnabled(Context context) {
        return MODE_BRIDGE.equals(getMode(context));
    }

    public static void setMode(Context context, String mode) {
        if (context == null) return;
        String normalized = MODE_HOME_LAUNCHER.equals(mode) ? MODE_HOME_LAUNCHER : MODE_BRIDGE;
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_MODE, normalized)
                .commit();
        applyHomeAliasState(context);
        QinsHomeWatchService.sync(context);
    }

    /**
     * Synchronizes {@code QinsHomeAlias} with the active mode:
     * - Bridge mode: DISABLED (so Android sees only 1 launcher — zero chooser dialogs!)
     * - Home Launcher mode: ENABLED (standard Android CATEGORY_HOME fallback)
     */
    public static void applyHomeAliasState(Context context) {
        if (context == null) return;
        try {
            PackageManager pm = context.getPackageManager();
            ComponentName alias = new ComponentName(context.getPackageName(), HOME_ALIAS_CLASS);
            int desired = isBridgeModeEnabled(context)
                    ? PackageManager.COMPONENT_ENABLED_STATE_DISABLED
                    : PackageManager.COMPONENT_ENABLED_STATE_ENABLED;
            int current = pm.getComponentEnabledSetting(alias);
            // Note: in AndroidManifest.xml android:enabled="false", so DEFAULT == DISABLED.
            boolean alreadyMatches = (current == desired) ||
                    (desired == PackageManager.COMPONENT_ENABLED_STATE_DISABLED &&
                     current == PackageManager.COMPONENT_ENABLED_STATE_DEFAULT);
            if (!alreadyMatches) {
                pm.setComponentEnabledSetting(alias, desired, PackageManager.DONT_KILL_APP);
            }
        } catch (RuntimeException ignored) { }
    }

    public static boolean isHomeAliasEnabled(Context context) {
        if (context == null) return false;
        try {
            PackageManager pm = context.getPackageManager();
            ComponentName alias = new ComponentName(context.getPackageName(), HOME_ALIAS_CLASS);
            return pm.getComponentEnabledSetting(alias) == PackageManager.COMPONENT_ENABLED_STATE_ENABLED;
        } catch (RuntimeException ignored) {
            return false;
        }
    }

    public static boolean isQinsDefaultHome(Context context) {
        if (context == null) return false;
        try {
            Intent home = new Intent(Intent.ACTION_MAIN);
            home.addCategory(Intent.CATEGORY_HOME);
            ResolveInfo resolved = context.getPackageManager().resolveActivity(
                    home, PackageManager.MATCH_DEFAULT_ONLY);
            return resolved != null && resolved.activityInfo != null &&
                    context.getPackageName().equals(resolved.activityInfo.packageName);
        } catch (RuntimeException ignored) {
            return false;
        }
    }

    /** Returns true if Single-Launcher Bridge is actively running (automatic API-19 watcher or Accessibility). */
    public static boolean isSingleLauncherActive(Context context) {
        return QinsHomeWatchService.isRunning() || isAccessibilityBridgeEnabled(context);
    }

    /**
     * Activates Single-Launcher mode instantaneously inside the app — requires NO Accessibility
     * Settings, NO ADB, and NO root on Android 4.4.4 (Qin 1s+ / Mocor5).
     */
    public static void activateSingleLauncherNow(Context context) {
        if (context == null) return;
        ThemeManager.setModernUiEnabled(context, true);
        setMode(context, MODE_BRIDGE);
        QinsHomeWatchService.sync(context);
        try {
            Intent home = new Intent(context, QinsLauncherActivity.class);
            home.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                    | Intent.FLAG_ACTIVITY_SINGLE_TOP
                    | Intent.FLAG_ACTIVITY_CLEAR_TOP
                    | Intent.FLAG_ACTIVITY_REORDER_TO_FRONT
                    | Intent.FLAG_ACTIVITY_NO_ANIMATION);
            home.putExtra(QinsLauncherActivity.EXTRA_FROM_HOME_BRIDGE, true);
            context.startActivity(home);
        } catch (RuntimeException ignored) { }
    }

    /** Returns true if QinsHomeBridgeService is currently enabled/running in Accessibility. */
    public static boolean isAccessibilityBridgeEnabled(Context context) {
        if (QinsHomeBridgeService.isConnected()) return true;
        if (context == null) return false;
        try {
            int enabled = Settings.Secure.getInt(
                    context.getContentResolver(), Settings.Secure.ACCESSIBILITY_ENABLED, 0);
            if (enabled != 1) return false;
            String flat = Settings.Secure.getString(
                    context.getContentResolver(), Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
            if (TextUtils.isEmpty(flat)) return false;
            String pkg = context.getPackageName();
            String full = pkg + "/" + QinsHomeBridgeService.class.getName();
            String shortName = pkg + "/." + QinsHomeBridgeService.class.getSimpleName();
            String[] parts = flat.split(":");
            for (String p : parts) {
                if (full.equalsIgnoreCase(p) || shortName.equalsIgnoreCase(p)) {
                    return true;
                }
            }
        } catch (RuntimeException ignored) { }
        return false;
    }

    /** Discovers all non-QINS stock HOME launcher packages installed on the device. */
    public static Set<String> discoverStockLauncherPackages(Context context) {
        Set<String> result = new LinkedHashSet<String>();
        if (context == null) return result;
        String ownPkg = context.getPackageName();
        PackageManager pm = context.getPackageManager();
        int[] flagsList = new int[] { PackageManager.MATCH_DEFAULT_ONLY, 0 };
        for (int flags : flagsList) {
            try {
                Intent home = new Intent(Intent.ACTION_MAIN);
                home.addCategory(Intent.CATEGORY_HOME);
                List<ResolveInfo> list = pm.queryIntentActivities(home, flags);
                if (list == null) continue;
                for (ResolveInfo info : list) {
                    if (info == null || info.activityInfo == null) continue;
                    String pkg = info.activityInfo.packageName;
                    if (TextUtils.isEmpty(pkg)) continue;
                    if (ownPkg.equals(pkg)) continue;
                    if ("android".equals(pkg)) continue;
                    if ("com.android.settings".equals(pkg)) continue;
                    if ("com.android.systemui".equals(pkg)) continue;
                    result.add(pkg);
                }
            } catch (RuntimeException ignored) { }
        }
        return result;
    }

    public static String getStockLauncherSummary(Context context) {
        Set<String> pkgs = discoverStockLauncherPackages(context);
        if (pkgs.isEmpty()) return "לא זוהה";
        StringBuilder sb = new StringBuilder();
        for (String p : pkgs) {
            if (sb.length() > 0) sb.append(", ");
            sb.append(p);
        }
        return sb.toString();
    }

    /** Opens Android Accessibility Settings if present on the ROM. */
    public static void openAccessibilitySettings(Context context) {
        if (context == null) return;
        try {
            Intent intent = new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            context.startActivity(intent);
        } catch (RuntimeException unavailable) {
            Toast.makeText(context,
                    "אין תפריט נגישות במכשיר — מצב הלאונצ'ר היחיד האוטומטי עובד גם בלעדיו!",
                    Toast.LENGTH_LONG).show();
        }
    }

    /** Explicitly sends the user to the genuine stock QINS1 launcher (e.g. when Modern UI is turned OFF). */
    public static boolean launchStockLauncher(Context context) {
        if (context == null) return false;
        QinsHomeWatchService.pauseBriefly(2000L);
        QinsHomeBridgeService.pauseBriefly(2000L);
        QinsHomeWatchService.sync(context);
        Set<String> stockPkgs = discoverStockLauncherPackages(context);
        PackageManager pm = context.getPackageManager();
        for (String pkg : stockPkgs) {
            try {
                Intent home = new Intent(Intent.ACTION_MAIN);
                home.addCategory(Intent.CATEGORY_HOME);
                home.setPackage(pkg);
                home.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                if (home.resolveActivity(pm) != null) {
                    context.startActivity(home);
                    return true;
                }
            } catch (RuntimeException ignored) { }
        }
        try {
            Intent genericHome = new Intent(Intent.ACTION_MAIN);
            genericHome.addCategory(Intent.CATEGORY_HOME);
            genericHome.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            context.startActivity(genericHome);
            return true;
        } catch (RuntimeException ignored) {
            return false;
        }
    }
}
