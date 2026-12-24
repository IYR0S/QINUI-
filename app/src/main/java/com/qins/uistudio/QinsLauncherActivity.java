package com.qins.uistudio;

import android.app.Activity;
import android.bluetooth.BluetoothAdapter;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ApplicationInfo;
import android.content.pm.ResolveInfo;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.ClipDrawable;
import android.graphics.drawable.LayerDrawable;
import android.hardware.Camera;
import android.graphics.drawable.GradientDrawable;
import android.media.AudioManager;
import android.net.Uri;
import android.net.wifi.WifiManager;
import android.os.Bundle;
import android.telephony.PhoneStateListener;
import android.telephony.ServiceState;
import android.telephony.SignalStrength;
import android.telephony.TelephonyManager;
import android.widget.EditText;
import android.widget.Button;
import android.provider.Settings;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.ImageView;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * QINS Home: four pinned apps per page, a separate app drawer, long-press
 * editing and an integrated Quick Panel. Built for Android 4.4 / API 19.
 */
public class QinsLauncherActivity extends Activity {
    private static final int APPS_PER_PAGE = 4;
    private static final String DRAWER_PREFS = "qins_drawer";
    private int drawerPage = 0;
    private static final int REQUEST_PICK_WALLPAPER = 7301;
    private static final String LAUNCHER_PREFS = "qins_launcher";
    private static final String PINS_KEY = "home_pins";
    private static final String FOLDER_PREFS = "qins_folders";
    private static final String BACKGROUND_PREFS = "qins_backgrounds";
    private static final String BACKGROUND_STYLE_KEY = "style";

    private int page = 0;
    private int homeAppRowHeightDp = 86;
    private int selectedHomeIndex = -1;
    private boolean quickPanelVisible = false;
    private boolean quickPanelExpanded = false;
    private int quickPanelPage = 0;
    private boolean awaitingRightKeyBind = false;
    // Keep the physical softkey gestures latched through ACTION_UP.
    // Some QINS firmware reports a different scan code on key-up (notably BACK).
    private boolean rightSoftKeyGestureActive = false;
    private boolean leftSoftKeyGestureActive = false;
    private boolean drawerTriggerKeyActive = false;
    private int homeSidePaddingDp = 10;
    private static final String SOFTKEY_PREFS = "qins_softkeys";
    private int homePageCount = 1;
    private static final String QUICK_PREFS = "qins_quick_tiles";
    private static final String[] QUICK_OPTIONS = new String[] {"sound", "bluetooth", "settings", "theme", "wifi", "brightness", "volume", "flashlight", "hotspot", "dnd", "dark_mode"};
    
    private boolean drawerVisible = false;
    private boolean editMode = false;
    private boolean pinSelectionMode = false;
    private View pendingSelectView;
    private boolean longPressPerformed = false;
     private View folderOverlay;
    private View edgePanelOverlay;
    private ScrollView edgePanelScrollView;
    private final List<View> edgePanelItems = new ArrayList<View>();
    private int edgePanelFocusIndex = 0;
    private String drawerSearchQuery = "";
    private TextView drawerSearchStatus;
    private SignalStrengthIndicatorView signalIndicator;
    private TelephonyManager telephonyManager;
    private PhoneStateListener phoneStateListener;
    private int cellularSignalLevel = -1;
    private boolean cellularServiceKnown = false;
    private boolean cellularServiceAvailable = false;

    private LinearLayout root;
    private FrameLayout pageContainer;
    private LinearLayout pageContent;
    private View compactPanelView;
    private LinearLayout appRow;
    private LinearLayout editBar;
    private TextView appsNavButton;
    private TextView wallpaperButton;
    private TextView themeButton;
    private TextView settingsButton;
    private Bitmap wallpaperBitmap;
    private String wallpaperBitmapAppearanceId;
    private String wallpaperPickerAppearanceId;
    private TextView clockView;
    private View clockEditorPreviewCard;
    private LinearLayout homeWidgetArea;
    private View homeDrawerTrigger;
    private int homeWidgetIndex = 0;
    private android.content.BroadcastReceiver notificationReceiver = new android.content.BroadcastReceiver() {
        @Override public void onReceive(Context context, Intent intent) {
            if (quickPanelVisible && quickPanelExpanded) showQuickPanel(false);
            else if (quickPanelVisible) showCompactQuickPanel(false);
            else if (!drawerVisible) { refreshHomeWidget(); updateQuickStates(); }
        }
    };
    private android.content.BroadcastReceiver mediaBroadcastReceiver = new android.content.BroadcastReceiver() {
        @Override public void onReceive(Context context, Intent intent) {
            NotificationBridgeService.updateFromMediaBroadcast(intent);
            if (!quickPanelVisible && !drawerVisible) refreshHomeWidget();
        }
    };
    private TextView dateView;
    private TextView batteryView;
    private TextView panelClock;
    private TextView panelDate;
    private TextView panelBattery;
    private TextView wifiState;
    private TextView bluetoothState;
    private TextView soundState;
    private TextView flashlightState;
    private View flashlightTile;
    private View quickGridFirstTile;
    private View quickGridLastTile;
    private QinsGlyphView homeBluetoothStatus, homeSoundStatus, panelBluetoothStatus, panelSoundStatus;
    private QinsGlyphView wifiStatusIndicator;
    private TextView panelBluetoothLabel, panelSoundLabel;
    private Camera flashlightCamera;
    private boolean flashlightEnabled;
    private int quickTilePage = 0;
    private View flashlightScreenOverlay;
    private float flashlightPreviousBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE;
    private TextView usbStatusIndicator, bluetoothTransferIndicator, systemStatusExtras, chargingBatteryIndicator;
    private boolean usbConnected;
    private ScrollView quickPanelScrollView;
    private final List<View> compactQuickTiles = new ArrayList<View>();
    private int compactFocusIndex = 0;
    private TextView compactFocusReadout;
    private View wifiTile;
    private View bluetoothTile;
    private View soundTile;
    private LinearLayout pageDots;

    private final List<ResolveInfo> installedApps = new ArrayList<ResolveInfo>();
    private final List<ResolveInfo> pinnedApps = new ArrayList<ResolveInfo>();
    private boolean receiversRegistered = false;

    private final BroadcastReceiver systemReceiver = new BroadcastReceiver() {
        @Override public void onReceive(Context context, Intent intent) {
            String action = intent == null ? null : intent.getAction();
            if (Intent.ACTION_SCREEN_OFF.equals(action) || Intent.ACTION_SCREEN_ON.equals(action)) {
                dismissScreenSleepCurtain();
                return;
            }
            if ("android.hardware.usb.action.USB_STATE".equals(action)) {
                usbConnected = intent.getBooleanExtra("connected", false);
            }
            updateClockAndBattery();
            updateQuickStates();
        }
    };

    private int dp(float value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    private boolean isDescendantOf(View child, View parent) {
        if (child == null || parent == null) return false;
        android.view.ViewParent current = child.getParent();
        while (current instanceof View) {
            if (current == parent) return true;
            current = ((View) current).getParent();
        }
        return false;
    }

    private int screenWidthDp() {
        return (int) (getResources().getDisplayMetrics().widthPixels /
                getResources().getDisplayMetrics().density);
    }

    private int screenHeightDp() {
        return (int) (getResources().getDisplayMetrics().heightPixels /
                getResources().getDisplayMetrics().density);
    }

    private int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    private ThemeManager.Appearance appearance() {
        return ThemeManager.getAppearance(this);
    }

    public static final String EXTRA_FROM_HOME_BRIDGE = "from_home_bridge";
    private static volatile java.lang.ref.WeakReference<QinsLauncherActivity> activeInstance;
    private static volatile boolean activityResumed = false;
    private static volatile long cleanHomeSinceMs = 0L;

    private View screenSleepCurtain;
    private boolean endCallDownPending = false;
    private final android.os.Handler sleepRestoreHandler = new android.os.Handler(android.os.Looper.getMainLooper());
    private final Runnable sleepTimeoutSafetyRestore = new Runnable() {
        @Override public void run() {
            ScreenSleepController.restoreSavedTimeout(QinsLauncherActivity.this);
        }
    };

    private boolean isCurrentlyCleanHome() {
        return activityResumed && !quickPanelVisible && !drawerVisible && !editMode
                && folderOverlay == null && edgePanelOverlay == null
                && flashlightScreenOverlay == null && screenSleepCurtain == null;
    }

    private void markCleanHomeEntered() {
        cleanHomeSinceMs = android.os.SystemClock.elapsedRealtime();
    }

    public static boolean isOnCleanHomeForAtLeast(long minMs) {
        java.lang.ref.WeakReference<QinsLauncherActivity> ref = activeInstance;
        QinsLauncherActivity act = ref == null ? null : ref.get();
        if (act == null || !act.isCurrentlyCleanHome()) return false;
        return (android.os.SystemClock.elapsedRealtime() - cleanHomeSinceMs) >= minMs;
    }

    public static void requestSleepFromHome() {
        java.lang.ref.WeakReference<QinsLauncherActivity> ref = activeInstance;
        final QinsLauncherActivity act = ref == null ? null : ref.get();
        if (act == null) return;
        act.runOnUiThread(new Runnable() {
            @Override public void run() {
                if (act.isCurrentlyCleanHome()) {
                    act.sleepScreenFromHome();
                }
            }
        });
    }

    public static void dismissSleepCurtainIfActive() {
        java.lang.ref.WeakReference<QinsLauncherActivity> ref = activeInstance;
        final QinsLauncherActivity act = ref == null ? null : ref.get();
        if (act == null) return;
        act.runOnUiThread(new Runnable() {
            @Override public void run() {
                act.dismissScreenSleepCurtain();
            }
        });
    }

    private boolean isPhoneIdle() {
        try {
            TelephonyManager tm = telephonyManager != null
                    ? telephonyManager
                    : (TelephonyManager) getSystemService(Context.TELEPHONY_SERVICE);
            return tm == null || tm.getCallState() == TelephonyManager.CALL_STATE_IDLE;
        } catch (RuntimeException ignored) {
            return true;
        }
    }

    private void sleepScreenFromHome() {
        if (!isPhoneIdle()) return;
        // Tier 1: instant hardware screen-off if optional Device Admin is enabled.
        if (ScreenSleepController.tryInstantHardwareLock(this)) {
            return;
        }
        // Tier 2: zero-setup immediate black screen + 0.01f brightness + 1s real hardware backlight sleep.
        showScreenSleepCurtain();
        ScreenSleepController.engageShortSleepTimeout(this);
        sleepRestoreHandler.removeCallbacks(sleepTimeoutSafetyRestore);
        sleepRestoreHandler.postDelayed(sleepTimeoutSafetyRestore, 5500L);
    }

    private void showScreenSleepCurtain() {
        try {
            WindowManager.LayoutParams attrs = getWindow().getAttributes();
            attrs.screenBrightness = 0.01f;
            getWindow().setAttributes(attrs);
        } catch (RuntimeException ignored) { }
        if (screenSleepCurtain != null || pageContainer == null) return;
        View curtain = new View(this);
        curtain.setBackgroundColor(0xFF000000);
        curtain.setClickable(true);
        curtain.setFocusable(true);
        curtain.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { dismissScreenSleepCurtain(); }
        });
        screenSleepCurtain = curtain;
        pageContainer.addView(curtain, new FrameLayout.LayoutParams(-1, -1));
        curtain.bringToFront();
        if (root != null && root.getChildCount() > 0) {
            root.getChildAt(0).setVisibility(View.INVISIBLE);
        }
    }

    private void dismissScreenSleepCurtain() {
        sleepRestoreHandler.removeCallbacks(sleepTimeoutSafetyRestore);
        ScreenSleepController.restoreSavedTimeout(this);
        if (screenSleepCurtain != null && pageContainer != null) {
            pageContainer.removeView(screenSleepCurtain);
            screenSleepCurtain = null;
        }
        if (root != null && root.getChildCount() > 0 && !quickPanelVisible) {
            root.getChildAt(0).setVisibility(View.VISIBLE);
        }
        try {
            WindowManager.LayoutParams attrs = getWindow().getAttributes();
            if (attrs.screenBrightness != WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE) {
                attrs.screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE;
                getWindow().setAttributes(attrs);
            }
        } catch (RuntimeException ignored) { }
        markCleanHomeEntered();
    }

    @Override public void onCreate(Bundle state) {
        setTheme(R.style.AppTheme);
        super.onCreate(state);
        activeInstance = new java.lang.ref.WeakReference<QinsLauncherActivity>(this);
        QinsHomeWatchService.sync(this);
        if (getIntent() != null && getIntent().getBooleanExtra(EXTRA_FROM_HOME_BRIDGE, false)) {
            overridePendingTransition(0, 0);
        }
        // Restore the launcher’s designed top row and use the full display.
        // QINS exposes its own signal indicator and navigation controls in this row.
        getWindow().setFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN,
                WindowManager.LayoutParams.FLAG_FULLSCREEN);
        loadApps();
        buildShell();
        if (getIntent() != null && getIntent().getBooleanExtra("open_quick_panel", false)) showQuickPanel(false);
        else {
            showHome(false);
        }
    }

    @Override protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        if (intent != null && intent.getBooleanExtra(EXTRA_FROM_HOME_BRIDGE, false)) {
            overridePendingTransition(0, 0);
            dismissScreenSleepCurtain();
            if (flashlightScreenOverlay != null) closeScreenFlashlight();
            if (folderOverlay != null) closeHomeFolder();
            editMode = false;
            selectedHomeIndex = -1;
            quickPanelVisible = false;
            quickPanelExpanded = false;
            drawerVisible = false;
            showHome(false);
        } else if (intent != null && intent.getBooleanExtra("open_quick_panel", false)) {
            showQuickPanel(false);
        }
    }

    @Override protected void onResume() {
        super.onResume();
        activeInstance = new java.lang.ref.WeakReference<QinsLauncherActivity>(this);
        activityResumed = true;
        dismissScreenSleepCurtain();
        loadApps();
        registerSystemReceiver();
        try { registerReceiver(notificationReceiver, new IntentFilter(NotificationBridgeService.ACTION_CHANGED)); }
        catch (RuntimeException ignored) { }
        try { registerReceiver(mediaBroadcastReceiver, NotificationBridgeService.buildMediaBroadcastFilter()); }
        catch (RuntimeException ignored) { }
        registerTelephonyMonitor();
        if (quickPanelVisible && quickPanelExpanded) showQuickPanel(false);
        else if (quickPanelVisible) showCompactQuickPanel(false);
        else if (drawerVisible) showDrawer(pinSelectionMode);
        else showHome(false);
        updateClockAndBattery();
        updateQuickStates();
        updateSignalIndicator();
    }

    @Override protected void onPause() {
        activityResumed = false;
        endCallDownPending = false;
        dismissScreenSleepCurtain();
        if (flashlightScreenOverlay != null) closeScreenFlashlight();
        if (flashlightCamera != null) {
            try { flashlightCamera.stopPreview(); flashlightCamera.release(); } catch (RuntimeException ignored) { }
            flashlightCamera = null;
            flashlightEnabled = false;
        }
        try {
            WindowManager.LayoutParams attrs = getWindow().getAttributes();
            if (attrs.screenBrightness != WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE) {
                attrs.screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE;
                getWindow().setAttributes(attrs);
            }
        } catch (RuntimeException ignored) { }
        unregisterSystemReceiver();
        try { unregisterReceiver(notificationReceiver); } catch (RuntimeException ignored) { }
        try { unregisterReceiver(mediaBroadcastReceiver); } catch (RuntimeException ignored) { }
        unregisterTelephonyMonitor();
        super.onPause();
    }

    private void applyWindowBrightness(int percent) {
        if (flashlightScreenOverlay != null || screenSleepCurtain != null) return;
        try {
            float normalized = Math.max(0.02f, Math.min(1.0f, percent / 100f));
            WindowManager.LayoutParams attrs = getWindow().getAttributes();
            attrs.screenBrightness = normalized;
            getWindow().setAttributes(attrs);
        } catch (RuntimeException ignored) { }
    }

    private void registerSystemReceiver() {
        if (receiversRegistered) return;
        try {
            IntentFilter filter = new IntentFilter();
            filter.addAction(Intent.ACTION_TIME_TICK);
            filter.addAction(Intent.ACTION_TIME_CHANGED);
            filter.addAction(Intent.ACTION_DATE_CHANGED);
            filter.addAction(Intent.ACTION_BATTERY_CHANGED);
            filter.addAction(Intent.ACTION_SCREEN_OFF);
            filter.addAction(Intent.ACTION_SCREEN_ON);
            filter.addAction(WifiManager.WIFI_STATE_CHANGED_ACTION);
            filter.addAction(BluetoothAdapter.ACTION_STATE_CHANGED);
            filter.addAction(AudioManager.RINGER_MODE_CHANGED_ACTION);
            filter.addAction("android.hardware.usb.action.USB_STATE");
            filter.addAction(BluetoothAdapter.ACTION_DISCOVERY_STARTED);
            filter.addAction(BluetoothAdapter.ACTION_DISCOVERY_FINISHED);
            registerReceiver(systemReceiver, filter);
            receiversRegistered = true;
        } catch (RuntimeException ignored) { }
        try {
            Intent stickyUsb = registerReceiver(null, new IntentFilter("android.hardware.usb.action.USB_STATE"));
            if (stickyUsb != null) usbConnected = stickyUsb.getBooleanExtra("connected", false);
        } catch (RuntimeException ignored) { }
    }

    private void unregisterSystemReceiver() {
        if (!receiversRegistered) return;
        try { unregisterReceiver(systemReceiver); } catch (RuntimeException ignored) { }
        receiversRegistered = false;
    }

    private void registerTelephonyMonitor() {
        try {
            if (telephonyManager == null) {
                telephonyManager = (TelephonyManager) getSystemService(Context.TELEPHONY_SERVICE);
            }
            if (telephonyManager == null) {
                updateSignalIndicator();
                return;
            }
            int simState = telephonyManager.getSimState();
            if (simState == TelephonyManager.SIM_STATE_ABSENT ||
                    simState == TelephonyManager.SIM_STATE_UNKNOWN) {
                cellularServiceKnown = true;
                cellularServiceAvailable = false;
                cellularSignalLevel = 0;
            }
            if (phoneStateListener == null) {
                phoneStateListener = new PhoneStateListener() {
                    @Override public void onSignalStrengthsChanged(SignalStrength signal) {
                        super.onSignalStrengthsChanged(signal);
                        cellularSignalLevel = signalLevel(signal);
                        if (cellularSignalLevel >= 0 && !cellularServiceKnown) {
                            cellularServiceKnown = true;
                            cellularServiceAvailable = true;
                        }
                        updateSignalIndicator();
                    }

                    @Override public void onServiceStateChanged(ServiceState state) {
                        super.onServiceStateChanged(state);
                        cellularServiceKnown = true;
                        cellularServiceAvailable = state != null &&
                                state.getState() == ServiceState.STATE_IN_SERVICE;
                        if (!cellularServiceAvailable) cellularSignalLevel = 0;
                        updateSignalIndicator();
                    }
                };
            }
            telephonyManager.listen(phoneStateListener,
                    PhoneStateListener.LISTEN_SIGNAL_STRENGTHS |
                            PhoneStateListener.LISTEN_SERVICE_STATE);
        } catch (SecurityException denied) {
            cellularSignalLevel = -1;
            cellularServiceKnown = false;
            updateSignalIndicator();
        } catch (RuntimeException unavailable) {
            cellularSignalLevel = -1;
            cellularServiceKnown = false;
            updateSignalIndicator();
        }
    }

    private void unregisterTelephonyMonitor() {
        try {
            if (telephonyManager != null && phoneStateListener != null) {
                telephonyManager.listen(phoneStateListener, PhoneStateListener.LISTEN_NONE);
            }
        } catch (RuntimeException ignored) { }
    }

    private int signalLevel(SignalStrength signal) {
        if (signal == null) return -1;
        try {
            if (signal.isGsm()) {
                int asu = signal.getGsmSignalStrength();
                if (asu < 0 || asu == 99) return -1;
                if (asu <= 2) return 0;
                if (asu <= 7) return 1;
                if (asu <= 12) return 2;
                if (asu <= 17) return 3;
                return 4;
            }
            int dbm = signal.getCdmaDbm();
            if (dbm >= -85) return 4;
            if (dbm >= -95) return 3;
            if (dbm >= -105) return 2;
            if (dbm >= -115) return 1;
            return 0;
        } catch (RuntimeException ignored) { return -1; }
    }

    private void updateSignalIndicator() {
        if (signalIndicator == null) return;
        ThemeManager.Appearance a = appearance();
        boolean noService = cellularServiceKnown && !cellularServiceAvailable;
        signalIndicator.setSignal(cellularSignalLevel, noService, a.accent, a.muted);
    }

    private void buildShell() {
        ThemeManager.Appearance a = appearance();
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        homeSidePaddingDp = clamp(screenWidthDp() / 14, 8, 14);
        int footerHeight = clamp((int) (screenHeightDp() * 0.17f), 30, 42);
        root.setPadding(dp(homeSidePaddingDp), dp(4), dp(homeSidePaddingDp), dp(3));
        root.setClipChildren(false);
        root.setClipToPadding(false);
        root.setBackground(new QinsWallpaperDrawable(a));

        LinearLayout topBar = new LinearLayout(this);
        topBar.setOrientation(LinearLayout.HORIZONTAL);
        topBar.setGravity(Gravity.CENTER_VERTICAL);
        TextView wordmark = new TextView(this);
        wordmark.setText("qins");
        wordmark.setTextColor(a.text);
        wordmark.setTextSize(14);
        wordmark.setTypeface(a.useMonoType ? Typeface.MONOSPACE : Typeface.DEFAULT_BOLD,
                Typeface.BOLD);
        topBar.addView(wordmark, new LinearLayout.LayoutParams(0, dp(42), 1));

        wifiStatusIndicator = new QinsGlyphView(this, "wifi", a.accent);
        wifiStatusIndicator.setVisualStyle(a.id);
        wifiStatusIndicator.setContentDescription("Wi-Fi status");
        topBar.addView(wifiStatusIndicator, new LinearLayout.LayoutParams(dp(18), dp(20)));
        signalIndicator = new SignalStrengthIndicatorView(this);
        signalIndicator.setSignal(cellularSignalLevel,
                cellularServiceKnown && !cellularServiceAvailable, a.accent, a.muted);
        signalIndicator.setContentDescription("Cellular signal strength");
        topBar.addView(signalIndicator, new LinearLayout.LayoutParams(dp(23), dp(22)));
        usbStatusIndicator = new TextView(this);
        usbStatusIndicator.setText("USB");
        usbStatusIndicator.setTextSize(8);
        usbStatusIndicator.setGravity(Gravity.CENTER);
        usbStatusIndicator.setContentDescription("USB connection status");
        topBar.addView(usbStatusIndicator, new LinearLayout.LayoutParams(dp(24), dp(22)));
        bluetoothTransferIndicator = new TextView(this);
        bluetoothTransferIndicator.setText("⇧");
        bluetoothTransferIndicator.setTextSize(16);
        bluetoothTransferIndicator.setGravity(Gravity.CENTER);
        bluetoothTransferIndicator.setContentDescription("Bluetooth file transfer");
        topBar.addView(bluetoothTransferIndicator, new LinearLayout.LayoutParams(dp(18), dp(22)));
        homeBluetoothStatus = new QinsGlyphView(this, "bluetooth", a.muted); homeBluetoothStatus.setVisualStyle(a.id);
        topBar.addView(homeBluetoothStatus, new LinearLayout.LayoutParams(dp(18), dp(22)));
        homeSoundStatus = new QinsGlyphView(this, "sound", a.muted); homeSoundStatus.setVisualStyle(a.id);
        LinearLayout.LayoutParams homeSoundParams = new LinearLayout.LayoutParams(dp(20), dp(22)); homeSoundParams.leftMargin = dp(3); homeSoundParams.rightMargin = dp(4);
        topBar.addView(homeSoundStatus, homeSoundParams);
        systemStatusExtras = new TextView(this);
        systemStatusExtras.setTextSize(8);
        systemStatusExtras.setGravity(Gravity.CENTER);
        systemStatusExtras.setSingleLine(true);
        systemStatusExtras.setContentDescription("Additional system status indicators");
        topBar.addView(systemStatusExtras, new LinearLayout.LayoutParams(-2, dp(22)));
        chargingBatteryIndicator = new TextView(this);
        chargingBatteryIndicator.setTextColor(a.accent);
        chargingBatteryIndicator.setTextSize(9);
        chargingBatteryIndicator.setGravity(Gravity.CENTER);
        chargingBatteryIndicator.setSingleLine(true);
        chargingBatteryIndicator.setContentDescription("Battery percentage while charging");
        chargingBatteryIndicator.setVisibility(View.GONE);
        topBar.addView(chargingBatteryIndicator, new LinearLayout.LayoutParams(-2, dp(22)));

        appsNavButton = new TextView(this);
        appsNavButton.setGravity(Gravity.CENTER);
        appsNavButton.setTextSize(10);
        appsNavButton.setTypeface(Typeface.SANS_SERIF, Typeface.BOLD);
        appsNavButton.setTextColor(a.text);
        appsNavButton.setPadding(dp(7), 0, dp(7), 0);
        appsNavButton.setFocusable(true);
        appsNavButton.setFocusableInTouchMode(false);
        appsNavButton.setVisibility(View.GONE);
        styleSurface(appsNavButton, a.surface, a.border, a.focus, a.tileCornerDp);
        appsNavButton.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (drawerVisible || quickPanelVisible) showHome(false);
                else { drawerSearchQuery = ""; drawerPage = 0; showDrawer(false); }
            }
        });
        LinearLayout.LayoutParams appsNavParams = new LinearLayout.LayoutParams(-2, dp(30));
        appsNavParams.rightMargin = dp(3);
        topBar.addView(appsNavButton, appsNavParams);

        themeButton = new TextView(this);
        themeButton.setText("◉");
        themeButton.setTextSize(16);
        themeButton.setGravity(Gravity.CENTER);
        themeButton.setFocusable(true);
        themeButton.setFocusableInTouchMode(false);
        themeButton.setContentDescription(getString(R.string.launcher_theme));
        themeButton.setBackgroundDrawable(new FocusSurfaceDrawable(0x00000000, 0x00000000, a.accent, 8f, false));
        themeButton.setOnFocusChangeListener(new View.OnFocusChangeListener() { @Override public void onFocusChange(View v, boolean focused) { v.setBackgroundDrawable(new FocusSurfaceDrawable(0x00000000, 0x00000000, a.accent, 8f, focused)); } });
        themeButton.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { showThemePicker(); }
        });
        LinearLayout.LayoutParams themeButtonParams = new LinearLayout.LayoutParams(dp(28), dp(32));
        themeButtonParams.rightMargin = dp(2);
        topBar.addView(themeButton, themeButtonParams);

        wallpaperButton = new TextView(this);
        wallpaperButton.setText("▧");
        wallpaperButton.setTextSize(16);
        wallpaperButton.setGravity(Gravity.CENTER);
        wallpaperButton.setTextColor(a.text);
        wallpaperButton.setContentDescription(getString(R.string.launcher_wallpaper));
        wallpaperButton.setFocusable(true);
        wallpaperButton.setFocusableInTouchMode(false);
        wallpaperButton.setBackgroundDrawable(new FocusSurfaceDrawable(0x00000000, 0x00000000, a.accent, 8f, false));
        wallpaperButton.setOnFocusChangeListener(new View.OnFocusChangeListener() { @Override public void onFocusChange(View v, boolean focused) { v.setBackgroundDrawable(new FocusSurfaceDrawable(0x00000000, 0x00000000, a.accent, 8f, focused)); } });
        wallpaperButton.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { showWallpaperOptions(); }
        });
        LinearLayout.LayoutParams wallpaperParams = new LinearLayout.LayoutParams(dp(28), dp(32));
        wallpaperParams.rightMargin = dp(2);
        topBar.addView(wallpaperButton, wallpaperParams);
        settingsButton = new TextView(this);
        settingsButton.setText("⚙");
        settingsButton.setTextSize(16);
        settingsButton.setGravity(Gravity.CENTER);
        settingsButton.setTextColor(a.text);
        settingsButton.setFocusable(true);
        settingsButton.setFocusableInTouchMode(false);
        settingsButton.setContentDescription("QINS Settings");
        settingsButton.setBackgroundDrawable(new FocusSurfaceDrawable(0x00000000, 0x00000000, a.accent, 8f, false));
        settingsButton.setOnFocusChangeListener(new View.OnFocusChangeListener() {
            @Override public void onFocusChange(View v, boolean focused) {
                v.setBackgroundDrawable(new FocusSurfaceDrawable(0x00000000, 0x00000000, a.accent, 8f, focused));
            }
        });
        settingsButton.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                startActivity(new Intent(QinsLauncherActivity.this, AppMenuActivity.class));
            }
        });
        LinearLayout.LayoutParams settingsParams = new LinearLayout.LayoutParams(dp(28), dp(32));
        topBar.addView(settingsButton, settingsParams);
        root.addView(topBar, new LinearLayout.LayoutParams(-1, dp(40)));

        pageContainer = new FrameLayout(this);
        pageContainer.setClipChildren(false);
        pageContainer.setClipToPadding(false);
        pageContent = new LinearLayout(this);
        pageContent.setClipChildren(false);
        pageContent.setClipToPadding(false);
        pageContent.setOrientation(LinearLayout.VERTICAL);
        pageContainer.addView(pageContent, new FrameLayout.LayoutParams(-1, -1));
        root.addView(pageContainer, new LinearLayout.LayoutParams(-1, 0, 1));

        // Quick Settings is opened with the physical D-pad DOWN key.
        setContentView(root);
        updateNavigationButton();
    }

    private void updateNavigationButton() {
        if (appsNavButton == null) return;
        ThemeManager.Appearance a = appearance();
        boolean modern = ThemeManager.isModernUiEnabled(this);
        final QinsuiQuickSettingsManager.OemPalette p =
                QinsuiQuickSettingsManager.OemPalette.forContext(this, a.id);
        final int btnText = modern ? p.text : a.text;
        final int btnFill = modern ? p.card : a.surface;
        final int btnBorder = modern ? p.border : a.border;
        final int btnFocus = modern ? p.focus : a.focus;
        final float btnCorner = modern ? (p.mono ? 10f : 14f) : 8f;

        appsNavButton.setText(drawerVisible || quickPanelVisible
                ? ("⌂ " + getString(R.string.launcher_home))
                : ("⊞ " + getString(R.string.launcher_apps)));
        appsNavButton.setTextColor(btnText);
        styleSurface(appsNavButton, btnFill, btnBorder, btnFocus, btnCorner);

        TextView[] topIcons = new TextView[] {wallpaperButton, themeButton, settingsButton};
        for (TextView btn : topIcons) {
            if (btn == null) continue;
            btn.setTextColor(btnText);
            final int hoverFill = modern ? ((p.card & 0x00FFFFFF) | 0x44000000) : 0x00000000;
            btn.setBackgroundDrawable(new FocusSurfaceDrawable(
                    btn.hasFocus() ? hoverFill : 0x00000000, 0x00000000, btnFocus, btnCorner, btn.hasFocus()));
            btn.setOnFocusChangeListener(new View.OnFocusChangeListener() {
                @Override public void onFocusChange(View v, boolean focused) {
                    v.setBackgroundDrawable(new FocusSurfaceDrawable(
                            focused ? hoverFill : 0x00000000, 0x00000000, btnFocus, btnCorner, focused));
                }
            });
        }
        if (!modern) {
            root.setBackgroundColor(0xFF000000);
        } else {
            root.setBackground(new QinsWallpaperDrawable(a));
        }
    }

    private String backgroundStyleKey(String appearanceId) {
        return BACKGROUND_STYLE_KEY + "_" + appearanceId;
    }

    private File wallpaperFile(String appearanceId) {
        return new File(getFilesDir(), "qins_home_wallpaper_" + appearanceId + ".jpg");
    }

    private File wallpaperFile() {
        return wallpaperFile(appearance().id);
    }

    private Bitmap loadWallpaperBitmap(String appearanceId) {
        if (wallpaperBitmap != null && !wallpaperBitmap.isRecycled()
                && appearanceId.equals(wallpaperBitmapAppearanceId)) return wallpaperBitmap;
        if (wallpaperBitmap != null && !wallpaperBitmap.isRecycled()) wallpaperBitmap.recycle();
        wallpaperBitmap = null;
        wallpaperBitmapAppearanceId = appearanceId;
        File file = wallpaperFile(appearanceId);
        if (!file.isFile()) return null;
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(file.getAbsolutePath(), bounds);
        int targetWidth = Math.max(1, getResources().getDisplayMetrics().widthPixels * 2);
        int targetHeight = Math.max(1, getResources().getDisplayMetrics().heightPixels * 2);
        int sample = 1;
        while (bounds.outWidth / (sample * 2) >= targetWidth &&
                bounds.outHeight / (sample * 2) >= targetHeight) sample *= 2;
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inSampleSize = sample;
        options.inPreferredConfig = Bitmap.Config.ARGB_8888;
        wallpaperBitmap = BitmapFactory.decodeFile(file.getAbsolutePath(), options);
        return wallpaperBitmap;
    }

    private Bitmap loadWallpaperBitmap() {
        return loadWallpaperBitmap(appearance().id);
    }

    private void showWallpaperOptions() {
        final String[] choices = new String[] {
                getString(R.string.launcher_wallpaper_gallery),
                getString(R.string.launcher_wallpaper_reset),
                getString(R.string.launcher_edge_settings)
        };
        new android.app.AlertDialog.Builder(this)
                .setTitle(R.string.launcher_wallpaper)
                .setItems(choices, new android.content.DialogInterface.OnClickListener() {
                    @Override public void onClick(android.content.DialogInterface dialog, int which) {
                        if (which == 0) pickWallpaperFromGallery();
                        else if (which == 1) resetWallpaper();
                        else showEdgePanelSettings();
                    }
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private void pickWallpaperFromGallery() {
        wallpaperPickerAppearanceId = appearance().id;
        try {
            Intent documentPick = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            documentPick.setType("image/*");
            documentPick.addCategory(Intent.CATEGORY_OPENABLE);
            documentPick.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            try {
                startActivityForResult(documentPick, REQUEST_PICK_WALLPAPER);
                return;
            } catch (RuntimeException noDocumentPicker) {
                // Some Android 4.4 firmware builds omit DocumentsUI. Fall back to
                // the older content chooser rather than making wallpaper selection unavailable.
            }

            Intent contentPick = new Intent(Intent.ACTION_GET_CONTENT);
            contentPick.setType("image/*");
            contentPick.addCategory(Intent.CATEGORY_OPENABLE);
            contentPick.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivityForResult(Intent.createChooser(contentPick,
                    getString(R.string.launcher_wallpaper_gallery)), REQUEST_PICK_WALLPAPER);
        } catch (RuntimeException error) {
            android.widget.Toast.makeText(this, R.string.launcher_wallpaper_unavailable,
                    android.widget.Toast.LENGTH_SHORT).show();
        }
    }

    private Bitmap decodeSelectedWallpaper(Uri uri) throws java.io.IOException {
        InputStream stream = null;
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        try {
            stream = getContentResolver().openInputStream(uri);
            if (stream == null) return null;
            BitmapFactory.decodeStream(stream, null, bounds);
        } finally {
            if (stream != null) try { stream.close(); } catch (java.io.IOException ignored) { }
        }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null;

        int targetWidth = Math.max(1, getResources().getDisplayMetrics().widthPixels * 2);
        int targetHeight = Math.max(1, getResources().getDisplayMetrics().heightPixels * 2);
        int sample = 1;
        while (bounds.outWidth / (sample * 2) >= targetWidth &&
                bounds.outHeight / (sample * 2) >= targetHeight) sample *= 2;
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inSampleSize = sample;
        options.inPreferredConfig = Bitmap.Config.ARGB_8888;
        try {
            stream = getContentResolver().openInputStream(uri);
            return stream == null ? null : BitmapFactory.decodeStream(stream, null, options);
        } finally {
            if (stream != null) try { stream.close(); } catch (java.io.IOException ignored) { }
        }
    }

    private void saveWallpaper(Bitmap bitmap, String appearanceId) throws java.io.IOException {
        File target = wallpaperFile(appearanceId);
        FileOutputStream output = new FileOutputStream(target);
        try {
            if (!bitmap.compress(Bitmap.CompressFormat.JPEG, 88, output)) {
                throw new java.io.IOException("Could not encode wallpaper");
            }
            output.flush();
        } finally {
            output.close();
        }
        if (wallpaperBitmap != null && !wallpaperBitmap.isRecycled()) wallpaperBitmap.recycle();
        wallpaperBitmap = null;
        wallpaperBitmapAppearanceId = null;
        getSharedPreferences(BACKGROUND_PREFS, MODE_PRIVATE).edit()
                .putString(backgroundStyleKey(appearanceId), "photo").commit();
    }

    private void resetWallpaper() {
        String appearanceId = appearance().id;
        File file = wallpaperFile(appearanceId);
        if (file.exists()) file.delete();
        if (wallpaperBitmap != null && !wallpaperBitmap.isRecycled()) wallpaperBitmap.recycle();
        wallpaperBitmap = null;
        wallpaperBitmapAppearanceId = null;
        getSharedPreferences(BACKGROUND_PREFS, MODE_PRIVATE).edit()
                .putString(backgroundStyleKey(appearanceId), "theme").commit();
        refreshLauncherSurface();
    }

    private void refreshLauncherSurface() {
        if (quickPanelVisible && quickPanelExpanded) showQuickPanel(false);
        else if (quickPanelVisible) showCompactQuickPanel(false);
        else if (drawerVisible) showDrawer(pinSelectionMode);
        else showHome(false);
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != REQUEST_PICK_WALLPAPER || resultCode != RESULT_OK || data == null) return;
        Uri selectedUri = data.getData();
        if (selectedUri == null && data.getClipData() != null &&
                data.getClipData().getItemCount() > 0) {
            selectedUri = data.getClipData().getItemAt(0).getUri();
        }
        if (selectedUri == null) {
            android.widget.Toast.makeText(this, R.string.launcher_wallpaper_failed,
                    android.widget.Toast.LENGTH_LONG).show();
            return;
        }
        Bitmap selected = null;
        try {
            selected = decodeSelectedWallpaper(selectedUri);
            if (selected == null) throw new java.io.IOException("Unsupported image");
            saveWallpaper(selected, wallpaperPickerAppearanceId == null
                    ? appearance().id : wallpaperPickerAppearanceId);
            wallpaperPickerAppearanceId = null;
            selected.recycle();
            selected = null;
            refreshLauncherSurface();
            android.widget.Toast.makeText(this, R.string.launcher_wallpaper_saved,
                    android.widget.Toast.LENGTH_SHORT).show();
        } catch (Exception error) {
            android.widget.Toast.makeText(this, R.string.launcher_wallpaper_failed,
                    android.widget.Toast.LENGTH_LONG).show();
        } finally {
            if (selected != null && !selected.isRecycled()) selected.recycle();
        }
    }

    private void styleSurface(final View view, final int fill, final int border,
                              final int focus, final float cornerDp) {
        view.setLayerType(View.LAYER_TYPE_SOFTWARE, null);
        view.setBackgroundDrawable(new FocusSurfaceDrawable(fill, border, focus, cornerDp, false));
        view.setOnFocusChangeListener(new View.OnFocusChangeListener() {
            @Override public void onFocusChange(View v, boolean hasFocus) {
                v.setBackgroundDrawable(new FocusSurfaceDrawable(fill, border, focus, cornerDp, hasFocus));
            }
        });
    }

    /** OEM-aware layered surface with a restrained drop shadow, tonal highlight and clear keypad focus. */
    private final class FocusSurfaceDrawable extends Drawable {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final int fill;
        private final int border;
        private final int glow;
        private final float radius;
        private final boolean focused;
        private final String themeId;

        FocusSurfaceDrawable(int fill, int border, int glow, float radiusDp, boolean focused) {
            this.fill = fill; this.border = border; this.glow = glow;
            this.radius = dp(radiusDp); this.focused = focused;
            this.themeId = appearance().id;
        }

        @Override public void draw(Canvas canvas) {
            android.graphics.Rect b = getBounds();
            int inset = dp(focused ? 4 : 3);
            android.graphics.RectF r = new android.graphics.RectF(
                    b.left + inset, b.top + inset,
                    b.right - inset, b.bottom - inset);

            boolean hasFill = ((fill >>> 24) & 0xFF) > 0;
            if (hasFill) {
                paint.setStyle(Paint.Style.FILL);
                paint.setShader(null);
                int shadow = ThemeManager.APPEARANCE_GALAXY.equals(themeId) ? 0x30182845 :
                        (ThemeManager.APPEARANCE_PIXEL.equals(themeId) ? 0x30243B2C : 0x4A000000);
                android.graphics.RectF lowerLip = new android.graphics.RectF(r);
                lowerLip.offset(0, dp(2));
                paint.setColor(ThemeManager.APPEARANCE_NOTHING.equals(themeId) ? 0xAA000000 : 0x3A000000);
                paint.setShadowLayer(dp(focused ? 8 : 5), 0, dp(2), shadow);
                canvas.drawRoundRect(lowerLip, radius, radius, paint);
                paint.clearShadowLayer();

                paint.setColor(fill);
                paint.setShadowLayer(dp(focused ? 7 : 4), 0, dp(1), shadow);
                canvas.drawRoundRect(r, radius, radius, paint);
                paint.clearShadowLayer();

                int topSheen = ThemeManager.APPEARANCE_NOTHING.equals(themeId) ? 0x18FFFFFF : 0x30FFFFFF;
                int bottomShade = ThemeManager.APPEARANCE_NOTHING.equals(themeId) ? 0x10000000 : 0x08000000;
                paint.setShader(new LinearGradient(r.left, r.top, r.left, r.bottom,
                        new int[] {topSheen, 0x00FFFFFF, bottomShade}, null, Shader.TileMode.CLAMP));
                paint.setColor(0xFFFFFFFF);
                canvas.drawRoundRect(r, radius, radius, paint);
                paint.setShader(null);

                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(dp(1));
                paint.setColor(ThemeManager.APPEARANCE_NOTHING.equals(themeId) ? 0x24FFFFFF : 0x55FFFFFF);
                canvas.drawLine(r.left + radius * 0.7f, r.top + dp(1),
                        r.right - radius * 0.7f, r.top + dp(1), paint);
            }

            paint.setShader(null);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(dp(focused ? 2 : 1));
            paint.setColor(focused ? glow : border);
            if (focused) paint.setShadowLayer(dp(5), 0, 0, glow);
            if (((border >>> 24) & 0xFF) > 0 || focused) {
                canvas.drawRoundRect(r, radius, radius, paint);
            }
            paint.clearShadowLayer();
            if (focused) {
                paint.setStrokeWidth(dp(1));
                paint.setColor(0x72FFFFFF);
                android.graphics.RectF inner = new android.graphics.RectF(r.left + dp(2), r.top + dp(2),
                        r.right - dp(2), r.bottom - dp(2));
                canvas.drawRoundRect(inner, Math.max(0, radius - dp(2)), Math.max(0, radius - dp(2)), paint);
            }
        }
        @Override public void setAlpha(int alpha) { }
        @Override public void setColorFilter(ColorFilter filter) { }
        @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    }

    private final class QuickLevelFillDrawable extends Drawable {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final float radius;
        private final int baseColor, fillColor, borderColor, focusColor;
        private final boolean horizontal;
        private float level;
        private boolean focused;

        QuickLevelFillDrawable(float radiusDp, int baseColor, int fillColor,
                               int borderColor, int focusColor, float level, boolean horizontal) {
            radius = dp(radiusDp); this.baseColor = baseColor; this.fillColor = fillColor;
            this.borderColor = borderColor; this.focusColor = focusColor;
            this.horizontal = horizontal;
            setLevelValue(level);
        }
        void setLevelValue(float value) { level = Math.max(0f, Math.min(1f, value)); invalidateSelf(); }
        void setFocused(boolean value) { focused = value; invalidateSelf(); }
        @Override public void draw(Canvas canvas) {
            android.graphics.Rect b = getBounds();
            android.graphics.RectF r = new android.graphics.RectF(b.left + dp(4), b.top + dp(4),
                    b.right - dp(4), b.bottom - dp(4));
            Path clip = new Path(); clip.addRoundRect(r, radius, radius, Path.Direction.CW);
            paint.setStyle(Paint.Style.FILL); paint.setShader(null);
            android.graphics.RectF lowerLip = new android.graphics.RectF(r);
            lowerLip.offset(0, dp(2));
            paint.setColor(0x3A000000);
            paint.setShadowLayer(dp(focused ? 7 : 4), 0, dp(2), 0x38000000);
            canvas.drawRoundRect(lowerLip, radius, radius, paint);
            paint.clearShadowLayer();
            paint.setColor(baseColor);
            paint.setShadowLayer(dp(focused ? 6 : 3), 0, dp(1), 0x30000000);
            canvas.drawRoundRect(r, radius, radius, paint);
            paint.clearShadowLayer();
            paint.setShader(new LinearGradient(r.left, r.top, r.left, r.bottom,
                    0x24FFFFFF, 0x00000000, Shader.TileMode.CLAMP));
            paint.setColor(0xFFFFFFFF);
            canvas.drawRoundRect(r, radius, radius, paint);
            paint.setShader(null);
            paint.setColor(baseColor);
            if (level > 0f) {
                int save = canvas.save(); canvas.clipPath(clip);
                paint.setColor(fillColor);
                if (horizontal) canvas.drawRect(r.left, r.top, r.left + r.width() * level, r.bottom, paint);
                else canvas.drawRect(r.left, r.bottom - r.height() * level, r.right, r.bottom, paint);
                canvas.restoreToCount(save);
                if (horizontal) {
                    float edge = r.left + r.width() * level;
                    paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(dp(2)); paint.setColor(borderColor);
                    canvas.drawLine(edge, r.top + dp(2), edge, r.bottom - dp(2), paint);
                } else {
                    float edge = r.bottom - r.height() * level;
                    paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(dp(2)); paint.setColor(borderColor);
                    canvas.drawLine(r.left + dp(2), edge, r.right - dp(2), edge, paint);
                }
            }
            paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(dp(focused ? 2.5f : 1f));
            paint.setColor(focused ? focusColor : borderColor);
            canvas.drawRoundRect(r, radius, radius, paint);
            if (focused) {
                paint.setStrokeWidth(dp(1)); paint.setColor(focusColor);
                android.graphics.RectF inner = new android.graphics.RectF(r.left + dp(2), r.top + dp(2),
                        r.right - dp(2), r.bottom - dp(2));
                canvas.drawRoundRect(inner, Math.max(0, radius - dp(2)), Math.max(0, radius - dp(2)), paint);
            }
        }
        @Override public void setAlpha(int alpha) { }
        @Override public void setColorFilter(ColorFilter filter) { }
        @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    }

    private GradientDrawable makeShape(int fill, int stroke, float radiusDp, boolean focused) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(fill);
        d.setCornerRadius(dp(radiusDp));
        d.setStroke(dp(focused ? 2 : 1), stroke);
        return d;
    }

    /** Nothing-inspired 5x7 dot-matrix digits; text remains available to accessibility services. */
    private final class NothingDotMatrixClockView extends TextView {
        private final Paint dots = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final boolean stacked;
        private final String[][] digits = new String[][] {
                {"01110","10001","10011","10101","11001","10001","01110"},
                {"00100","01100","00100","00100","00100","00100","01110"},
                {"01110","10001","00001","00010","00100","01000","11111"},
                {"11110","00001","00001","01110","00001","00001","11110"},
                {"00010","00110","01010","10010","11111","00010","00010"},
                {"11111","10000","10000","11110","00001","00001","11110"},
                {"00110","01000","10000","11110","10001","10001","01110"},
                {"11111","00001","00010","00100","01000","01000","01000"},
                {"01110","10001","10001","01110","10001","10001","01110"},
                {"01110","10001","10001","01111","00001","00010","11100"}
        };

        NothingDotMatrixClockView(Context context, boolean stacked) {
            super(context);
            this.stacked = stacked;
            setIncludeFontPadding(false);
            setSingleLine(false);
            setGravity(Gravity.CENTER);
            setWillNotDraw(false);
        }

        @Override protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
            int width = resolveSize(dp(220), widthMeasureSpec);
            int height = resolveSize(dp(stacked ? 94 : 76), heightMeasureSpec);
            setMeasuredDimension(width, height);
        }

        @Override protected void onDraw(Canvas canvas) {
            String raw = getText() == null ? "" : getText().toString();
            StringBuilder normalized = new StringBuilder();
            for (int i = 0; i < raw.length(); i++) {
                char ch = raw.charAt(i);
                int digit = Character.digit(ch, 10);
                if (digit >= 0) normalized.append((char) ('0' + digit));
                else if (ch == ':' || ch == '\n') normalized.append(ch);
            }
            String[] lines = normalized.toString().split("\n");
            if (lines.length == 0 || lines[0].length() == 0) return;

            float maxUnits = 1f;
            for (String line : lines) {
                float lineUnits = 0f;
                for (int i = 0; i < line.length(); i++) {
                    lineUnits += line.charAt(i) == ':' ? 1f : 5f;
                    if (i + 1 < line.length()) lineUnits += 1f;
                }
                maxUnits = Math.max(maxUnits, lineUnits);
            }
            float verticalUnits = lines.length * 7f + (lines.length - 1) * 1.5f;
            float available = Math.max(1f, getWidth() - getPaddingLeft() - getPaddingRight());
            float verticalRoom = Math.max(dp(7), getHeight() - getPaddingTop() - getPaddingBottom());
            float pitch = Math.min(dp(6.2f), Math.min(available / maxUnits, verticalRoom / verticalUnits));
            pitch = Math.max(dp(1.4f), pitch);
            float lineHeight = 7f * pitch;
            float startY = getPaddingTop() + Math.max(0f,
                    (verticalRoom - (lineHeight * lines.length + dp(1.5f) * (lines.length - 1))) / 2f);
            float radius = pitch * 0.28f;
            dots.setStyle(Paint.Style.FILL);

            for (int lineIndex = 0; lineIndex < lines.length; lineIndex++) {
                String value = lines[lineIndex];
                float units = 0f;
                for (int i = 0; i < value.length(); i++) {
                    units += value.charAt(i) == ':' ? 1f : 5f;
                    if (i + 1 < value.length()) units += 1f;
                }
                float x = getPaddingLeft() + Math.max(0f, (available - units * pitch) / 2f);
                float y = startY + lineIndex * (lineHeight + dp(1.5f));
                dots.setColor(stacked ? appearance().accent : getCurrentTextColor());
                for (int i = 0; i < value.length(); i++) {
                    char ch = value.charAt(i);
                    if (ch == ':') {
                        dots.setColor(appearance().accent);
                        canvas.drawCircle(x + pitch * 0.5f, y + pitch * 2.5f, radius, dots);
                        canvas.drawCircle(x + pitch * 0.5f, y + pitch * 4.5f, radius, dots);
                        dots.setColor(stacked ? appearance().accent : getCurrentTextColor());
                        x += pitch;
                    } else {
                        String[] rows = digits[ch - '0'];
                        for (int row = 0; row < 7; row++) {
                            for (int col = 0; col < 5; col++) {
                                if (rows[row].charAt(col) == '1') {
                                    canvas.drawCircle(x + (col + 0.5f) * pitch,
                                            y + (row + 0.5f) * pitch, radius, dots);
                                }
                            }
                        }
                        x += 5f * pitch;
                    }
                    if (i + 1 < value.length()) x += pitch;
                }
            }
        }
    }

    /** API-19-safe analog clock face; no external fonts or clock assets required. */
    private final class AnalogClockTextView extends TextView {
        private final Paint dial = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint hand = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final ThemeManager.Appearance colors;

        AnalogClockTextView(Context context, ThemeManager.Appearance appearance) {
            super(context);
            colors = appearance;
            setWillNotDraw(false);
            setIncludeFontPadding(false);
        }

        @Override protected void onDraw(Canvas canvas) {
            float size = Math.min(getWidth(), getHeight());
            float cx = getWidth() / 2f;
            float cy = getHeight() / 2f;
            float radius = Math.max(dp(10), size / 2f - dp(4));
            dial.setStyle(Paint.Style.FILL);
            dial.setColor(colors.surface);
            canvas.drawCircle(cx, cy, radius, dial);
            dial.setStyle(Paint.Style.STROKE);
            dial.setStrokeWidth(dp(1.4f));
            dial.setColor(colors.accent);
            canvas.drawCircle(cx, cy, radius, dial);

            dial.setStrokeWidth(dp(1.2f));
            for (int i = 0; i < 12; i++) {
                double angle = Math.PI * i / 6.0 - Math.PI / 2.0;
                float inner = radius * (i % 3 == 0 ? 0.78f : 0.85f);
                float outer = radius * 0.92f;
                canvas.drawLine(cx + (float)Math.cos(angle) * inner,
                        cy + (float)Math.sin(angle) * inner,
                        cx + (float)Math.cos(angle) * outer,
                        cy + (float)Math.sin(angle) * outer, dial);
            }

            java.util.Calendar now = java.util.Calendar.getInstance();
            float minute = now.get(java.util.Calendar.MINUTE) + now.get(java.util.Calendar.SECOND) / 60f;
            float hour = (now.get(java.util.Calendar.HOUR) % 12) + minute / 60f;
            drawHand(canvas, cx, cy, radius * 0.48f, hour * 30f, colors.text, dp(2.7f));
            drawHand(canvas, cx, cy, radius * 0.70f, minute * 6f, colors.accent, dp(1.8f));
            dial.setStyle(Paint.Style.FILL);
            dial.setColor(colors.accent);
            canvas.drawCircle(cx, cy, dp(2.6f), dial);
        }

        private void drawHand(Canvas canvas, float cx, float cy, float length,
                              float degrees, int color, float width) {
            double angle = Math.toRadians(degrees - 90f);
            hand.setColor(color);
            hand.setStrokeWidth(width);
            hand.setStrokeCap(Paint.Cap.ROUND);
            canvas.drawLine(cx, cy, cx + (float)Math.cos(angle) * length,
                    cy + (float)Math.sin(angle) * length, hand);
        }
    }

    /** A small procedural wallpaper gives each preset a distinct identity without large assets. */
    private final class QinsWallpaperDrawable extends Drawable {
        private final ThemeManager.Appearance style;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

        QinsWallpaperDrawable(ThemeManager.Appearance style) {
            this.style = style;
        }

        @Override public void draw(Canvas canvas) {
            android.graphics.Rect bounds = getBounds();
            float w = bounds.width();
            float h = bounds.height();
            String backgroundStyle = getSharedPreferences(BACKGROUND_PREFS, MODE_PRIVATE)
                    .getString(backgroundStyleKey(style.id), "theme");
            Bitmap photo = "photo".equals(backgroundStyle) ? loadWallpaperBitmap(style.id) : null;
            if (photo != null && !photo.isRecycled()) {
                float scale = Math.max(w / (float) photo.getWidth(), h / (float) photo.getHeight());
                float sourceWidth = w / scale;
                float sourceHeight = h / scale;
                int left = Math.max(0, (int) ((photo.getWidth() - sourceWidth) / 2f));
                // Anchor the crop to the top so the upper part of a selected
                // wallpaper is never discarded on a tall/narrow QINS display.
                int top = 0;
                android.graphics.Rect source = new android.graphics.Rect(left, top,
                        Math.min(photo.getWidth(), left + Math.round(sourceWidth)),
                        Math.min(photo.getHeight(), top + Math.round(sourceHeight)));
                paint.setAlpha(255);
                paint.setColorFilter(null);
                paint.setShader(null);
                paint.setStyle(Paint.Style.FILL);
                paint.setFilterBitmap(true);
                canvas.drawBitmap(photo, source, bounds, paint);
                paint.setShader(new LinearGradient(0, bounds.top, 0, bounds.bottom,
                        0x22000000, 0x55000000, Shader.TileMode.CLAMP));
                canvas.drawRect(bounds, paint);
                paint.setShader(null);
                return;
            }
            paint.setAlpha(255);
            paint.setColorFilter(null);
            paint.setStyle(Paint.Style.FILL);
            if ("minimal".equals(backgroundStyle) || "gradient".equals(backgroundStyle) ||
                    "dots".equals(backgroundStyle)) {
                int startColor = "minimal".equals(backgroundStyle) ? style.background : style.backgroundAlt;
                paint.setShader(new LinearGradient(0, 0, w, h, startColor,
                        style.background, Shader.TileMode.CLAMP));
                canvas.drawRect(bounds, paint);
                paint.setShader(null);
                if ("dots".equals(backgroundStyle)) {
                    paint.setColor(0x1FFFFFFF);
                    float step = dp(13);
                    for (float y = dp(7); y < h; y += step) {
                        for (float x = dp(7); x < w; x += step) {
                            canvas.drawCircle(x, y, dp(0.75f), paint);
                        }
                    }
                } else if ("gradient".equals(backgroundStyle)) {
                    Paint glow = new Paint(Paint.ANTI_ALIAS_FLAG);
                    glow.setShader(new android.graphics.RadialGradient(w * 0.78f, h * 0.18f,
                            Math.max(w, h) * 0.72f,
                            new int[] {0x35FFFFFF, 0x00FFFFFF},
                            new float[] {0f, 1f}, Shader.TileMode.CLAMP));
                    canvas.drawRect(bounds, glow);
                    glow.setShader(null);
                }
                return;
            }
            paint.setShader(new LinearGradient(0, 0, w, h,
                    style.backgroundAlt, style.background, Shader.TileMode.CLAMP));
            canvas.drawRect(bounds, paint);
            paint.setShader(null);

            int wallpaperVariant = "theme_2".equals(backgroundStyle) ? 2 :
                    ("theme_3".equals(backgroundStyle) ? 3 : 1);
            // Draw in the exact view bounds. Enlarging and translating the
            // artwork cropped its upper edge on short displays and shifted
            // the wallpaper away from the custom top bar.
            canvas.save();
            canvas.clipRect(0, 0, w, h);
            drawThemeWallpaper(canvas, w, h, wallpaperVariant);
            canvas.restore();
        }

        private void drawThemeWallpaper(Canvas canvas, float w, float h, int variant) {
            if (style.monochrome) drawNothingWallpaper(canvas, w, h, variant);
            else if (ThemeManager.APPEARANCE_PIXEL.equals(style.id)) drawPixelWallpaper(canvas, w, h, variant);
            else drawGalaxyWallpaper(canvas, w, h, variant);
        }

        private void drawNothingWallpaper(Canvas canvas, float w, float h, int variant) {
            if (variant == 2) {
                paint.setShader(new LinearGradient(0, 0, w, h,
                        new int[] {0xFF050607, 0xFF17191B, 0xFF08090A},
                        new float[] {0f, 0.52f, 1f}, Shader.TileMode.CLAMP));
                paint.setStyle(Paint.Style.FILL);
                canvas.drawRect(0, 0, w, h, paint);
                paint.setShader(null);
                Path slash = new Path();
                slash.moveTo(w * 0.035f, h * 0.78f);
                slash.cubicTo(w * 0.05f, h * 0.55f, w * 0.27f, h * 0.56f, w * 0.47f, h * 0.36f);
                slash.cubicTo(w * 0.66f, h * 0.17f, w * 0.82f, h * 0.15f, w * 0.94f, h * 0.055f);
                slash.lineTo(w * 0.96f, h * 0.24f);
                slash.cubicTo(w * 0.88f, h * 0.39f, w * 0.73f, h * 0.39f, w * 0.57f, h * 0.56f);
                slash.cubicTo(w * 0.33f, h * 0.81f, w * 0.10f, h * 0.86f, w * 0.035f, h * 0.96f);
                slash.close();
                Paint red = new Paint(Paint.ANTI_ALIAS_FLAG);
                red.setShader(new LinearGradient(0, h * 0.15f, w, h * 0.9f,
                        new int[] {0xFF8E1017, 0xFFE3343A, 0xFF5E080E},
                        new float[] {0f, 0.48f, 1f}, Shader.TileMode.CLAMP));
                canvas.drawPath(slash, red);
                red.setShader(null);
                red.setStyle(Paint.Style.STROKE);
                red.setStrokeWidth(dp(1.2f));
                red.setColor(0x88FF7378);
                canvas.drawPath(slash, red);
                paint.setColor(0x24FFFFFF);
                for (float y = h * 0.70f; y < h * 0.96f; y += dp(12)) {
                    for (float x = dp(8); x < w * 0.42f; x += dp(12)) canvas.drawCircle(x, y, dp(0.8f), paint);
                }
                return;
            }
            if (variant == 3) {
                paint.setShader(new LinearGradient(0, 0, w, h,
                        new int[] {0xFF070809, 0xFF1D2022, 0xFF050607},
                        new float[] {0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
                paint.setStyle(Paint.Style.FILL);
                canvas.drawRect(0, 0, w, h, paint);
                paint.setShader(null);
                float unit = Math.min(w, h);
                Paint orbit = new Paint(Paint.ANTI_ALIAS_FLAG);
                orbit.setStyle(Paint.Style.STROKE);
                orbit.setStrokeWidth(dp(2));
                orbit.setColor(0x44FFFFFF);
                canvas.drawCircle(w * 0.68f, h * 0.47f, unit * 0.25f, orbit);
                orbit.setStrokeWidth(dp(8));
                orbit.setColor(0x66E3343A);
                canvas.drawArc(new android.graphics.RectF(w * 0.68f - unit * 0.20f,
                        h * 0.47f - unit * 0.20f, w * 0.68f + unit * 0.20f,
                        h * 0.47f + unit * 0.20f), 215, 115, false, orbit);
                orbit.setStrokeWidth(dp(1));
                orbit.setColor(0x33FFFFFF);
                canvas.drawCircle(w * 0.68f, h * 0.47f, unit * 0.16f, orbit);
                paint.setColor(0xFFE3343A);
                paint.setStyle(Paint.Style.FILL);
                canvas.drawCircle(w * 0.68f, h * 0.20f, dp(4), paint);
                float step = dp(11);
                for (float y = dp(10); y < h; y += step) {
                    for (float x = dp(8); x < w * 0.30f; x += step) {
                        paint.setColor(((int)(x / step) + (int)(y / step)) % 5 == 0 ? 0xFFE3343A : 0x30FFFFFF);
                        canvas.drawCircle(x, y, dp(0.75f), paint);
                    }
                }
                return;
            }
            paint.setShader(new LinearGradient(0, 0, w, h,
                    style.backgroundAlt, style.background, Shader.TileMode.CLAMP));
            paint.setStyle(Paint.Style.FILL);
            canvas.drawRect(0, 0, w, h, paint);
            paint.setShader(null);
            paint.setColor(0x18FFFFFF);
            float step = dp(10);
            for (float y = dp(8); y < h; y += step) {
                for (float x = dp(8); x < w; x += step) {
                    canvas.drawCircle(x, y, dp(0.65f), paint);
                }
            }
            paint.setColor(0x1FFFFFFF);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(dp(1));
            canvas.drawCircle(w * 0.75f, h * 0.25f, Math.min(w, h) * 0.17f, paint);
            paint.setColor(0x55E3343A);
            paint.setStyle(Paint.Style.FILL);
            canvas.drawCircle(w * 0.75f, h * 0.25f, dp(2), paint);
            paint.setStyle(Paint.Style.FILL);
        }

        private void drawPixelWallpaper(Canvas canvas, float w, float h, int variant) {
            if (variant == 2) {
                paint.setShader(new LinearGradient(0, 0, w, h,
                        new int[] {0xFF082A29, 0xFF145B48, 0xFF092D49},
                        new float[] {0f, 0.6f, 1f}, Shader.TileMode.CLAMP));
                canvas.drawRect(0, 0, w, h, paint);
                paint.setShader(null);
                Path capsule = new Path();
                capsule.moveTo(w * 0.04f, h * 0.29f);
                capsule.cubicTo(w * 0.06f, h * 0.04f, w * 0.35f, h * 0.06f, w * 0.59f, h * 0.12f);
                capsule.cubicTo(w * 0.82f, h * 0.30f, w * 0.63f, h * 0.55f, w * 0.38f, h * 0.64f);
                capsule.cubicTo(w * 0.12f, h * 0.75f, w * 0.035f, h * 0.59f, w * 0.04f, h * 0.29f);
                capsule.close();
                drawPixelLayer(canvas, capsule, 0xFFF4FF9A, 0xFF48E7A0, 0xFF087B73);
                Path lowerPill = new Path();
                lowerPill.moveTo(w * 0.26f, h * 0.77f);
                lowerPill.cubicTo(w * 0.45f, h * 0.60f, w * 0.79f, h * 0.67f, w * 0.96f, h * 0.82f);
                lowerPill.cubicTo(w * 0.94f, h * 0.91f, w * 0.92f, h * 0.94f, w * 0.80f, h * 0.94f);
                lowerPill.cubicTo(w * 0.55f, h * 0.94f, w * 0.18f, h * 0.94f, w * 0.26f, h * 0.77f);
                lowerPill.close();
                drawPixelLayer(canvas, lowerPill, 0xFF69FFF0, 0xFF168FD0, 0xFF263D9B);
                Paint highlight = new Paint(Paint.ANTI_ALIAS_FLAG);
                highlight.setStyle(Paint.Style.STROKE);
                highlight.setStrokeWidth(dp(1.5f));
                highlight.setColor(0x99E6FFE8);
                Path sheen = new Path();
                sheen.moveTo(w * 0.02f, h * 0.27f);
                sheen.cubicTo(w * 0.18f, h * 0.02f, w * 0.45f, h * 0.02f, w * 0.58f, h * 0.20f);
                canvas.drawPath(sheen, highlight);
                return;
            }
            if (variant == 3) {
                paint.setShader(new LinearGradient(0, 0, w, h,
                        new int[] {0xFFDDFB9A, 0xFFF1FFE3, 0xFF81DCCB},
                        new float[] {0f, 0.56f, 1f}, Shader.TileMode.CLAMP));
                canvas.drawRect(0, 0, w, h, paint);
                paint.setShader(null);
                Path leftPetal = new Path();
                leftPetal.moveTo(w * 0.04f, h * 0.10f);
                leftPetal.cubicTo(w * 0.08f, h * 0.04f, w * 0.40f, h * 0.05f, w * 0.42f, h * 0.32f);
                leftPetal.cubicTo(w * 0.44f, h * 0.59f, w * 0.13f, h * 0.67f, w * 0.04f, h * 0.49f);
                leftPetal.close();
                drawPixelLayer(canvas, leftPetal, 0xFFF2FF9A, 0xFF8CEB65, 0xFF187C55);
                Path rightPetal = new Path();
                rightPetal.moveTo(w * 0.44f, h * 0.18f);
                rightPetal.cubicTo(w * 0.62f, h * 0.06f, w * 0.92f, h * 0.07f, w * 0.94f, h * 0.37f);
                rightPetal.cubicTo(w * 0.94f, h * 0.61f, w * 0.83f, h * 0.72f, w * 0.61f, h * 0.56f);
                rightPetal.cubicTo(w * 0.46f, h * 0.46f, w * 0.34f, h * 0.33f, w * 0.44f, h * 0.18f);
                rightPetal.close();
                drawPixelLayer(canvas, rightPetal, 0xFF9AFFF0, 0xFF23D8C4, 0xFF086A8C);
                Path bottomPetal = new Path();
                bottomPetal.moveTo(w * 0.10f, h * 0.76f);
                bottomPetal.cubicTo(w * 0.29f, h * 0.53f, w * 0.67f, h * 0.64f, w * 0.87f, h * 0.91f);
                bottomPetal.cubicTo(w * 0.92f, h * 0.94f, w * 0.34f, h * 0.94f, w * 0.10f, h * 0.76f);
                bottomPetal.close();
                drawPixelLayer(canvas, bottomPetal, 0xFFC7FF9B, 0xFF36C99B, 0xFF145B65);
                return;
            }
            paint.setStyle(Paint.Style.FILL);
            paint.setShader(new LinearGradient(0, 0, w, h,
                    new int[] {0xFF092D24, 0xFF175B3E, 0xFF0D2633},
                    new float[] {0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
            canvas.drawRect(0, 0, w, h, paint);
            paint.setShader(null);

            // Current Pixel-inspired green/teal organic forms: soft, sculpted and luminous.
            Path upperLeaf = new Path();
            upperLeaf.moveTo(w * 0.04f, h * 0.17f);
            upperLeaf.cubicTo(w * 0.02f, h * 0.04f, w * 0.42f, h * 0.04f, w * 0.61f, h * 0.08f);
            upperLeaf.cubicTo(w * 0.83f, h * 0.31f, w * 0.57f, h * 0.47f, w * 0.31f, h * 0.43f);
            upperLeaf.cubicTo(w * 0.10f, h * 0.40f, w * 0.04f, h * 0.35f, w * 0.04f, h * 0.17f);
            upperLeaf.close();
            drawPixelLayer(canvas, upperLeaf, 0xFFF3FF9B, 0xFF72EA82, 0xFF087D5C);

            Path tealForm = new Path();
            tealForm.moveTo(w * 0.40f, h * 0.04f);
            tealForm.cubicTo(w * 0.66f, h * 0.06f, w * 0.92f, h * 0.12f, w * 0.94f, h * 0.40f);
            tealForm.cubicTo(w * 0.96f, h * 0.64f, w * 0.89f, h * 0.72f, w * 0.68f, h * 0.59f);
            tealForm.cubicTo(w * 0.46f, h * 0.46f, w * 0.25f, h * 0.18f, w * 0.40f, h * 0.04f);
            tealForm.close();
            drawPixelLayer(canvas, tealForm, 0xFFB7FFF1, 0xFF24D7B8, 0xFF075C86);

            Path lowerForm = new Path();
            lowerForm.moveTo(w * 0.04f, h * 0.75f);
            lowerForm.cubicTo(w * 0.11f, h * 0.54f, w * 0.41f, h * 0.62f, w * 0.57f, h * 0.82f);
            lowerForm.cubicTo(w * 0.75f, h * 0.92f, w * 0.92f, h * 0.89f, w * 0.94f, h * 0.78f);
            lowerForm.lineTo(w * 0.96f, h * 0.96f);
            lowerForm.lineTo(w * 0.04f, h * 0.96f);
            lowerForm.close();
            drawPixelLayer(canvas, lowerForm, 0xFFE5FF72, 0xFF6DDC48, 0xFF155F45);

            Paint sheen = new Paint(Paint.ANTI_ALIAS_FLAG);
            sheen.setStyle(Paint.Style.STROKE);
            sheen.setStrokeCap(Paint.Cap.ROUND);
            sheen.setStrokeWidth(dp(1.2f));
            sheen.setColor(0x66E9FFE6);
            Path highlight = new Path();
            highlight.moveTo(w * 0.04f, h * 0.19f);
            highlight.cubicTo(w * 0.19f, h * 0.03f, w * 0.41f, h * 0.06f, w * 0.53f, h * 0.20f);
            canvas.drawPath(highlight, sheen);
            sheen.setColor(0x557AF0D0);
            Path highlight2 = new Path();
            highlight2.moveTo(w * 0.59f, h * 0.18f);
            highlight2.cubicTo(w * 0.84f, h * 0.26f, w * 0.91f, h * 0.48f, w * 0.78f, h * 0.59f);
            canvas.drawPath(highlight2, sheen);
        }

        private void drawPixelLayer(Canvas canvas, Path path, int light, int middle, int dark) {
            Paint layer = new Paint(Paint.ANTI_ALIAS_FLAG);
            layer.setStyle(Paint.Style.FILL);
            layer.setShader(new LinearGradient(0, 0, getBounds().width() * 0.82f,
                    getBounds().height(), new int[] {light, middle, dark},
                    new float[] {0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
            canvas.drawPath(path, layer);
            layer.setShader(null);
        }

        private void drawGalaxyWallpaper(Canvas canvas, float w, float h, int variant) {
            if (variant == 2) {
                paint.setShader(new LinearGradient(0, 0, w, h,
                        new int[] {0xFF59636F, 0xFFE5E9EF, 0xFF89939F},
                        new float[] {0f, 0.5f, 1f}, Shader.TileMode.CLAMP));
                paint.setStyle(Paint.Style.FILL);
                canvas.drawRect(0, 0, w, h, paint);
                paint.setShader(null);
                float unit = Math.min(w, h);
                Paint halo = new Paint(Paint.ANTI_ALIAS_FLAG);
                halo.setStyle(Paint.Style.STROKE);
                halo.setStrokeWidth(unit * 0.12f);
                halo.setShader(new LinearGradient(0, 0, w, h,
                        new int[] {0xFF7A8592, 0xFFFFFFFF, 0xFF9BA4AE},
                        new float[] {0f, 0.5f, 1f}, Shader.TileMode.CLAMP));
                canvas.drawCircle(w * 0.65f, h * 0.48f, unit * 0.24f, halo);
                halo.setShader(null);
                halo.setStrokeWidth(unit * 0.06f);
                halo.setColor(0x887B8793);
                canvas.drawArc(new android.graphics.RectF(w * 0.65f - unit * 0.18f,
                        h * 0.48f - unit * 0.18f, w * 0.65f + unit * 0.18f,
                        h * 0.48f + unit * 0.18f), 200, 185, false, halo);
                Paint glint = new Paint(Paint.ANTI_ALIAS_FLAG);
                glint.setColor(0xCCFFFFFF);
                canvas.drawCircle(w * 0.43f, h * 0.10f, dp(2), glint);
                return;
            }
            if (variant == 3) {
                paint.setShader(new LinearGradient(0, 0, w, h,
                        new int[] {0xFF59636F, 0xFFE7EBF0, 0xFF828C97},
                        new float[] {0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
                canvas.drawRect(0, 0, w, h, paint);
                paint.setShader(null);
                Path foldA = new Path();
                foldA.moveTo(w * 0.04f, h * 0.18f);
                foldA.cubicTo(w * 0.18f, h * 0.04f, w * 0.47f, h * 0.10f, w * 0.62f, h * 0.31f);
                foldA.cubicTo(w * 0.80f, h * 0.55f, w * 0.53f, h * 0.73f, w * 0.25f, h * 0.96f);
                foldA.lineTo(w * 0.04f, h * 0.96f);
                foldA.close();
                drawPixelLayer(canvas, foldA, 0xFFFFFFFF, 0xFFBFC7D0, 0xFF606A76);
                Path foldB = new Path();
                foldB.moveTo(w * 0.69f, h * 0.04f);
                foldB.cubicTo(w * 0.92f, h * 0.15f, w * 0.78f, h * 0.39f, w * 0.96f, h * 0.57f);
                foldB.lineTo(w * 0.96f, h * 0.96f);
                foldB.cubicTo(w * 0.72f, h * 0.91f, w * 0.59f, h * 0.73f, w * 0.71f, h * 0.55f);
                foldB.cubicTo(w * 0.86f, h * 0.35f, w * 0.56f, h * 0.14f, w * 0.69f, h * 0.04f);
                foldB.close();
                drawPixelLayer(canvas, foldB, 0xFFFFFFFF, 0xFFE4E8ED, 0xFF7A8591);
                return;
            }
            paint.setStyle(Paint.Style.FILL);
            paint.setShader(new LinearGradient(0, 0, w, h,
                    new int[] {0xFF5C6672, 0xFFE0E4E9, 0xFF87919D},
                    new float[] {0f, 0.48f, 1f}, Shader.TileMode.CLAMP));
            canvas.drawRect(0, 0, w, h, paint);
            paint.setShader(null);

            // Galaxy S-series-inspired metallic S ribbon on a soft silver/graphite canvas.
            Path ribbon = new Path();
            ribbon.moveTo(w * 0.68f, h * 0.18f);
            ribbon.cubicTo(w * 0.35f, h * 0.20f, w * 0.26f, h * 0.35f, w * 0.50f, h * 0.48f);
            ribbon.cubicTo(w * 0.76f, h * 0.62f, w * 0.70f, h * 0.74f, w * 0.32f, h * 0.82f);
            Paint shadow = new Paint(Paint.ANTI_ALIAS_FLAG);
            shadow.setStyle(Paint.Style.STROKE);
            shadow.setStrokeCap(Paint.Cap.ROUND);
            shadow.setStrokeJoin(Paint.Join.ROUND);
            shadow.setStrokeWidth(w * 0.20f);
            shadow.setColor(0x66414B57);
            canvas.save();
            canvas.translate(dp(4), dp(7));
            canvas.drawPath(ribbon, shadow);
            canvas.restore();

            Paint metal = new Paint(Paint.ANTI_ALIAS_FLAG);
            metal.setStyle(Paint.Style.STROKE);
            metal.setStrokeCap(Paint.Cap.ROUND);
            metal.setStrokeJoin(Paint.Join.ROUND);
            metal.setStrokeWidth(w * 0.18f);
            metal.setShader(new LinearGradient(0, 0, w, h,
                    new int[] {0xFFFFFFFF, 0xFFC1C9D2, 0xFFF0F3F6, 0xFF6F7985},
                    new float[] {0f, 0.34f, 0.68f, 1f}, Shader.TileMode.CLAMP));
            canvas.drawPath(ribbon, metal);
            metal.setShader(null);
            metal.setStrokeWidth(dp(1.6f));
            metal.setColor(0x99FFFFFF);
            canvas.drawPath(ribbon, metal);

            Paint glow = new Paint(Paint.ANTI_ALIAS_FLAG);
            glow.setShader(new android.graphics.RadialGradient(w * 0.48f, h * 0.43f,
                    Math.max(w, h) * 0.75f,
                    new int[] {0x44FFFFFF, 0x00FFFFFF}, null, Shader.TileMode.CLAMP));
            canvas.drawRect(0, 0, w, h, glow);
        }

        private void drawGalaxyOrb(Canvas canvas, float cx, float cy, float radius,
                                   int highlight, int midtone, int shadow) {
            Paint orb = new Paint(Paint.ANTI_ALIAS_FLAG);
            orb.setShader(new android.graphics.RadialGradient(
                    cx - radius * 0.30f, cy - radius * 0.34f, radius * 1.48f,
                    new int[] {highlight, midtone, shadow},
                    new float[] {0f, 0.58f, 1f}, Shader.TileMode.CLAMP));
            canvas.drawCircle(cx, cy, radius, orb);
            orb.setShader(null);
            orb.setStyle(Paint.Style.STROKE);
            orb.setStrokeWidth(dp(0.8f));
            orb.setColor(0x30FFFFFF);
            canvas.drawArc(new android.graphics.RectF(cx - radius * 0.83f,
                    cy - radius * 0.83f, cx + radius * 0.83f, cy + radius * 0.83f),
                    205, 112, false, orb);
        }

        @Override public void setAlpha(int alpha) { paint.setAlpha(alpha); invalidateSelf(); }
        @Override public void setColorFilter(ColorFilter colorFilter) { paint.setColorFilter(colorFilter); invalidateSelf(); }
        @Override public int getOpacity() { return PixelFormat.OPAQUE; }
    }

    private String componentKey(ResolveInfo info) {
        return info.activityInfo.packageName + "/" + info.activityInfo.name;
    }

    private void loadApps() {
        Intent query = new Intent(Intent.ACTION_MAIN, null);
        query.addCategory(Intent.CATEGORY_LAUNCHER);
        PackageManager pm = getPackageManager();
        installedApps.clear();
        List<ResolveInfo> found = pm.queryIntentActivities(query, 0);
        for (ResolveInfo info : found) {
            if (!getPackageName().equals(info.activityInfo.packageName)) installedApps.add(info);
        }
        Collections.sort(installedApps, new Comparator<ResolveInfo>() {
            @Override public int compare(ResolveInfo a, ResolveInfo b) {
                return a.loadLabel(getPackageManager()).toString()
                        .compareToIgnoreCase(b.loadLabel(getPackageManager()).toString());
            }
        });
        loadPinnedApps();
        int count = pageCount();
        if (page >= count) page = Math.max(0, count - 1);
    }

    private void loadPinnedApps() {
        homePageCount = Math.max(1, getSharedPreferences(LAUNCHER_PREFS, MODE_PRIVATE).getInt("home_pages", 1));
        pinnedApps.clear();
        SharedPreferences prefs = getSharedPreferences(LAUNCHER_PREFS, MODE_PRIVATE);
        if (!prefs.contains(PINS_KEY)) {
            seedDefaultPins();
            savePinnedApps();
            return;
        }
        String saved = prefs.getString(PINS_KEY, "");
        if (saved.length() == 0) return;
        String[] keys = saved.split("\n");
        for (String key : keys) {
            ResolveInfo info = findApp(key);
            if (info != null && !isPinned(info)) pinnedApps.add(info);
        }
    }

    private ResolveInfo findApp(String key) {
        for (ResolveInfo info : installedApps) {
            if (componentKey(info).equals(key)) return info;
        }
        return null;
    }

    private boolean isFolder(ResolveInfo info) {
        if (info == null) return false;
        String raw = getSharedPreferences(FOLDER_PREFS, MODE_PRIVATE)
                .getString("apps:" + componentKey(info), "");
        return raw.length() > 0 && raw.split("\n").length > 1;
    }

    private String getFolderName(ResolveInfo info) {
        if (info == null) return getString(R.string.launcher_folder);
        return getSharedPreferences(FOLDER_PREFS, MODE_PRIVATE)
                .getString("name:" + componentKey(info), getString(R.string.launcher_folder));
    }

    private List<ResolveInfo> getFolderApps(ResolveInfo folder) {
        List<ResolveInfo> result = new ArrayList<ResolveInfo>();
        if (folder == null) return result;
        String raw = getSharedPreferences(FOLDER_PREFS, MODE_PRIVATE)
                .getString("apps:" + componentKey(folder), "");
        if (raw.length() == 0) return result;
        for (String key : raw.split("\n")) {
            ResolveInfo info = findApp(key);
            if (info != null && !containsComponent(result, key)) result.add(info);
        }
        return result;
    }

    private boolean containsComponent(List<ResolveInfo> list, String key) {
        for (ResolveInfo info : list) if (componentKey(info).equals(key)) return true;
        return false;
    }

    private boolean isPinned(ResolveInfo target) {
        if (target == null) return false;
        String key = componentKey(target);
        for (ResolveInfo info : pinnedApps) {
            if (componentKey(info).equals(key)) return true;
            if (isFolder(info) && containsComponent(getFolderApps(info), key)) return true;
        }
        return false;
    }

    private void seedDefaultPins() {
        String[][] groups = new String[][] {
                {"phone", "dialer", "טלפון"},
                {"message", "sms", "הודעות"},
                {"browser", "chrome", "internet", "דפדפן"},
                {"camera", "מצלמה", "settings", "הגדרות"}
        };
        for (String[] group : groups) {
            if (pinnedApps.size() >= APPS_PER_PAGE) break;
            ResolveInfo match = null;
            for (ResolveInfo info : installedApps) {
                if (isPinned(info)) continue;
                String haystack = (info.loadLabel(getPackageManager()).toString() + " " +
                        info.activityInfo.packageName).toLowerCase(Locale.ROOT);
                for (String term : group) {
                    if (haystack.contains(term.toLowerCase(Locale.ROOT))) {
                        match = info;
                        break;
                    }
                }
                if (match != null) break;
            }
            if (match != null) pinnedApps.add(match);
        }
        for (ResolveInfo info : installedApps) {
            if (pinnedApps.size() >= APPS_PER_PAGE) break;
            if (!isPinned(info)) pinnedApps.add(info);
        }
    }

    private void savePinnedApps() {
        StringBuilder value = new StringBuilder();
        for (ResolveInfo info : pinnedApps) {
            if (value.length() > 0) value.append('\n');
            value.append(componentKey(info));
        }
        getSharedPreferences(LAUNCHER_PREFS, MODE_PRIVATE).edit()
                .putString(PINS_KEY, value.toString()).commit();
    }

    private int pageCount() {
        return Math.max(homePageCount, Math.max(1, (pinnedApps.size() + APPS_PER_PAGE - 1) / APPS_PER_PAGE));
    }

    private void addHomePage() {
        homePageCount = Math.min(12, pageCount() + 1);
        getSharedPreferences(LAUNCHER_PREFS, MODE_PRIVATE).edit().putInt("home_pages", homePageCount).commit();
        page = homePageCount - 1;
        editMode = false;
        showHome(false);
    }

    private void updateClockAndBattery() {
        String time = new SimpleDateFormat("HH:mm", Locale.getDefault()).format(new Date());
        String date = new SimpleDateFormat("EEEE, d MMMM", Locale.getDefault()).format(new Date());
        String battery = batterySummary();
        if (clockView != null) clockView.setText(formatClockForTheme(time));
        if (dateView != null) dateView.setText(date);
        if (batteryView != null) batteryView.setText(battery);
        if (panelClock != null) panelClock.setText(time);
        if (panelDate != null) panelDate.setText(date);
        if (panelBattery != null) panelBattery.setText(battery);
        if (chargingBatteryIndicator != null) {
            Intent statusIntent = registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
            int status = statusIntent == null ? -1 : statusIntent.getIntExtra("status", -1);
            boolean charging = status == android.os.BatteryManager.BATTERY_STATUS_CHARGING ||
                    status == android.os.BatteryManager.BATTERY_STATUS_FULL;
            int level = statusIntent == null ? -1 : statusIntent.getIntExtra("level", -1);
            int scale = statusIntent == null ? 100 : statusIntent.getIntExtra("scale", 100);
            chargingBatteryIndicator.setVisibility(charging && level >= 0 && scale > 0 ? View.VISIBLE : View.GONE);
            if (charging && level >= 0 && scale > 0) chargingBatteryIndicator.setText((level * 100 / scale) + "%");
        }
    }

    private String batterySummary() {
        try {
            Intent battery = registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
            if (battery == null) return "";
            int level = battery.getIntExtra("level", -1);
            int scale = battery.getIntExtra("scale", 100);
            if (level < 0 || scale <= 0) return "";
            return "▰ " + (level * 100 / scale) + "%";
        } catch (RuntimeException ignored) { return ""; }
    }

    private void removeCompactPanelOverlay() {
        if (pageContainer != null && compactPanelView != null) {
            pageContainer.removeView(compactPanelView);
        }
        if (pageContent != null) {
            pageContent.setDescendantFocusability(android.view.ViewGroup.FOCUS_AFTER_DESCENDANTS);
        }
        compactPanelView = null;
        compactQuickTiles.clear();
        compactFocusReadout = null;
    }

    private boolean isHomeAppsHidden() {
        return getSharedPreferences(LAUNCHER_PREFS, MODE_PRIVATE).getBoolean("hide_home_apps", false);
    }

    private void setHomeAppsHidden(boolean hidden) {
        getSharedPreferences(LAUNCHER_PREFS, MODE_PRIVATE).edit().putBoolean("hide_home_apps", hidden).commit();
    }

    private void showHome(boolean focusHandle) {
        // Keep Android's native status bar hidden at all times; QINS draws its own
        // status indicators in the launcher header.
        getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_FULLSCREEN);
        if (root != null && root.getChildCount() > 0) {
            root.getChildAt(0).setVisibility(View.VISIBLE);
            root.getChildAt(0).setPadding(0, 0, 0, 0);
            root.setPadding(dp(homeSidePaddingDp), dp(4), dp(homeSidePaddingDp), dp(3));
        }
        quickPanelPage = 0;
        closeHomeFolder();
        removeCompactPanelOverlay();
        quickPanelVisible = false;
        quickPanelExpanded = false;
        drawerVisible = false;
        pinSelectionMode = false;
        pageContent.removeAllViews();
        pageContent.setBackgroundColor(0x00000000);
        ThemeManager.Appearance a = appearance();
        updateNavigationButton();

        // Classic Stock QINS Launcher mode when Modern UI Update is switched OFF.
        if (!ThemeManager.isModernUiEnabled(this)) {
            showClassicStockHome(a);
            return;
        }

        final String selectedClockStyle = clockStyle(a);
        final SharedPreferences clockPrefs = getSharedPreferences("qins_clock", MODE_PRIVATE);
        final boolean compactClockInTopRow = clockPrefs.getBoolean("clock_compact_top", false);
        final int clockAlignment = clockPrefs.getInt("clock_alignment", 0);
        final int clockHorizontalGravity = clockAlignment == 1 ? Gravity.RIGHT : Gravity.LEFT;
        final boolean nothingMatrixClock = !compactClockInTopRow && ThemeManager.APPEARANCE_NOTHING.equals(a.id) &&
                ("dot".equals(selectedClockStyle) || "stacked".equals(selectedClockStyle));
        final boolean analogClock = "analog".equals(selectedClockStyle);
        LinearLayout top = new LinearLayout(this);
        top.setOrientation(nothingMatrixClock ? LinearLayout.VERTICAL : LinearLayout.HORIZONTAL);
        top.setGravity(nothingMatrixClock ? Gravity.CENTER_HORIZONTAL : Gravity.CENTER_VERTICAL);
        int smallScreen = screenWidthDp() < 210 || screenHeightDp() < 280 ? 1 : 0;
        int topSide = smallScreen == 1 ? 10 : 18;
        int topVertical = compactClockInTopRow ? 2 : (smallScreen == 1 ? 6 : 12);
        top.setPadding(dp(topSide), dp(topVertical), dp(topSide), dp(topVertical));
        // Keep the clock area continuous with the wallpaper rather than masking it with a card.
        top.setBackgroundColor(0x00000000);

        LinearLayout timeBlock = new LinearLayout(this);
        timeBlock.setOrientation(LinearLayout.VERTICAL);
        timeBlock.setGravity((nothingMatrixClock && clockAlignment == 0 ? Gravity.CENTER : Gravity.CENTER_VERTICAL) |
                (clockAlignment == 1 ? Gravity.RIGHT : Gravity.LEFT));
        clockView = nothingMatrixClock ? new NothingDotMatrixClockView(this, "stacked".equals(selectedClockStyle)) :
                (analogClock && !compactClockInTopRow ? new AnalogClockTextView(this, a) : new TextView(this));
        if (nothingMatrixClock) {
            clockView.setGravity(Gravity.CENTER);
            clockView.setMinHeight(dp("stacked".equals(selectedClockStyle) ? (smallScreen == 1 ? 78 : 92) : (smallScreen == 1 ? 58 : 70)));
            clockView.setMinWidth(dp(154));
        } else if (analogClock) {
            clockView.setGravity(Gravity.CENTER);
            clockView.setMinWidth(dp(68));
            clockView.setMinHeight(dp(68));
            clockView.setPadding(0, 0, 0, 0);
            clockView.setTextSize(1);
        }
        int defaultClockColor = nothingMatrixClock ? ("stacked".equals(selectedClockStyle) ? a.accent : 0xFFF7F7F5)
                : (analogClock && !compactClockInTopRow ? 0x00000000 : a.text);
        int customClockColor = getSharedPreferences("qins_clock", MODE_PRIVATE)
                .getInt("clock_text_color_" + a.id, 0);
        clockView.setTextColor((analogClock && !compactClockInTopRow) ? 0x00000000
                : (customClockColor != 0 ? customClockColor : defaultClockColor));
        clockView.setTextSize(compactClockInTopRow ? 13 : clockSizeForTheme(a, smallScreen == 1));
        if (analogClock && !compactClockInTopRow) clockView.setTextSize(1);
        if (compactClockInTopRow && analogClock) clockView.setText("◷ " + new SimpleDateFormat("HH:mm", Locale.getDefault()).format(new Date()));
        clockView.setIncludeFontPadding(false);
        clockView.setTypeface(clockTypefaceForTheme(a), clockTypefaceStyle());
        clockView.setFocusable(true);
        clockView.setFocusableInTouchMode(false);
        clockView.setTextDirection(View.TEXT_DIRECTION_LTR);
        clockView.setGravity(clockHorizontalGravity | Gravity.CENTER_VERTICAL);
        boolean solidClockBackground = clockBackgroundFilled(a);
        int clockBackgroundColor = solidClockBackground ? clockBackgroundColor(a) : 0x00000000;
        int clockBorderColor = solidClockBackground ? a.border : 0x00000000;
        styleSurface(clockView, clockBackgroundColor, clockBorderColor, a.focus, a.cardCornerDp);
        clockView.setPadding(dp(7), dp(4), dp(7), dp(4));
        clockView.setTag("home:clock");
        clockView.setContentDescription("Clock style. Press to customize.");
        clockView.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { showClockStylePicker(); }
        });
        clockView.setOnLongClickListener(new View.OnLongClickListener() {
            @Override public boolean onLongClick(View v) { showClockStylePicker(); return true; }
        });
        if (analogClock && !compactClockInTopRow) timeBlock.addView(clockView, new LinearLayout.LayoutParams(dp(68), dp(68)));
        else timeBlock.addView(clockView, new LinearLayout.LayoutParams(-1, -2));

        dateView = new TextView(this);
        dateView.setTextColor(a.muted);
        dateView.setTextSize(smallScreen == 1 ? 9 : 11);
        dateView.setSingleLine(true);
        dateView.setGravity(clockHorizontalGravity);
        int datePosition = clockPrefs.getInt("date_position", 0);
        if (!compactClockInTopRow) {
            if (datePosition == 1) timeBlock.addView(dateView, 0, new LinearLayout.LayoutParams(-1, -2));
            else if (datePosition == 0) timeBlock.addView(dateView, new LinearLayout.LayoutParams(-1, -2));
        }
        if (nothingMatrixClock) {
            top.addView(timeBlock, new LinearLayout.LayoutParams(-1, -2));
        } else {
            top.addView(timeBlock, new LinearLayout.LayoutParams(0, -2, 1));
        }

        batteryView = new TextView(this);
        batteryView.setTextColor(a.muted);
        batteryView.setTextSize(13);
        batteryView.setGravity(Gravity.RIGHT | Gravity.CENTER_VERTICAL);
        int batteryPosition = getSharedPreferences("qins_clock", MODE_PRIVATE).getInt("battery_position", 0);
        LinearLayout.LayoutParams batteryParams = nothingMatrixClock
                ? new LinearLayout.LayoutParams(-1, dp(17)) : new LinearLayout.LayoutParams(-2, -1);
        if (batteryPosition == 1) top.addView(batteryView, 0, batteryParams);
        else if (batteryPosition == 2) timeBlock.addView(batteryView, new LinearLayout.LayoutParams(-1, dp(18)));
        else top.addView(batteryView, batteryParams);
        LinearLayout.LayoutParams topParams = new LinearLayout.LayoutParams(-1, -2);
        topParams.topMargin = dp(compactClockInTopRow ? 0 : (smallScreen == 1 ? 3 : 9));
        topParams.bottomMargin = dp(compactClockInTopRow ? 2 : (smallScreen == 1 ? 5 : 10));
        LinearLayout homeContent = new LinearLayout(this);
        homeContent.setOrientation(LinearLayout.VERTICAL);
        int clockPosition = getSharedPreferences("qins_clock", MODE_PRIVATE).getInt("clock_position", 0);
        if (clockPosition > 0 && !compactClockInTopRow) {
            View upperSpace = new View(this);
            homeContent.addView(upperSpace, new LinearLayout.LayoutParams(-1, 0, clockPosition == 1 ? 1 : 2));
        }
        homeContent.addView(top, topParams);

        // Widget container directly beneath the clock (only widget sub-elements take focus).
        homeWidgetArea = new LinearLayout(this);
        homeWidgetArea.setOrientation(LinearLayout.VERTICAL);
        homeWidgetArea.setGravity(Gravity.CENTER_HORIZONTAL);
        homeWidgetArea.setClipChildren(false);
        homeWidgetArea.setClipToPadding(false);
        buildHomeWidget(a);
        homeContent.addView(homeWidgetArea, new LinearLayout.LayoutParams(-1, -2));

        // Clean focusable middle gap between clock/widget and Home app icons.
        // Invisible at rest; when focused, displays a minimal focus bar and OK opens App Drawer.
        final QinsuiQuickSettingsManager.OemPalette hp = QinsuiQuickSettingsManager.OemPalette.forContext(this, a.id);
        LinearLayout drawerGap = new LinearLayout(this);
        drawerGap.setOrientation(LinearLayout.VERTICAL);
        drawerGap.setGravity(Gravity.CENTER);
        drawerGap.setMinimumHeight(dp(18));
        drawerGap.setFocusable(true);
        drawerGap.setFocusableInTouchMode(false);
        drawerGap.setClickable(true);
        drawerGap.setClipChildren(false);
        drawerGap.setClipToPadding(false);
        drawerGap.setTag("home:drawer-trigger");
        drawerGap.setContentDescription(getString(R.string.launcher_open_all_apps));
        final View focusBar = new View(this);
        GradientDrawable barShape = new GradientDrawable();
        barShape.setShape(GradientDrawable.RECTANGLE);
        barShape.setCornerRadius(dp(3));
        barShape.setColor(hp.focus);
        focusBar.setBackgroundDrawable(barShape);
        focusBar.setVisibility(View.INVISIBLE);
        drawerGap.addView(focusBar, new LinearLayout.LayoutParams(dp(44), dp(4)));
        drawerGap.setOnFocusChangeListener(new View.OnFocusChangeListener() {
            @Override public void onFocusChange(View v, boolean hasFocus) {
                focusBar.setVisibility(hasFocus ? View.VISIBLE : View.INVISIBLE);
            }
        });
        drawerGap.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                drawerSearchQuery = "";
                drawerPage = 0;
                showDrawer(false);
            }
        });
        homeDrawerTrigger = drawerGap;
        homeContent.addView(drawerGap, new LinearLayout.LayoutParams(-1, 0, 1));
        pageContent.addView(homeContent, new LinearLayout.LayoutParams(-1, 0, 1));

        boolean hideApps = isHomeAppsHidden();
        appRow = new LinearLayout(this);
        appRow.setOrientation(LinearLayout.HORIZONTAL);
        appRow.setGravity(Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        appRow.setPadding(0, dp(3), 0, 0);
        appRow.setClipChildren(false);
        appRow.setClipToPadding(false);
        homeAppRowHeightDp = clamp((int) (screenHeightDp() * 0.34f), 64, 112);

        // The app icons sit directly on the wallpaper. Avoid a second capsule
        // around the whole row: the app artwork itself is the visual container.
        appRow.setBackgroundColor(0x00000000);
        LinearLayout.LayoutParams dockParams = new LinearLayout.LayoutParams(-1, dp(homeAppRowHeightDp));
        dockParams.leftMargin = dp(3);
        dockParams.rightMargin = dp(3);
        dockParams.bottomMargin = dp(2);
        pageContent.addView(appRow, dockParams);
        if (hideApps) {
            appRow.setVisibility(View.GONE);
        } else {
            populateHomeApps(a);
        }

        LinearLayout pages = new LinearLayout(this);
        pages.setGravity(Gravity.CENTER);
        pages.setOrientation(LinearLayout.HORIZONTAL);
        pageDots = new LinearLayout(this);
        pageDots.setGravity(Gravity.CENTER);
        pageDots.setOrientation(LinearLayout.HORIZONTAL);
        pages.addView(pageDots, new LinearLayout.LayoutParams(-2, dp(20)));
        LinearLayout.LayoutParams pageParams = new LinearLayout.LayoutParams(-1,
                dp(screenHeightDp() < 280 ? 18 : 22));
        pageParams.topMargin = 0;
        pageContent.addView(pages, pageParams);
        if (hideApps) {
            pages.setVisibility(View.GONE);
        } else {
            updatePageDots();
        }

        if (editMode && !hideApps) buildEditBar(a);
        updateClockAndBattery();
        updateNavigationButton();

        if (editMode && !hideApps && selectedHomeIndex >= 0) focusHomeIndex(selectedHomeIndex);
        else drawerGap.requestFocus();
        markCleanHomeEntered();
    }

    /** Classic stock QINS launcher home layout when the Modern UI Update toggle is turned OFF. */
    private void showClassicStockHome(ThemeManager.Appearance a) {
        LinearLayout container = new LinearLayout(this);
        container.setBackgroundColor(0xFF000000);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setGravity(Gravity.CENTER_HORIZONTAL);
        container.setPadding(dp(12), dp(14), dp(12), dp(8));

        clockView = new TextView(this);
        clockView.setTextColor(0xFFFFFFFF);
        clockView.setTextSize(42);
        clockView.setTypeface(Typeface.DEFAULT, Typeface.NORMAL);
        clockView.setGravity(Gravity.CENTER);
        clockView.setTextDirection(View.TEXT_DIRECTION_LTR);
        clockView.setFocusable(true);
        clockView.setFocusableInTouchMode(false);
        clockView.setTag("home:clock");
        container.addView(clockView, new LinearLayout.LayoutParams(-1, -2));

        dateView = new TextView(this);
        dateView.setTextColor(0xFFB5B8C0);
        dateView.setTextSize(12);
        dateView.setGravity(Gravity.CENTER);
        container.addView(dateView, new LinearLayout.LayoutParams(-1, -2));

        batteryView = new TextView(this);
        batteryView.setTextColor(0xFF9AA0AA);
        batteryView.setTextSize(11);
        batteryView.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(-1, -2);
        bp.topMargin = dp(4);
        container.addView(batteryView, bp);

        LinearLayout spacer = new LinearLayout(this);
        spacer.setOrientation(LinearLayout.VERTICAL);
        spacer.setGravity(Gravity.CENTER);
        spacer.setFocusable(true);
        spacer.setFocusableInTouchMode(false);
        spacer.setClickable(true);
        spacer.setTag("home:drawer-trigger");
        spacer.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { drawerSearchQuery = ""; drawerPage = 0; showDrawer(false); }
        });
        homeWidgetArea = null;
        homeDrawerTrigger = spacer;
        container.addView(spacer, new LinearLayout.LayoutParams(-1, 0, 1f));

        appRow = new LinearLayout(this);
        appRow.setOrientation(LinearLayout.HORIZONTAL);
        appRow.setGravity(Gravity.CENTER);
        homeAppRowHeightDp = 72;
        if (!isHomeAppsHidden()) {
            populateHomeApps(a);
            container.addView(appRow, new LinearLayout.LayoutParams(-1, dp(72)));
        }

        // Classic QINS bottom softkey bar (Dialer / Menu / Apps)
        LinearLayout softBar = new LinearLayout(this);
        softBar.setOrientation(LinearLayout.HORIZONTAL);
        softBar.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        softBar.setGravity(Gravity.CENTER_VERTICAL);
        softBar.setPadding(dp(4), dp(6), dp(4), dp(2));
        TextView leftSoft = new TextView(this);
        leftSoft.setText(R.string.launcher_apps);
        leftSoft.setTextColor(0xFFFFFFFF);
        leftSoft.setTextSize(11);
        leftSoft.setGravity(Gravity.LEFT);
        leftSoft.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { drawerPage = 0; showDrawer(false); }
        });
        softBar.addView(leftSoft, new LinearLayout.LayoutParams(0, -2, 1f));

        TextView centerSoft = new TextView(this);
        centerSoft.setText("QINS");
        centerSoft.setTextColor(0xFF7B818C);
        centerSoft.setTextSize(9);
        centerSoft.setGravity(Gravity.CENTER);
        softBar.addView(centerSoft, new LinearLayout.LayoutParams(0, -2, 1f));

        TextView rightSoft = new TextView(this);
        rightSoft.setText("הגדרות");
        rightSoft.setTextColor(0xFFFFFFFF);
        rightSoft.setTextSize(11);
        rightSoft.setGravity(Gravity.RIGHT);
        rightSoft.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { startActivity(new Intent(QinsLauncherActivity.this, AppMenuActivity.class)); }
        });
        softBar.addView(rightSoft, new LinearLayout.LayoutParams(0, -2, 1f));
        container.addView(softBar, new LinearLayout.LayoutParams(-1, dp(28)));

        pageDots = null;
        pageContent.addView(container, new LinearLayout.LayoutParams(-1, -1));
        updateClockAndBattery();
        updateNavigationButton();
        spacer.requestFocus();
    }

    private void refreshHomeWidget() {
        if (homeWidgetArea == null || quickPanelVisible || drawerVisible) return;
        View focused = getCurrentFocus();
        Object savedTag = focused != null ? focused.getTag() : null;
        homeWidgetArea.removeAllViews();
        buildHomeWidget(appearance());
        if (savedTag instanceof String && ((String) savedTag).startsWith("home:widget-")) {
            View restored = findViewByTagRecursive(homeWidgetArea, (String) savedTag);
            if (restored != null && restored.isFocusable()) restored.requestFocus();
        }
    }

    private View findViewByTagRecursive(View rootView, String targetTag) {
        if (rootView == null || targetTag == null) return null;
        if (targetTag.equals(rootView.getTag())) return rootView;
        if (rootView instanceof android.view.ViewGroup) {
            android.view.ViewGroup g = (android.view.ViewGroup) rootView;
            for (int i = 0; i < g.getChildCount(); i++) {
                View found = findViewByTagRecursive(g.getChildAt(i), targetTag);
                if (found != null) return found;
            }
        }
        return null;
    }

    private boolean isAudioCurrentlyPlaying() {
        try {
            AudioManager am = (AudioManager) getSystemService(AUDIO_SERVICE);
            if (am != null && am.isMusicActive()) return true;
        } catch (RuntimeException ignored) { }
        return NotificationBridgeService.isBroadcastPlaying();
    }

    private void openPreferredMusicPlayer(String explicitPackage) {
        String pkg = explicitPackage;
        if (pkg == null || pkg.length() == 0) {
            pkg = getSharedPreferences("qins_music_widget", MODE_PRIVATE).getString("player_package", "");
        }
        if (pkg != null && pkg.length() > 0) {
            try {
                Intent launch = getPackageManager().getLaunchIntentForPackage(pkg);
                if (launch != null) { startActivity(launch); return; }
            } catch (RuntimeException ignored) { }
        }
        // Try standard Android 4.4 Music intent before falling back to Music Widget settings.
        try {
            Intent music = new Intent("android.intent.action.MUSIC_PLAYER");
            music.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            if (music.resolveActivity(getPackageManager()) != null) {
                startActivity(music);
                return;
            }
        } catch (RuntimeException ignored) { }
        startActivity(new Intent(QinsLauncherActivity.this, MusicWidgetSettingsActivity.class));
    }

    private void scheduleWidgetRefresh() {
        if (homeWidgetArea == null) return;
        homeWidgetArea.postDelayed(new Runnable() {
            @Override public void run() { refreshHomeWidget(); }
        }, 450);
        homeWidgetArea.postDelayed(new Runnable() {
            @Override public void run() { refreshHomeWidget(); }
        }, 1150);
    }

    private void buildHomeWidget(ThemeManager.Appearance a) {
        if (homeWidgetArea == null) return;
        final QinsuiQuickSettingsManager.OemPalette p =
                QinsuiQuickSettingsManager.OemPalette.forContext(this, a.id);
        final boolean pixel = ThemeManager.APPEARANCE_PIXEL.equals(a.id);
        final boolean nothing = ThemeManager.APPEARANCE_NOTHING.equals(a.id);
        final float cardRadius = nothing ? 18f : (pixel ? 22f : 24f);

        int mediaPage = getSharedPreferences(LAUNCHER_PREFS, MODE_PRIVATE).getInt("home_media_widget_page", 0);
        android.content.SharedPreferences musicPrefs = getSharedPreferences("qins_music_widget", MODE_PRIVATE);
        final String selectedPlayer = musicPrefs.getString("player_package", "");

        List<NotificationBridgeService.NotificationItem> all = NotificationBridgeService.snapshot();
        ArrayList<NotificationBridgeService.NotificationItem> items = new ArrayList<NotificationBridgeService.NotificationItem>();
        NotificationBridgeService.NotificationItem missedCallItem = null;
        for (NotificationBridgeService.NotificationItem item : all) {
            if (item.media && page == mediaPage &&
                    (selectedPlayer.length() == 0 || selectedPlayer.equals(item.packageName))) {
                items.add(item);
            } else if (item.missedCall && missedCallItem == null) {
                missedCallItem = item;
            }
        }

        // Resolve display data across NotificationListener, Android 4.4 music broadcasts, and live AudioManager state.
        final NotificationBridgeService.NotificationItem notifItem;
        if (!items.isEmpty()) {
            homeWidgetIndex = Math.max(0, Math.min(homeWidgetIndex, items.size() - 1));
            notifItem = items.get(homeWidgetIndex);
        } else if (missedCallItem != null && page != mediaPage) {
            notifItem = missedCallItem;
        } else {
            notifItem = null;
        }

        final NotificationBridgeService.BroadcastTrack btTrack = NotificationBridgeService.getBroadcastTrack();
        final boolean isPlaying = isAudioCurrentlyPlaying();
        final boolean isMissedCall = notifItem != null && notifItem.missedCall;

        if (notifItem == null && page != mediaPage) return;

        final String displayTitle;
        final String displaySubtitle;
        final String targetPkg;
        final Bitmap artworkBmp = (notifItem != null && notifItem.artwork != null && !notifItem.artwork.isRecycled())
                ? notifItem.artwork : null;

        if (notifItem != null) {
            displayTitle = notifItem.title;
            displaySubtitle = notifItem.text;
            targetPkg = notifItem.packageName;
        } else if (btTrack != null && (btTrack.title.length() > 0 || btTrack.artist.length() > 0)) {
            displayTitle = btTrack.title.length() > 0 ? btTrack.title : (isPlaying ? "מוזיקה מתנגנת" : "נגן מוזיקה");
            displaySubtitle = btTrack.artist.length() > 0 ? btTrack.artist : btTrack.album;
            targetPkg = btTrack.packageName.length() > 0 ? btTrack.packageName : selectedPlayer;
        } else if (isPlaying) {
            displayTitle = "מוזיקה מתנגנת";
            displaySubtitle = "לחץ לשליטה או לפתיחת הנגן";
            targetPkg = selectedPlayer;
        } else {
            displayTitle = nothing ? "MUSIC PLAYER" : "נגן מוזיקה";
            displaySubtitle = NotificationBridgeService.isAccessEnabled(this)
                    ? "לחץ ▶ לניגון · לחיצה ארוכה להגדרות"
                    : "לחץ ▶ לניגון · לחץ כאן לפתיחת נגן";
            targetPkg = selectedPlayer;
        }

        // Outer OEM Card (non-focusable container so child top-row and transport buttons navigate cleanly!)
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(9), dp(7), dp(9), dp(8));
        card.setTag("home:widget-card");
        GradientDrawable cardBg = new GradientDrawable();
        cardBg.setShape(GradientDrawable.RECTANGLE);
        cardBg.setColor(p.card);
        cardBg.setCornerRadius(dp(cardRadius));
        if (nothing || !p.dark) cardBg.setStroke(dp(1), p.border);
        else cardBg.setStroke(dp(1), (p.border & 0x00FFFFFF) | 0x55000000);
        card.setBackgroundDrawable(cardBg);

        // Top clickable & focusable track info block (OK opens player/settings, Long Press opens widget menu)
        LinearLayout infoRow = new LinearLayout(this);
        infoRow.setOrientation(LinearLayout.HORIZONTAL);
        infoRow.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        infoRow.setGravity(Gravity.CENTER_VERTICAL);
        infoRow.setPadding(dp(4), dp(3), dp(4), dp(3));
        infoRow.setFocusable(true);
        infoRow.setFocusableInTouchMode(false);
        infoRow.setClickable(true);
        infoRow.setLongClickable(true);
        infoRow.setTag("home:widget-info");
        styleSurface(infoRow, 0x00000000, 0x00000000, p.focus, 14f);

        if (!isMissedCall && musicPrefs.getBoolean("show_artwork", true)) {
            FrameLayout artWrap = new FrameLayout(this);
            GradientDrawable artBg = new GradientDrawable();
            artBg.setShape(nothing ? GradientDrawable.OVAL : GradientDrawable.RECTANGLE);
            if (!nothing) artBg.setCornerRadius(dp(11));
            artBg.setColor(isPlaying ? ((p.accent & 0x00FFFFFF) | 0x26000000) : p.tileInactive);
            artWrap.setBackgroundDrawable(artBg);
            artWrap.setPadding(dp(2), dp(2), dp(2), dp(2));
            if (artworkBmp != null) {
                ImageView artwork = new ImageView(this);
                artwork.setImageBitmap(artworkBmp);
                artwork.setScaleType(ImageView.ScaleType.CENTER_CROP);
                artwork.setContentDescription("Album artwork");
                artWrap.addView(artwork, new FrameLayout.LayoutParams(-1, -1));
            } else {
                QinsGlyphView note = new QinsGlyphView(this, "media", p.accent);
                note.setVisualStyle(a.id);
                artWrap.addView(note, new FrameLayout.LayoutParams(dp(19), dp(19), Gravity.CENTER));
            }
            LinearLayout.LayoutParams artLp = new LinearLayout.LayoutParams(dp(40), dp(40));
            artLp.rightMargin = dp(9);
            infoRow.addView(artWrap, artLp);
        }

        LinearLayout textBlock = new LinearLayout(this);
        textBlock.setOrientation(LinearLayout.VERTICAL);

        // Compact live status line
        LinearLayout statusLine = new LinearLayout(this);
        statusLine.setOrientation(LinearLayout.HORIZONTAL);
        statusLine.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        statusLine.setGravity(Gravity.CENTER_VERTICAL);
        View liveDot = new View(this);
        GradientDrawable dotBg = new GradientDrawable();
        dotBg.setShape(GradientDrawable.OVAL);
        dotBg.setColor(isPlaying ? p.accent : p.muted);
        liveDot.setBackgroundDrawable(dotBg);
        LinearLayout.LayoutParams dotLp = new LinearLayout.LayoutParams(dp(6), dp(6));
        dotLp.rightMargin = dp(5);
        statusLine.addView(liveDot, dotLp);
        TextView hdr = new TextView(this);
        String hdrStr = isMissedCall ? getString(R.string.launcher_missed_call)
                : (isPlaying ? (nothing ? "NOW PLAYING · LIVE" : "מתנגן כעת")
                : (nothing ? "MUSIC" : getString(R.string.launcher_now_playing)));
        hdr.setText(hdrStr);
        hdr.setTextColor(isPlaying ? p.accent : p.muted);
        hdr.setTextSize(8.5f);
        hdr.setTypeface(p.mono ? Typeface.MONOSPACE : Typeface.SANS_SERIF, Typeface.BOLD);
        statusLine.addView(hdr);
        textBlock.addView(statusLine);

        if (musicPrefs.getBoolean("show_title", true)) {
            TextView title = new TextView(this);
            title.setText(displayTitle);
            title.setTextColor(p.text);
            title.setTextSize(12);
            title.setTypeface(p.mono ? Typeface.MONOSPACE : Typeface.SANS_SERIF, Typeface.BOLD);
            title.setSingleLine(true);
            title.setEllipsize(android.text.TextUtils.TruncateAt.END);
            textBlock.addView(title);
        }
        if (musicPrefs.getBoolean("show_artist", true) && displaySubtitle != null && displaySubtitle.length() > 0) {
            TextView detail = new TextView(this);
            detail.setText(displaySubtitle);
            detail.setTextColor(p.muted);
            detail.setTextSize(9.5f);
            detail.setSingleLine(true);
            detail.setEllipsize(android.text.TextUtils.TruncateAt.END);
            textBlock.addView(detail);
        }
        infoRow.addView(textBlock, new LinearLayout.LayoutParams(0, -2, 1f));
        infoRow.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { openPreferredMusicPlayer(targetPkg); }
        });
        infoRow.setOnLongClickListener(new View.OnLongClickListener() {
            @Override public boolean onLongClick(View v) { showMusicWidgetActions(); return true; }
        });
        card.addView(infoRow, new LinearLayout.LayoutParams(-1, -2));

        // Always-available playback transport controls (Previous / Play-Pause / Next)
        if (!isMissedCall && musicPrefs.getBoolean("show_controls", true)) {
            LinearLayout controls = new LinearLayout(this);
            controls.setOrientation(LinearLayout.HORIZONTAL);
            controls.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
            controls.setGravity(Gravity.CENTER);
            LinearLayout.LayoutParams ctrlRowLp = new LinearLayout.LayoutParams(-1, dp(34));
            ctrlRowLp.topMargin = dp(6);

            // Match notification PendingIntents to Prev / PlayPause / Next when available, else reliable media keys
            int prevActionIdx = -1, playActionIdx = -1, nextActionIdx = -1;
            if (notifItem != null && notifItem.actions != null && notifItem.actionTitles != null) {
                for (int i = 0; i < notifItem.actions.length; i++) {
                    if (notifItem.actions[i] == null) continue;
                    String lbl = notifItem.actionTitles[i] == null ? "" : notifItem.actionTitles[i].toLowerCase(Locale.US);
                    if (lbl.contains("prev") || lbl.contains("הקודם")) prevActionIdx = i;
                    else if (lbl.contains("next") || lbl.contains("skip") || lbl.contains("הבא")) nextActionIdx = i;
                    else if (lbl.contains("play") || lbl.contains("pause") || lbl.contains("הפעל") || lbl.contains("השהה")) playActionIdx = i;
                }
            }

            final int[] keys = new int[] {
                    KeyEvent.KEYCODE_MEDIA_PREVIOUS,
                    KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE,
                    KeyEvent.KEYCODE_MEDIA_NEXT
            };
            final int[] actionIndices = new int[] {prevActionIdx, playActionIdx, nextActionIdx};
            final String[] glyphs = new String[] {"‹", isPlaying ? "Ⅱ" : "▶", "›"};

            for (int i = 0; i < 3; i++) {
                final int mediaKey = keys[i];
                final int actIdx = actionIndices[i];
                final boolean isPrimary = (i == 1);
                TextView button = new TextView(this);
                button.setTag("home:widget-btn:" + i);
                button.setText(glyphs[i]);
                button.setGravity(Gravity.CENTER);
                button.setIncludeFontPadding(false);
                button.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
                button.setFocusable(true);
                button.setFocusableInTouchMode(false);
                button.setClickable(true);
                button.setLongClickable(true);

                int btnFill;
                int btnBorder;
                int btnTextColor;
                float btnRadius;
                int btnHeightDp;
                float btnWeight;
                if (nothing) {
                    // Nothing OS 3: sleek compact high-contrast circles with zero crowding on 240px width
                    btnFill = isPrimary ? p.accent : 0xFF222226;
                    btnBorder = isPrimary ? p.accent : p.border;
                    btnTextColor = isPrimary ? 0xFFFFFFFF : p.text;
                    btnRadius = 15f;
                    btnHeightDp = 28;
                    btnWeight = isPrimary ? 1.15f : 1f;
                    button.setTextSize(isPrimary ? 12 : 15);
                } else if (pixel) {
                    // Android 16 Material 3 Expressive: expressive squircle Play + tonal circular Prev/Next
                    btnFill = isPrimary ? p.tileActive : p.tileInactive;
                    btnBorder = 0x00000000;
                    btnTextColor = isPrimary ? p.textOnActive : p.text;
                    btnRadius = isPrimary ? 12f : 18f;
                    btnHeightDp = 32;
                    btnWeight = isPrimary ? 1.30f : 1f;
                    button.setTextSize(isPrimary ? 13 : 16);
                } else {
                    // One UI 9: clean borderless One UI Play pill + transparent borderless Prev/Next chevrons
                    btnFill = isPrimary ? p.tileActive : 0x00000000;
                    btnBorder = 0x00000000;
                    btnTextColor = isPrimary ? p.textOnActive : p.text;
                    btnRadius = 18f;
                    btnHeightDp = 32;
                    btnWeight = isPrimary ? 1.25f : 1f;
                    button.setTextSize(isPrimary ? 13 : 17);
                }
                button.setTextColor(btnTextColor);
                styleSurface(button, btnFill, btnBorder, p.focus, btnRadius);
                LinearLayout.LayoutParams btnLp = new LinearLayout.LayoutParams(0, dp(btnHeightDp), btnWeight);
                btnLp.leftMargin = dp(nothing ? 2 : 3);
                btnLp.rightMargin = dp(nothing ? 2 : 3);
                controls.addView(button, btnLp);

                button.setOnClickListener(new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        Runnable runAction = new Runnable() {
                            @Override public void run() {
                                if (notifItem != null && actIdx >= 0) {
                                    NotificationBridgeService.sendAction(notifItem, actIdx);
                                } else {
                                    NotificationBridgeService.sendMediaKey(QinsLauncherActivity.this, mediaKey, targetPkg);
                                }
                                scheduleWidgetRefresh();
                            }
                        };
                        if (pixel) animatePixelTileBounce(v, runAction);
                        else runAction.run();
                    }
                });
                button.setOnLongClickListener(new View.OnLongClickListener() {
                    @Override public boolean onLongClick(View v) { showMusicWidgetActions(); return true; }
                });
            }
            card.addView(controls, ctrlRowLp);
        }

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.leftMargin = dp(4);
        lp.rightMargin = dp(4);
        lp.topMargin = dp(4);
        homeWidgetArea.addView(card, lp);
    }

    private void showMusicWidgetActions() {
        final QinsuiQuickSettingsManager.OemPalette p =
                QinsuiQuickSettingsManager.OemPalette.forContext(this, appearance().id);
        final String[] actions = new String[] {"עריכת הגדרות ווידג'ט מוזיקה", "העבר ווידג'ט לעמוד בית אחר"};
        android.app.AlertDialog dialog = new android.app.AlertDialog.Builder(this)
                .setTitle("ווידג'ט מוזיקה")
                .setItems(actions, new android.content.DialogInterface.OnClickListener() {
                    @Override public void onClick(android.content.DialogInterface dialog, int which) {
                        if (which == 0) startActivity(new Intent(QinsLauncherActivity.this, MusicWidgetSettingsActivity.class));
                        else showHomeWidgetPagePicker();
                    }
                }).setNegativeButton("ביטול", null).create();
        dialog.show();
        KeyboardSupport.styleDialogButtons(dialog, p);
    }

    private void showHomeWidgetPagePicker() {
        final int count = Math.max(1, pageCount());
        final String[] labels = new String[count];
        for (int i = 0; i < count; i++) labels[i] = "Home page " + (i + 1);
        int selected = getSharedPreferences(LAUNCHER_PREFS, MODE_PRIVATE)
                .getInt("home_media_widget_page", 0);
        selected = Math.max(0, Math.min(selected, count - 1));
        new android.app.AlertDialog.Builder(this)
                .setTitle("Move music widget to")
                .setSingleChoiceItems(labels, selected,
                        new android.content.DialogInterface.OnClickListener() {
                    @Override public void onClick(android.content.DialogInterface dialog, int which) {
                        getSharedPreferences(LAUNCHER_PREFS, MODE_PRIVATE).edit()
                                .putInt("home_media_widget_page", which).commit();
                        dialog.dismiss();
                        showHome(false);
                    }
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private boolean quickPanelClosing = false;

    private void animateQuickShadeOpen(View target) {
        if (target == null) return;
        target.animate().cancel();
        target.setAlpha(0f);
        target.setTranslationY(-dp(34));
        target.animate()
                .alpha(1f)
                .translationY(0f)
                .setDuration(180)
                .setInterpolator(new android.view.animation.DecelerateInterpolator())
                .start();
    }

    private void closeQuickPanelAnimated(final Runnable onClosed) {
        if (quickPanelClosing) return;
        final View target = (!quickPanelExpanded && compactPanelView != null)
                ? compactPanelView : quickPanelScrollView;
        if (target == null) {
            if (onClosed != null) onClosed.run();
            return;
        }
        quickPanelClosing = true;
        target.animate().cancel();
        target.animate()
                .alpha(0f)
                .translationY(-dp(30))
                .setDuration(130)
                .setInterpolator(new android.view.animation.AccelerateInterpolator())
                .withEndAction(new Runnable() {
                    @Override public void run() {
                        quickPanelClosing = false;
                        target.setAlpha(1f);
                        target.setTranslationY(0f);
                        if (onClosed != null) onClosed.run();
                    }
                }).start();
    }

    private void animatePixelTileBounce(final View target, final Runnable after) {
        if (target == null) {
            if (after != null) after.run();
            return;
        }
        target.animate().cancel();
        target.animate()
                .scaleX(0.88f).scaleY(0.88f)
                .setDuration(70)
                .withEndAction(new Runnable() {
                    @Override public void run() {
                        target.animate()
                                .scaleX(1f).scaleY(1f)
                                .setDuration(110)
                                .start();
                        if (after != null) after.run();
                    }
                }).start();
    }

    private void showCompactQuickPanel(boolean focusFirst) {
        int previousIndex = compactFocusIndex;
        boolean shouldAnimate = focusFirst && (!quickPanelVisible || quickPanelExpanded);
        quickPanelPage = 0;
        wifiState = null; bluetoothState = null; soundState = null;
        wifiTile = null; bluetoothTile = null; soundTile = null; flashlightTile = null;
        showHome(false);
        // Keep the compact controls attached cleanly to the physical top edge.
        getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_FULLSCREEN);
        if (root != null && root.getChildCount() > 0) {
            root.getChildAt(0).setVisibility(View.GONE);
            root.setPadding(dp(homeSidePaddingDp), dp(4), dp(homeSidePaddingDp), dp(3));
        }
        // Prevent D-pad navigation from escaping behind the compact shade onto Home views.
        if (pageContent != null) {
            pageContent.setDescendantFocusability(android.view.ViewGroup.FOCUS_BLOCK_DESCENDANTS);
        }
        quickPanelVisible = true;
        quickPanelExpanded = false;
        ThemeManager.Appearance a = appearance();
        QinsuiQuickSettingsManager.OemPalette p = QinsuiQuickSettingsManager.OemPalette.forContext(this, a.id);
        boolean classic = !ThemeManager.isModernUiEnabled(this);
        boolean galaxy = !classic && ThemeManager.APPEARANCE_GALAXY.equals(a.id);
        final boolean pixel = !classic && ThemeManager.APPEARANCE_PIXEL.equals(a.id);
        boolean nothing = !classic && ThemeManager.APPEARANCE_NOTHING.equals(a.id);

        LinearLayout compact = new LinearLayout(this);
        compact.setOrientation(LinearLayout.VERTICAL);
        compact.setPadding(dp(8), dp(nothing ? 8 : 10), dp(8), dp(7));
        compact.setDescendantFocusability(android.view.ViewGroup.FOCUS_AFTER_DESCENDANTS);
        GradientDrawable compactShape = new GradientDrawable();
        compactShape.setShape(GradientDrawable.RECTANGLE);
        int compactFill = classic ? 0xF0141416
                : (nothing ? 0xF8111114 : (galaxy ? p.card : (p.dark ? 0xF5141A16 : p.card)));
        int compactStroke = classic ? 0xFF33353A
                : (nothing ? 0xFF2B2B30 : (pixel ? (p.dark ? 0xFF2B362E : p.border) : p.border));
        compactShape.setColor(compactFill);
        compactShape.setCornerRadius(dp(classic ? 10 : (galaxy ? 28 : (pixel ? 26 : 20))));
        compactShape.setStroke(dp(1), compactStroke);
        compact.setBackgroundDrawable(compactShape);
        compact.setContentDescription("Quick settings. Long press to edit shortcuts.");
        compact.setOnLongClickListener(new View.OnLongClickListener() {
            @Override public boolean onLongClick(View v) {
                showQuickSettingsEditor(true);
                return true;
            }
        });

        // Subtle OEM-specific compact shade header bar so each theme feels unmistakably native.
        if (!classic) {
            LinearLayout compactHdr = new LinearLayout(this);
            compactHdr.setOrientation(LinearLayout.HORIZONTAL);
            compactHdr.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
            compactHdr.setGravity(Gravity.CENTER_VERTICAL);
            compactHdr.setPadding(dp(4), 0, dp(4), dp(5));

            TextView hdrTime = new TextView(this);
            String nowStr = new SimpleDateFormat("HH:mm", Locale.getDefault()).format(new Date());
            hdrTime.setText(nothing ? ("QUICK · " + nowStr) : nowStr);
            hdrTime.setTextColor(nothing ? p.text : p.muted);
            hdrTime.setTextSize(nothing ? 9 : 10);
            hdrTime.setTypeface(nothing ? Typeface.MONOSPACE : Typeface.SANS_SERIF, Typeface.BOLD);
            compactHdr.addView(hdrTime, new LinearLayout.LayoutParams(0, -2, 1f));

            if (nothing) {
                View redDot = new View(this);
                GradientDrawable dotBg = new GradientDrawable();
                dotBg.setShape(GradientDrawable.OVAL);
                dotBg.setColor(0xFFD71921);
                redDot.setBackgroundDrawable(dotBg);
                compactHdr.addView(redDot, new LinearLayout.LayoutParams(dp(6), dp(6)));
            } else {
                TextView hdrTag = new TextView(this);
                hdrTag.setText(pixel ? "Pixel" : "One UI");
                hdrTag.setTextColor(p.accent);
                hdrTag.setTextSize(9);
                hdrTag.setTypeface(Typeface.SANS_SERIF, Typeface.BOLD);
                compactHdr.addView(hdrTag, new LinearLayout.LayoutParams(-2, -2));
            }
            compact.addView(compactHdr, new LinearLayout.LayoutParams(-1, -2));
        }

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        row.setGravity(Gravity.CENTER);
        compactQuickTiles.clear();
        String[] keys = getQuickTileKeys();
        int tileHeightDp = 76;
        for (int i = 0; i < 4; i++) {
            final int index = i;
            final String key = keys[i];
            View tile = compactQuickTile(key, a, p, index);
            tile.setId(View.generateViewId());
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(tileHeightDp), 1);
            if (i > 0) lp.leftMargin = dp(nothing ? 6 : 5);
            row.addView(tile, lp);
            compactQuickTiles.add(tile);
            tile.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    compactFocusIndex = index;
                    if (pixel) {
                        animatePixelTileBounce(v, new Runnable() {
                            @Override public void run() { performQuickAction(key); }
                        });
                    } else {
                        performQuickAction(key);
                    }
                }
            });
            tile.setOnLongClickListener(new View.OnLongClickListener() {
                @Override public boolean onLongClick(View v) {
                    openQuickSetting(key);
                    return true;
                }
            });
        }
        // Wire horizontal D-pad links deterministically across the 4 compact tiles.
        for (int i = 0; i < compactQuickTiles.size(); i++) {
            View t = compactQuickTiles.get(i);
            t.setNextFocusLeftId(compactQuickTiles.get(Math.max(0, i - 1)).getId());
            t.setNextFocusRightId(compactQuickTiles.get(Math.min(compactQuickTiles.size() - 1, i + 1)).getId());
            t.setNextFocusUpId(t.getId());
            t.setNextFocusDownId(t.getId());
        }
        compact.addView(row, new LinearLayout.LayoutParams(-1, dp(tileHeightDp + 2)));

        // Focused-tile status readout bar.
        compactFocusReadout = new TextView(this);
        compactFocusReadout.setGravity(Gravity.CENTER);
        compactFocusReadout.setSingleLine(true);
        compactFocusReadout.setEllipsize(android.text.TextUtils.TruncateAt.END);
        compactFocusReadout.setTextSize(nothing ? 9 : 10);
        compactFocusReadout.setTextColor(p.muted);
        if (nothing) compactFocusReadout.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        LinearLayout.LayoutParams readoutParams = new LinearLayout.LayoutParams(-1, -2);
        readoutParams.topMargin = dp(3);
        compact.addView(compactFocusReadout, readoutParams);

        View handle = new View(this);
        GradientDrawable handlePill = new GradientDrawable();
        handlePill.setShape(GradientDrawable.RECTANGLE);
        handlePill.setCornerRadius(dp(2));
        handlePill.setColor(nothing ? 0xFFD71921 : (pixel ? p.accent : p.muted));
        handle.setBackgroundDrawable(handlePill);
        LinearLayout.LayoutParams handleParams = new LinearLayout.LayoutParams(dp(nothing ? 40 : 34), dp(3));
        handleParams.gravity = Gravity.CENTER_HORIZONTAL;
        handleParams.topMargin = dp(5);
        compact.addView(handle, handleParams);

        compactPanelView = compact;
        FrameLayout.LayoutParams overlayParams = new FrameLayout.LayoutParams(
                -1, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.TOP | Gravity.CENTER_HORIZONTAL);
        overlayParams.topMargin = dp(2);
        pageContainer.addView(compact, overlayParams);
        // Explicitly raise the compact shade above home content.
        compact.setVisibility(View.VISIBLE);
        compact.bringToFront();
        pageContainer.requestLayout();
        pageContainer.invalidate();
        updateNavigationButton();
        updateQuickStates();
        if (!compactQuickTiles.isEmpty()) {
            compactFocusIndex = focusFirst ? 0 : Math.max(0, Math.min(compactQuickTiles.size() - 1, previousIndex));
            final View initialTile = compactQuickTiles.get(compactFocusIndex);
            initialTile.requestFocus();
            // Refresh visual immediately so the initial focused tile shows its bright focus cursor right away.
            updateQuickStates();
            updateCompactFocusReadout();
        }
        if (shouldAnimate) animateQuickShadeOpen(compact);
    }

    private boolean isCompactQuickTileTag(Object tag) {
        return tag instanceof String &&
                (((String) tag).startsWith("compact-quick:") || "compact-quick-tile".equals(tag));
    }

    private void updateCompactFocusReadout() {
        if (compactFocusReadout == null || compactQuickTiles.isEmpty()) return;
        int idx = Math.max(0, Math.min(compactQuickTiles.size() - 1, compactFocusIndex));
        String[] keys = getQuickTileKeys();
        String key = idx < keys.length ? keys[idx] : "";
        View tile = compactQuickTiles.get(idx);
        TextView stateView = (TextView) tile.findViewWithTag("compact-state");
        String stateText = stateView == null ? "" : stateView.getText().toString().trim();
        ThemeManager.Appearance a = appearance();
        QinsuiQuickSettingsManager.OemPalette p = QinsuiQuickSettingsManager.OemPalette.forContext(this, a.id);
        String label = quickLabel(key);
        String summary = stateText.length() > 0 ? (label + "  ·  " + stateText) : label;
        compactFocusReadout.setText(p.mono ? summary.toUpperCase(Locale.US) : summary);
        compactFocusReadout.setTextColor(p.muted);
    }

    private String[] getQuickTileKeys() {
        String saved = getSharedPreferences(QUICK_PREFS, MODE_PRIVATE).getString("order", "");
        String[] defaults = new String[] {"sound", "bluetooth", "settings", "theme"};
        if (saved.length() == 0) return defaults;
        String[] parts = saved.split(",");
        String[] result = new String[4];
        for (int i = 0; i < 4; i++) result[i] = i < parts.length && isQuickOption(parts[i]) ? parts[i] : defaults[i];
        return result;
    }

    private boolean isQuickOption(String key) {
        for (String option : QUICK_OPTIONS) if (option.equals(key)) return true;
        return false;
    }

    private void saveQuickTileKeys(String[] keys) {
        StringBuilder value = new StringBuilder();
        for (int i = 0; i < 4; i++) { if (i > 0) value.append(','); value.append(keys[i]); }
        getSharedPreferences(QUICK_PREFS, MODE_PRIVATE).edit().putString("order", value.toString()).commit();
    }

    private String glyphForQuickKey(String key) {
        return QinsuiQuickSettingsManager.glyphForActionKey(key);
    }

    private void registerQuickTile(final String key, final View tile, final TextView state) {
        if ("wifi".equals(key)) { wifiTile = tile; wifiState = state; }
        else if ("bluetooth".equals(key)) { bluetoothTile = tile; bluetoothState = state; }
        else if ("sound".equals(key)) { soundTile = tile; soundState = state; }
        else if ("flashlight".equals(key)) { flashlightTile = tile; flashlightState = state; }
        tile.setOnFocusChangeListener(new View.OnFocusChangeListener() {
            @Override public void onFocusChange(View view, boolean focused) {
                if (focused && isCompactQuickTileTag(view.getTag())) {
                    int idx = compactQuickTiles.indexOf(view);
                    if (idx >= 0) compactFocusIndex = idx;
                    updateCompactFocusReadout();
                }
                String currentState = state == null ? "" : state.getText().toString();
                boolean active = "ON".equals(currentState) ||
                        ("sound".equals(key) && "Sound".equals(currentState)) ||
                        ("dark_mode".equals(key) && ThemeManager.isDarkMode(QinsLauncherActivity.this));
                updateQuickTileVisual(key, tile, active);
            }
        });
        // Apply the initial state as well as later focus changes. The compact panel
        // is rebuilt often, so relying only on a focus transition can leave its
        // first selected tile without a visible indicator.
        String currentState = state == null ? "" : state.getText().toString();
        boolean active = "ON".equals(currentState) ||
                ("sound".equals(key) && "Sound".equals(currentState)) ||
                ("dark_mode".equals(key) && ThemeManager.isDarkMode(QinsLauncherActivity.this));
        updateQuickTileVisual(key, tile, active);
    }

    private View compactQuickTile(String key, ThemeManager.Appearance a,
                                  QinsuiQuickSettingsManager.OemPalette p, int index) {
        final boolean galaxy = ThemeManager.APPEARANCE_GALAXY.equals(a.id);
        final boolean pixel = ThemeManager.APPEARANCE_PIXEL.equals(a.id);
        final boolean nothing = ThemeManager.APPEARANCE_NOTHING.equals(a.id);

        LinearLayout tile = new LinearLayout(this);
        tile.setOrientation(LinearLayout.VERTICAL);
        tile.setGravity(Gravity.CENTER);
        tile.setPadding(dp(2), dp(2), dp(2), dp(2));

        FrameLayout iconWrap = new FrameLayout(this);
        int iconBox = 48;
        GradientDrawable shape = new GradientDrawable();
        shape.setShape(pixel ? GradientDrawable.RECTANGLE : GradientDrawable.OVAL);
        if (pixel) shape.setCornerRadius(dp(iconBox / 2));
        shape.setColor(nothing && p.dark ? p.card : p.tileInactive);
        iconWrap.setBackgroundDrawable(shape);
        iconWrap.setTag("quick-icon-shape");

        QinsGlyphView icon = new QinsGlyphView(this, glyphForQuickKey(key), p.text);
        icon.setVisualStyle(a.id);
        icon.setTag("quick-glyph");
        int glyphSize = 27;
        iconWrap.addView(icon, new FrameLayout.LayoutParams(
                dp(glyphSize), dp(glyphSize), Gravity.CENTER));
        tile.addView(iconWrap, new LinearLayout.LayoutParams(dp(iconBox), dp(iconBox)));

        TextView text = new TextView(this);
        text.setText(nothing ? quickLabel(key).toUpperCase(Locale.US) : quickLabel(key));
        text.setTextColor(p.text);
        text.setTextSize(8);
        text.setGravity(Gravity.CENTER);
        text.setSingleLine(true);
        text.setIncludeFontPadding(false);
        text.setEllipsize(android.text.TextUtils.TruncateAt.END);
        if (nothing) text.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        // Show crisp single-line label underneath all compact buttons across all themes.
        text.setVisibility(View.VISIBLE);
        LinearLayout.LayoutParams textParams = new LinearLayout.LayoutParams(-1, -2);
        textParams.topMargin = dp(4);
        tile.addView(text, textParams);

        TextView state = new TextView(this);
        state.setTextColor(p.muted);
        state.setTextSize(7);
        state.setGravity(Gravity.CENTER);
        state.setSingleLine(true);
        state.setVisibility(View.GONE);
        tile.addView(state);

        text.setTag("compact-label");
        state.setTag("compact-state");
        tile.setTag("compact-quick:" + key + "#" + index);
        tile.setContentDescription(quickLabel(key));
        tile.setFocusable(true);
        tile.setFocusableInTouchMode(false);
        tile.setClickable(true);
        tile.setLongClickable(true);
        tile.setBackgroundColor(0x00000000);
        registerQuickTile(key, tile, state);
        return tile;
    }

    private String[] quickLabels() {
        return new String[] {getString(R.string.launcher_sound), getString(R.string.launcher_bluetooth),
                getString(R.string.launcher_settings), getString(R.string.launcher_theme), getString(R.string.launcher_wifi),
                getString(R.string.launcher_brightness), getString(R.string.launcher_volume),
                "Flashlight", "Hotspot", "Do not disturb", "Dark mode"};
    }

    private String quickLabel(String key) {
        for (int i = 0; i < QUICK_OPTIONS.length; i++) if (QUICK_OPTIONS[i].equals(key)) return quickLabels()[i];
        if ("clock".equals(key)) return "Clock";
        if ("location".equals(key)) return "Location";
        if ("airplane".equals(key)) return "Airplane";
        if ("media".equals(key)) return "Music";
        if ("notifications".equals(key)) return getString(R.string.launcher_notifications_tab);
        if ("home".equals(key)) return getString(R.string.launcher_home);
        if ("apps".equals(key)) return getString(R.string.launcher_apps);
        return key;
    }

    private void showQuickSlotPicker() {
        final String[] slots = new String[] {"Shortcut 1", "Shortcut 2", "Shortcut 3", "Shortcut 4"};
        new android.app.AlertDialog.Builder(this)
                .setTitle(getString(R.string.launcher_edit_compact_controls))
                .setItems(slots, new android.content.DialogInterface.OnClickListener() {
                    @Override public void onClick(android.content.DialogInterface dialog, int which) {
                        showQuickTileEditor(which);
                    }
                }).setNegativeButton("Done", null).show();
    }

    private void showQuickTileEditor(final int index) {
        final String[] keys = getQuickTileKeys();
        new android.app.AlertDialog.Builder(this)
                .setTitle(getString(R.string.launcher_choose_shortcut, index + 1))
                .setItems(quickLabels(), new android.content.DialogInterface.OnClickListener() {
                    @Override public void onClick(android.content.DialogInterface dialog, int which) {
                        keys[index] = QUICK_OPTIONS[which];
                        saveQuickTileKeys(keys);
                        showCompactQuickPanel(true);
                    }
                }).setNegativeButton("Cancel", null).show();
    }

    private boolean openQuickSetting(String rawKey) {
        String key = rawKey == null ? "" : rawKey;
        int hash = key.indexOf('#');
        if (hash >= 0) key = key.substring(0, hash);
        try {
            if ("theme".equals(key)) { showThemeEditor(); return true; }
            if ("media".equals(key)) {
                startActivity(new Intent(this, MusicWidgetSettingsActivity.class));
                return true;
            }
            if ("notifications".equals(key)) { openNotificationAccessSettings(); return true; }
            if ("hotspot".equals(key)) { openHotspotSettings(); return true; }
            if ("flashlight".equals(key)) {
                android.widget.Toast.makeText(this, "לפנס אין מסך הגדרות נפרד במכשיר",
                        android.widget.Toast.LENGTH_SHORT).show();
                return true;
            }
            Intent intent;
            if ("bluetooth".equals(key)) intent = new Intent(Settings.ACTION_BLUETOOTH_SETTINGS);
            else if ("wifi".equals(key)) intent = new Intent(Settings.ACTION_WIFI_SETTINGS);
            else if ("sound".equals(key) || "volume".equals(key) || "dnd".equals(key)) intent = new Intent(Settings.ACTION_SOUND_SETTINGS);
            else if ("brightness".equals(key) || "dark_mode".equals(key) || "dark-mode".equals(key) || "sleep".equals(key)) intent = new Intent(Settings.ACTION_DISPLAY_SETTINGS);
            else if ("location".equals(key)) intent = new Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS);
            else if ("airplane".equals(key)) intent = new Intent(Settings.ACTION_AIRPLANE_MODE_SETTINGS);
            else if ("clock".equals(key)) intent = new Intent(Settings.ACTION_DATE_SETTINGS);
            else if ("apps".equals(key)) intent = new Intent(Settings.ACTION_APPLICATION_SETTINGS);
            else if ("home".equals(key)) {
                Intent h = new Intent("android.settings.HOME_SETTINGS");
                intent = h.resolveActivity(getPackageManager()) != null ? h : new Intent(Settings.ACTION_SETTINGS);
            } else intent = new Intent(Settings.ACTION_SETTINGS);

            if (intent.resolveActivity(getPackageManager()) == null) {
                intent = new Intent(Settings.ACTION_SETTINGS);
            }
            startActivity(intent);
            return true;
        } catch (RuntimeException error) {
            android.widget.Toast.makeText(this, R.string.launcher_settings_unavailable,
                    android.widget.Toast.LENGTH_SHORT).show();
            return true;
        }
    }

    private void updateSoundGlyph(View tile, int mode) {
        if (tile == null) return;
        QinsGlyphView glyph = findQuickGlyph(tile);
        if (glyph == null) return;
        glyph.setGlyph(mode == AudioManager.RINGER_MODE_SILENT ? "sound-muted" :
                (mode == AudioManager.RINGER_MODE_VIBRATE ? "sound-vibrate" : "sound"));
    }

    private QinsGlyphView findQuickGlyph(View view) {
        if (view instanceof QinsGlyphView && "quick-glyph".equals(view.getTag())) return (QinsGlyphView) view;
        if (view instanceof android.view.ViewGroup) {
            android.view.ViewGroup group = (android.view.ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                QinsGlyphView found = findQuickGlyph(group.getChildAt(i));
                if (found != null) return found;
            }
        }
        return null;
    }

    private void openSystemSettings() {
        try { startActivity(new Intent(Settings.ACTION_SETTINGS)); }
        catch (RuntimeException ignored) {
            android.widget.Toast.makeText(this, "Settings unavailable", android.widget.Toast.LENGTH_SHORT).show();
        }
    }

    private void performQuickAction(String key) {
        if ("wifi".equals(key)) toggleWifi();
        else if ("bluetooth".equals(key)) toggleBluetooth();
        else if ("sound".equals(key)) toggleSound();
        else if ("settings".equals(key)) openSystemSettings();
        else if ("theme".equals(key)) cycleAppearance();
        else if ("brightness".equals(key) || "volume".equals(key)) showQuickPanel(true);
        else if ("flashlight".equals(key)) toggleFlashlight();
        else if ("hotspot".equals(key)) openHotspotSettings();
        else if ("dnd".equals(key)) toggleDoNotDisturb();
        else if ("dark_mode".equals(key)) {
            ThemeManager.toggleDarkMode(this);
            if (quickPanelVisible && quickPanelExpanded) showQuickPanel(false);
            else if (quickPanelVisible) showCompactQuickPanel(false);
            else showHome(false);
        }
    }

    private QinsGlyphView pageArrow(String symbol, ThemeManager.Appearance a) {
        QinsGlyphView button = new QinsGlyphView(this, symbol, a.muted);
        button.setVisualStyle(a.id);
        button.setFocusable(true);
        button.setFocusableInTouchMode(false);
        styleSurface(button, a.backgroundAlt, a.border, a.focus, a.tileCornerDp);
        return button;
    }

    private Drawable loadThemedAppIcon(ResolveInfo info) {
        PackageManager pm = getPackageManager();
        if (info == null) return pm.getDefaultActivityIcon();

        // Preserve the installed application's original launcher artwork in every
        // surface. Do not apply third-party icon packs, masks, monochrome filters,
        // synthetic backgrounds or container shapes.
        try {
            Drawable original = info.loadIcon(pm);
            if (original != null) return original;
        } catch (RuntimeException ignored) { }

        try {
            if (info.activityInfo != null && info.activityInfo.applicationInfo != null) {
                Drawable original = info.activityInfo.applicationInfo.loadIcon(pm);
                if (original != null) return original;
            }
        } catch (RuntimeException ignored) { }

        try {
            if (info.activityInfo != null) {
                return pm.getApplicationIcon(info.activityInfo.packageName);
            }
        } catch (PackageManager.NameNotFoundException ignored) {
        } catch (RuntimeException ignored) { }
        return pm.getDefaultActivityIcon();
    }

    private void populateHomeApps(ThemeManager.Appearance a) {
        appRow.removeAllViews();
        int start = page * APPS_PER_PAGE;
        for (int slot = 0; slot < APPS_PER_PAGE; slot++) {
            final int absoluteIndex = start + slot;
            if (absoluteIndex >= pinnedApps.size()) {
                TextView add = new TextView(this);
                add.setText("");
                add.setContentDescription("Empty home slot");
                add.setTextSize(27);
                add.setGravity(Gravity.CENTER);
                add.setTextColor(a.muted);
                add.setFocusable(true);
                add.setFocusableInTouchMode(false);
                add.setTag("home-empty:" + absoluteIndex);
                styleSurface(add, 0x00000000, 0x00000000, a.focus, a.tileCornerDp);
                add.setOnClickListener(new View.OnClickListener() {
                    @Override public void onClick(View v) { showDrawer(true); }
                });
                appRow.addView(add, new LinearLayout.LayoutParams(0, dp(homeAppRowHeightDp - 2), 1));
                continue;
            }

            final ResolveInfo info = pinnedApps.get(absoluteIndex);
            final Intent launch = launchIntent(info);
            LinearLayout tile = new LinearLayout(this);
            tile.setOrientation(LinearLayout.VERTICAL);
            tile.setGravity(Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
            tile.setPadding(dp(2), dp(4), dp(2), dp(2));
            tile.setClickable(true);
            tile.setFocusable(true);
            tile.setFocusableInTouchMode(false);
            tile.setLongClickable(true);
            tile.setTag("home:" + absoluteIndex);

            float iconScale = getSharedPreferences("qins_home_layout", MODE_PRIVATE)
                    .getFloat("icon_scale", 1.0f);
            int iconFrameSize = clamp(Math.round((screenWidthDp() / 4 - 12) * iconScale), 38, 76);
            int iconSize = Math.round(iconFrameSize * 0.96f);
            FrameLayout iconFrame = new FrameLayout(this);
            // No circular "app bubble": Nothing's monochrome identity comes from
            // the icon artwork and the rest of the dark interface, not a badge behind it.
            iconFrame.setBackgroundColor(0x00000000);
            if (isFolder(info)) {
                LinearLayout miniIcons = new LinearLayout(this);
                miniIcons.setGravity(Gravity.CENTER);
                miniIcons.setOrientation(LinearLayout.VERTICAL);
                List<ResolveInfo> folderApps = getFolderApps(info);
                int previewCount = Math.min(4, folderApps.size());
                int miniSize = previewCount >= 4 ? 10 : (previewCount >= 3 ? 12 : 15);
                for (int miniRow = 0; miniRow < (previewCount + 1) / 2; miniRow++) {
                    LinearLayout miniRowView = new LinearLayout(this);
                    miniRowView.setGravity(Gravity.CENTER);
                    for (int miniCol = 0; miniCol < 2; miniCol++) {
                        int mini = miniRow * 2 + miniCol;
                        if (mini >= previewCount) {
                            miniRowView.addView(new View(this), new LinearLayout.LayoutParams(dp(miniSize), dp(miniSize)));
                            continue;
                        }
                        ImageView smallIcon = new ImageView(this);
                        smallIcon.setImageDrawable(loadThemedAppIcon(folderApps.get(mini)));
                        smallIcon.setScaleType(ImageView.ScaleType.FIT_CENTER);

                        LinearLayout.LayoutParams miniParams = new LinearLayout.LayoutParams(dp(miniSize), dp(miniSize));
                        miniParams.setMargins(dp(1), dp(1), dp(1), dp(1));
                        miniRowView.addView(smallIcon, miniParams);
                    }
                    miniIcons.addView(miniRowView, new LinearLayout.LayoutParams(-2, -2));
                }
                iconFrame.addView(miniIcons, new FrameLayout.LayoutParams(-1, dp(28), Gravity.CENTER));
            } else {
                final ImageView icon = new ImageView(this);
                icon.setImageDrawable(loadThemedAppIcon(info));
                icon.setScaleType(ImageView.ScaleType.FIT_CENTER);

                FrameLayout.LayoutParams iconParams = new FrameLayout.LayoutParams(
                        dp(iconSize), dp(iconSize), Gravity.CENTER);
                iconFrame.addView(icon, iconParams);
            }
            LinearLayout.LayoutParams frameParams = new LinearLayout.LayoutParams(
                    dp(iconFrameSize), dp(iconFrameSize));
            frameParams.gravity = Gravity.CENTER_HORIZONTAL;
            frameParams.bottomMargin = dp(4);
            tile.addView(iconFrame, frameParams);

            TextView label = new TextView(this);
            label.setText(isFolder(info) ? getFolderName(info) : info.loadLabel(getPackageManager()));
            tile.setContentDescription(label.getText() + ". Long press to edit.");
            label.setTextColor(a.text);
            label.setTextSize(screenWidthDp() < 210 ? 9 : 11);
            label.setGravity(Gravity.CENTER);
            label.setSingleLine(true);
            label.setEllipsize(android.text.TextUtils.TruncateAt.END);
            tile.addView(label, new LinearLayout.LayoutParams(-1, -2));

            boolean selected = editMode && selectedHomeIndex == absoluteIndex;
            styleSurface(tile, selected ? a.tileActive : 0x00000000,
                    selected ? a.accent : 0x00000000, a.focus,
                    a.monochrome ? 5f : 17f);
            tile.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    if (editMode) {
                        selectedHomeIndex = absoluteIndex;
                        showHome(false);
                    } else {
                        if (isFolder(info)) openHomeFolder(info);
                        else launchApp(info);
                    }
                }
            });
            tile.setOnLongClickListener(new View.OnLongClickListener() {
                @Override public boolean onLongClick(View v) {
                    enterEditMode(absoluteIndex);
                    return true;
                }
            });
            appRow.addView(tile, new LinearLayout.LayoutParams(0, dp(homeAppRowHeightDp - 2), 1));
        }
    }

    private void launchApp(ResolveInfo info) {
        if (info == null) return;
        try {
            getSharedPreferences("qins_usage", MODE_PRIVATE).edit()
                    .putInt("count:" + componentKey(info),
                            getSharedPreferences("qins_usage", MODE_PRIVATE)
                                    .getInt("count:" + componentKey(info), 0) + 1)
                    .putLong("last:" + componentKey(info), System.currentTimeMillis())
                    .commit();
            startActivity(launchIntent(info));
        } catch (RuntimeException ignored) {
            android.widget.Toast.makeText(this, "App unavailable", android.widget.Toast.LENGTH_SHORT).show();
        }
    }

    private List<ResolveInfo> getFrequentlyUsedApps(int limit) {
        final SharedPreferences usage = getSharedPreferences("qins_usage", MODE_PRIVATE);
        List<ResolveInfo> frequent = new ArrayList<ResolveInfo>();
        for (ResolveInfo info : installedApps) {
            if (usage.getInt("count:" + componentKey(info), 0) > 0 && !isDrawerFolderMember(info) && !isDrawerAppHidden(info)) frequent.add(info);
        }
        Collections.sort(frequent, new Comparator<ResolveInfo>() {
            @Override public int compare(ResolveInfo left, ResolveInfo right) {
                int lc = usage.getInt("count:" + componentKey(left), 0);
                int rc = usage.getInt("count:" + componentKey(right), 0);
                if (lc != rc) return rc - lc;
                long lt = usage.getLong("last:" + componentKey(left), 0L);
                long rt = usage.getLong("last:" + componentKey(right), 0L);
                return lt == rt ? 0 : (lt > rt ? -1 : 1);
            }
        });
        if (frequent.size() > limit) {
            return new ArrayList<ResolveInfo>(frequent.subList(0, limit));
        }
        return frequent;
    }

    private Intent launchIntent(ResolveInfo info) {
        Intent launch = new Intent(Intent.ACTION_MAIN);
        launch.addCategory(Intent.CATEGORY_LAUNCHER);
        launch.setClassName(info.activityInfo.packageName, info.activityInfo.name);
        launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        return launch;
    }

    private void updatePageDots() {
        if (pageDots == null) return;
        pageDots.removeAllViews();
        int count = pageCount();
        int visible = Math.min(7, count);
        int start = Math.max(0, Math.min(page - 3, count - visible));
        for (int i = 0; i < visible; i++) {
            final int targetPage = start + i;
            TextView dot = new TextView(this);
            dot.setText(targetPage == page ? "●" : "○");
            dot.setTextColor(targetPage == page ? appearance().accent : appearance().muted);
            dot.setTextSize(targetPage == page ? 14 : 12);
            dot.setGravity(Gravity.CENTER);
            dot.setFocusable(true);
            dot.setFocusableInTouchMode(false);
            dot.setTag("page-dot:" + targetPage);
            dot.setContentDescription("Page " + (targetPage + 1));
            dot.setPadding(dp(5), 0, dp(5), 0);
            styleSurface(dot, 0x00000000, 0x00000000, appearance().accent, 12);
            dot.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    page = targetPage;
                    editMode = false;
                    showHome(false);
                }
            });
            dot.setOnLongClickListener(new View.OnLongClickListener() {
                @Override public boolean onLongClick(View v) { showAddPageDialog(); return true; }
            });
            pageDots.addView(dot, new LinearLayout.LayoutParams(dp(26), -1));
        }
    }

    private void focusPageDot(int targetPage) {
        if (pageDots == null) return;
        for (int i = 0; i < pageDots.getChildCount(); i++) {
            View dot = pageDots.getChildAt(i);
            if (dot.getTag() instanceof String &&
                    ("page-dot:" + targetPage).equals(dot.getTag())) {
                dot.requestFocus();
                return;
            }
        }
    }

    private boolean isRtlLayout() {
        return android.os.Build.VERSION.SDK_INT >= 17 &&
                getResources().getConfiguration().getLayoutDirection() == View.LAYOUT_DIRECTION_RTL;
    }

    private void changePage(int delta, int focusSlot) {
        int target = page + delta;
        if (target < 0 || target >= pageCount()) return;
        page = target;
        editMode = false;
        selectedHomeIndex = -1;
        showHome(false);
        // Keep the D-pad on the matching edge of the new page instead of
        // unexpectedly jumping to the first icon on every page transition.
        if (appRow != null && appRow.getChildCount() > 0) {
            int slot = Math.max(0, Math.min(focusSlot, appRow.getChildCount() - 1));
            appRow.getChildAt(slot).requestFocus();
        }
    }

    private void enterEditMode(int absoluteIndex) {
        if (absoluteIndex < 0 || absoluteIndex >= pinnedApps.size()) return;
        editMode = true;
        selectedHomeIndex = absoluteIndex;
        page = absoluteIndex / APPS_PER_PAGE;
        showHome(false);
        focusHomeIndex(absoluteIndex);
    }

    private void focusHomeIndex(int absoluteIndex) {
        if (appRow == null) return;
        int slot = absoluteIndex - page * APPS_PER_PAGE;
        if (slot >= 0 && slot < appRow.getChildCount()) appRow.getChildAt(slot).requestFocus();
    }

    private void buildEditBar(ThemeManager.Appearance a) {
        editBar = new LinearLayout(this);
        editBar.setOrientation(LinearLayout.HORIZONTAL);
        editBar.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams barParams = new LinearLayout.LayoutParams(-1, dp(44));
        barParams.topMargin = dp(7);
        pageContent.addView(editBar, barParams);

        addEditAction("left", a, "Move app left", new View.OnClickListener() {
            @Override public void onClick(View v) { moveSelectedApp(-1); }
        });
        addEditAction("right", a, "Move app right", new View.OnClickListener() {
            @Override public void onClick(View v) { moveSelectedApp(1); }
        });
        addEditAction("add", a, "Add applications", new View.OnClickListener() {
            @Override public void onClick(View v) { showDrawer(true); }
        });
        addEditAction("scale", a, "Home icon size", new View.OnClickListener() {
            @Override public void onClick(View v) { showHomeIconSizePicker(); }
        });
        addEditAction("folder", a, "Create or manage folder", new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (selectedHomeIndex >= 0 && selectedHomeIndex < pinnedApps.size()) {
                    ResolveInfo selected = pinnedApps.get(selectedHomeIndex);
                    if (isFolder(selected)) showFolderActions(selected);
                    else showCreateFolderPicker();
                }
            }
        });
        addEditAction("remove", a, "Remove app from Home", new View.OnClickListener() {
            @Override public void onClick(View v) { removeSelectedApp(); }
        });
        addEditAction("done", a, "Finish editing", new View.OnClickListener() {
            @Override public void onClick(View v) {
                editMode = false;
                selectedHomeIndex = -1;
                showHome(false);
            }
        });
    }

    private void addEditAction(String glyph, ThemeManager.Appearance a, String description,
                               View.OnClickListener listener) {
        QinsGlyphView button = new QinsGlyphView(this, glyph, a.text);
        button.setVisualStyle(a.id);
        button.setContentDescription(description);
        button.setFocusable(true);
        button.setFocusableInTouchMode(false);
        styleSurface(button, a.surface, a.border, a.focus, a.tileCornerDp);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, -1, 1);
        params.setMargins(dp(3), 0, dp(3), 0);
        editBar.addView(button, params);
        button.setOnClickListener(listener);
    }

    private void showHomeIconSizePicker() {
        final String[] labels = new String[] {"Default", "Large · 115%", "Larger · 130%", "Maximum · 145%"};
        final float[] scales = new float[] {1.0f, 1.15f, 1.30f, 1.45f};
        float current = getSharedPreferences("qins_home_layout", MODE_PRIVATE).getFloat("icon_scale", 1.0f);
        int selected = 0;
        for (int i = 0; i < scales.length; i++) if (Math.abs(scales[i] - current) < 0.02f) selected = i;
        new android.app.AlertDialog.Builder(this).setTitle("Home icon size")
                .setSingleChoiceItems(labels, selected, new android.content.DialogInterface.OnClickListener() {
                    @Override public void onClick(android.content.DialogInterface dialog, int which) {
                        getSharedPreferences("qins_home_layout", MODE_PRIVATE).edit()
                                .putFloat("icon_scale", scales[which]).commit();
                        dialog.dismiss();
                        showHome(false);
                    }
                }).setNegativeButton(android.R.string.cancel, null).show();
    }

    private void moveSelectedApp(int delta) {
        int target = selectedHomeIndex + delta;
        if (selectedHomeIndex < 0 || target < 0 || target >= pinnedApps.size()) return;
        Collections.swap(pinnedApps, selectedHomeIndex, target);
        selectedHomeIndex = target;
        page = target / APPS_PER_PAGE;
        savePinnedApps();
        showHome(false);
        focusHomeIndex(target);
    }

    private void showCreateFolderPicker() {
        if (selectedHomeIndex < 0 || selectedHomeIndex >= pinnedApps.size()) return;
        final ResolveInfo first = pinnedApps.get(selectedHomeIndex);
        if (isFolder(first)) { showFolderActions(first); return; }
        final List<ResolveInfo> candidates = new ArrayList<ResolveInfo>();
        for (ResolveInfo candidate : installedApps) {
            if (candidate == first || isFolder(candidate)) continue;
            boolean alreadyInAnotherFolder = isPinned(candidate) && !pinnedApps.contains(candidate);
            if (!alreadyInAnotherFolder) candidates.add(candidate);
        }
        if (candidates.isEmpty()) {
            android.widget.Toast.makeText(this, R.string.launcher_folder_empty,
                    android.widget.Toast.LENGTH_SHORT).show();
            return;
        }
        String[] labels = new String[candidates.size()];
        for (int i = 0; i < candidates.size(); i++) {
            labels[i] = candidates.get(i).loadLabel(getPackageManager()).toString();
        }
        new android.app.AlertDialog.Builder(this)
                .setTitle(R.string.launcher_choose_folder_app)
                .setItems(labels, new android.content.DialogInterface.OnClickListener() {
                    @Override public void onClick(android.content.DialogInterface dialog, int which) {
                        createHomeFolder(candidates.get(which));
                    }
                }).setNegativeButton(android.R.string.cancel, null).show();
    }

    private void createHomeFolder(ResolveInfo second) {
        if (selectedHomeIndex < 0 || selectedHomeIndex >= pinnedApps.size() || second == null) return;
        ResolveInfo first = pinnedApps.get(selectedHomeIndex);
        if (isFolder(first) || isFolder(second)) return;
        String firstKey = componentKey(first);
        String secondKey = componentKey(second);
        if (firstKey.equals(secondKey)) return;
        int secondIndex = pinnedApps.indexOf(second);
        SharedPreferences.Editor editor = getSharedPreferences(FOLDER_PREFS, MODE_PRIVATE).edit();
        editor.putString("apps:" + firstKey, firstKey + "\n" + secondKey);
        editor.putString("name:" + firstKey, getString(R.string.launcher_folder));
        editor.commit();
        if (secondIndex >= 0) {
            pinnedApps.remove(secondIndex);
            if (secondIndex < selectedHomeIndex) selectedHomeIndex--;
        }
        page = selectedHomeIndex / APPS_PER_PAGE;
        savePinnedApps();
        showHome(false);
        focusHomeIndex(selectedHomeIndex);
    }

    private void closeHomeFolder() {
        if (pageContainer != null && folderOverlay != null) {
            pageContainer.removeView(folderOverlay);
        }
        folderOverlay = null;
    }

    private void openHomeFolder(final ResolveInfo folder) {
        closeHomeFolder();
        final List<ResolveInfo> apps = getFolderApps(folder);
        if (apps.isEmpty()) return;
        final ThemeManager.Appearance a = appearance();

        FrameLayout scrim = new FrameLayout(this);
        scrim.setBackgroundColor(0x66000000);
        scrim.setClickable(true);
        scrim.setFocusable(true);
        scrim.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { closeHomeFolder(); }
        });

        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setGravity(Gravity.CENTER_HORIZONTAL);
        panel.setPadding(dp(12), dp(10), dp(12), dp(10));
        GradientDrawable panelBackground = new GradientDrawable();
        panelBackground.setColor(0x99151A21);
        panelBackground.setCornerRadius(dp(a.cardCornerDp));
        panelBackground.setStroke(dp(1), 0x66FFFFFF);
        panel.setBackgroundDrawable(panelBackground);
        panel.setClickable(true);
        panel.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { /* consume taps inside the folder surface */ }
        });

        LinearLayout titleRow = new LinearLayout(this);
        titleRow.setGravity(Gravity.CENTER_VERTICAL);
        TextView title = new TextView(this);
        title.setText(getFolderName(folder));
        title.setTextColor(0xFFF6F6F6);
        title.setTextSize(14);
        title.setGravity(Gravity.CENTER);
        titleRow.addView(title, new LinearLayout.LayoutParams(0, dp(32), 1));
        TextView close = new TextView(this);
        close.setText("×");
        close.setTextColor(0xCCFFFFFF);
        close.setTextSize(19);
        close.setGravity(Gravity.CENTER);
        close.setFocusable(true);
        close.setFocusableInTouchMode(false);
        styleSurface(close, 0x00000000, 0x00000000, a.accent, 16);
        close.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { closeHomeFolder(); }
        });
        titleRow.addView(close, new LinearLayout.LayoutParams(dp(30), dp(30)));
        panel.addView(titleRow, new LinearLayout.LayoutParams(-1, dp(34)));

        ScrollView scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(false);
        int columns = 2;
        int rows = (apps.size() + columns - 1) / columns;
        LinearLayout grid = new LinearLayout(this);
        grid.setOrientation(LinearLayout.VERTICAL);
        grid.setPadding(0, dp(4), 0, dp(2));
        View first = null;
        for (int rowIndex = 0; rowIndex < rows; rowIndex++) {
            LinearLayout row = new LinearLayout(this);
            row.setGravity(Gravity.CENTER);
            for (int col = 0; col < columns; col++) {
                final int index = rowIndex * columns + col;
                if (index >= apps.size()) {
                    row.addView(new View(this), new LinearLayout.LayoutParams(0, dp(66), 1));
                    continue;
                }
                final ResolveInfo child = apps.get(index);
                LinearLayout item = new LinearLayout(this);
                item.setOrientation(LinearLayout.VERTICAL);
                item.setGravity(Gravity.CENTER);
                item.setFocusable(true);
                item.setFocusableInTouchMode(false);
                item.setClickable(true);
                final ImageView icon = new ImageView(this);
                icon.setImageDrawable(loadThemedAppIcon(child));
                icon.setScaleType(ImageView.ScaleType.FIT_CENTER);
                item.addView(icon, new LinearLayout.LayoutParams(dp(32), dp(32)));
                TextView label = new TextView(this);
                label.setText(child.loadLabel(getPackageManager()));
                label.setTextColor(0xFFF6F6F6);
                label.setTextSize(10);
                label.setGravity(Gravity.CENTER);
                label.setSingleLine(true);
                label.setEllipsize(android.text.TextUtils.TruncateAt.END);
                item.addView(label, new LinearLayout.LayoutParams(-1, dp(22)));
                styleSurface(item, 0x00000000, 0x00000000, a.accent, 12);
                item.setOnClickListener(new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        closeHomeFolder();
                        launchApp(child);
                    }
                });
                LinearLayout.LayoutParams itemParams = new LinearLayout.LayoutParams(0, dp(66), 1);
                itemParams.setMargins(dp(1), dp(1), dp(1), dp(1));
                row.addView(item, itemParams);
                if (first == null) first = item;
            }
            grid.addView(row, new LinearLayout.LayoutParams(-1, dp(68)));
        }
        scroll.addView(grid, new ScrollView.LayoutParams(-1, -2));
        int gridHeight = Math.min(dp(238), dp(Math.max(1, rows) * 68 + 8));
        panel.addView(scroll, new LinearLayout.LayoutParams(-1, gridHeight));

        int panelWidth = Math.min(dp(280), Math.max(dp(174),
                getResources().getDisplayMetrics().widthPixels - dp(28)));
        FrameLayout.LayoutParams panelParams = new FrameLayout.LayoutParams(
                panelWidth, -2, Gravity.CENTER);
        scrim.addView(panel, panelParams);
        pageContainer.addView(scrim, new FrameLayout.LayoutParams(-1, -1));
        folderOverlay = scrim;
        if (first != null) first.requestFocus();
    }


    private boolean isEdgePanelEnabled() {
        return getSharedPreferences("qins_edge_panel", MODE_PRIVATE).getBoolean("enabled", true);
    }

    private String edgePanelSelection() {
        return getSharedPreferences("qins_edge_panel", MODE_PRIVATE).getString("apps", "");
    }

    private boolean isEdgeAppSelected(ResolveInfo info, int fallbackIndex) {
        android.content.SharedPreferences prefs = getSharedPreferences("qins_edge_panel", MODE_PRIVATE);
        if (!prefs.contains("apps")) return fallbackIndex < 5;
        String selected = prefs.getString("apps", "");
        if (selected.length() == 0) return false;
        String key = componentKey(info);
        String[] values = selected.split("\\|");
        for (String value : values) if (key.equals(value)) return true;
        return false;
    }

    private void closeEdgePanel() {
        if (edgePanelOverlay != null && edgePanelOverlay.getParent() instanceof android.view.ViewGroup) {
            ((android.view.ViewGroup) edgePanelOverlay.getParent()).removeView(edgePanelOverlay);
        }
        edgePanelOverlay = null;
        edgePanelScrollView = null;
        edgePanelItems.clear();
    }

    private void moveEdgePanelFocus(int direction) {
        if (edgePanelItems.isEmpty()) return;
        edgePanelFocusIndex = clamp(edgePanelFocusIndex + direction, 0, edgePanelItems.size() - 1);
        edgePanelItems.get(edgePanelFocusIndex).requestFocus();
    }

    private void showEdgePanel() {
        if (!isEdgePanelEnabled() || pageContainer == null) return;
        closeEdgePanel();
        final ThemeManager.Appearance a = appearance();
        final QinsuiQuickSettingsManager.OemPalette p =
                QinsuiQuickSettingsManager.OemPalette.forContext(this, a.id);
        final boolean galaxy = ThemeManager.APPEARANCE_GALAXY.equals(a.id);
        final boolean pixel = ThemeManager.APPEARANCE_PIXEL.equals(a.id);
        final boolean nothing = ThemeManager.APPEARANCE_NOTHING.equals(a.id);

        FrameLayout scrim = new FrameLayout(this);
        // No dim layer: a transparent Edge Bar must reveal the actual wallpaper.
        scrim.setBackgroundColor(0x00000000);
        scrim.setFocusable(true);
        scrim.setClickable(true);
        scrim.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { closeEdgePanel(); }
        });

        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(4), dp(8), dp(4), dp(8));
        boolean transparentEdge = getSharedPreferences("qins_edge_panel", MODE_PRIVATE).getBoolean("transparent", false);
        if (transparentEdge) {
            panel.setBackgroundColor(0x00000000);
        } else {
            GradientDrawable panelBg = new GradientDrawable();
            panelBg.setShape(GradientDrawable.RECTANGLE);
            panelBg.setColor(galaxy ? p.card : p.scrimBg);
            panelBg.setCornerRadius(dp(galaxy ? 28 : (pixel ? 26 : 20)));
            panelBg.setStroke(dp(1), p.border);
            panel.setBackgroundDrawable(panelBg);
        }
        panel.setFocusable(true);
        panel.setClickable(true);
        panel.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { /* keep focus inside the panel */ }
        });

        // OEM micro-header cue (Nothing red dot + monospace label / One UI subtle pill).
        if (nothing) {
            LinearLayout badgeRow = new LinearLayout(this);
            badgeRow.setOrientation(LinearLayout.HORIZONTAL);
            badgeRow.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
            badgeRow.setGravity(Gravity.CENTER);
            View redDot = new View(this);
            GradientDrawable dotBg = new GradientDrawable();
            dotBg.setShape(GradientDrawable.OVAL);
            dotBg.setColor(p.accent);
            redDot.setBackgroundDrawable(dotBg);
            LinearLayout.LayoutParams dpLp = new LinearLayout.LayoutParams(dp(5), dp(5));
            dpLp.rightMargin = dp(4);
            badgeRow.addView(redDot, dpLp);
            TextView tag = new TextView(this);
            tag.setText("EDGE");
            tag.setTextColor(p.muted);
            tag.setTextSize(8);
            tag.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
            badgeRow.addView(tag);
            LinearLayout.LayoutParams brP = new LinearLayout.LayoutParams(-1, -2);
            brP.bottomMargin = dp(5);
            panel.addView(badgeRow, brP);
        } else {
            View pillCue = new View(this);
            GradientDrawable cueBg = new GradientDrawable();
            cueBg.setShape(GradientDrawable.RECTANGLE);
            cueBg.setCornerRadius(dp(2));
            cueBg.setColor(pixel ? p.accent : p.muted);
            pillCue.setBackgroundDrawable(cueBg);
            LinearLayout.LayoutParams cueLp = new LinearLayout.LayoutParams(dp(22), dp(3));
            cueLp.gravity = Gravity.CENTER_HORIZONTAL;
            cueLp.bottomMargin = dp(6);
            panel.addView(pillCue, cueLp);
        }

        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER);
        header.setOrientation(LinearLayout.HORIZONTAL);
        TextView settings = new TextView(this);
        settings.setText("✎");
        settings.setTextSize(15);
        settings.setTextColor(nothing ? p.accent : p.text);
        settings.setGravity(Gravity.CENTER);
        settings.setFocusable(true);
        settings.setFocusableInTouchMode(false);
        float editCorner = pixel ? 14f : 20f;
        int editFill = nothing && p.dark ? p.card : p.tileInactive;
        styleSurface(settings, editFill, p.border, p.focus, editCorner);
        settings.setContentDescription(getString(R.string.launcher_edge_settings));
        settings.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { showEdgePanelSettings(); }
        });
        header.addView(settings, new LinearLayout.LayoutParams(dp(38), dp(38)));
        edgePanelItems.add(settings);
        LinearLayout.LayoutParams hdrP = new LinearLayout.LayoutParams(-1, dp(42));
        hdrP.bottomMargin = dp(4);
        panel.addView(header, hdrP);

        ScrollView scroll = new ScrollView(this);
        edgePanelScrollView = scroll;
        scroll.setFillViewport(false);
        scroll.setVerticalScrollBarEnabled(false);
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        int selectedCount = 0;
        for (int i = 0; i < installedApps.size(); i++) {
            final ResolveInfo info = installedApps.get(i);
            if (isFolder(info) || !isEdgeAppSelected(info, i)) continue;
            selectedCount++;
            LinearLayout item = new LinearLayout(this);
            item.setOrientation(LinearLayout.HORIZONTAL);
            item.setGravity(Gravity.CENTER);
            item.setPadding(dp(4), dp(2), dp(4), dp(2));
            item.setFocusable(true);
            item.setFocusableInTouchMode(false);
            item.setClickable(true);
            final ImageView icon = new ImageView(this);
            icon.setImageDrawable(loadThemedAppIcon(info));
            icon.setScaleType(ImageView.ScaleType.FIT_CENTER);

            item.addView(icon, new LinearLayout.LayoutParams(dp(46), dp(46)));
            // Edge app icons are not wrapped in individual cards. The selected
            // item receives a clean OEM-shaped focus halo on the icon only.
            item.setBackgroundColor(0x00000000);
            item.setClipChildren(true);
            item.setClipToPadding(true);
            icon.setPadding(0, 0, 0, 0);
            item.setOnFocusChangeListener(new View.OnFocusChangeListener() {
                @Override public void onFocusChange(View v, boolean focused) {
                    if (focused) {
                        GradientDrawable glow = new GradientDrawable();
                        if (galaxy || nothing) {
                            glow.setShape(GradientDrawable.OVAL);
                        } else {
                            glow.setShape(GradientDrawable.RECTANGLE);
                            glow.setCornerRadius(dp(14));
                        }
                        glow.setColor((p.focus & 0x00FFFFFF) | 0x26000000);
                        glow.setStroke(dp(2), p.focus);
                        icon.setBackgroundDrawable(new android.graphics.drawable.InsetDrawable(glow, dp(2)));
                    } else {
                        icon.setBackgroundColor(0x00000000);
                        v.setBackgroundColor(0x00000000);
                    }
                }
            });
            item.setContentDescription(info.loadLabel(getPackageManager()));
            item.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    closeEdgePanel();
                    launchApp(info);
                }
            });
            LinearLayout.LayoutParams itemParams = new LinearLayout.LayoutParams(-1, dp(56));
            itemParams.bottomMargin = dp(3);
            list.addView(item, itemParams);
            edgePanelItems.add(item);
        }
        if (selectedCount == 0) {
            QinsGlyphView empty = new QinsGlyphView(this, "plus", p.accent);
            empty.setVisualStyle(a.id);
            empty.setContentDescription(getString(R.string.launcher_edge_choose_apps));
            empty.setFocusable(true);
            empty.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { showEdgePanelSettings(); }
            });
            list.addView(empty, new LinearLayout.LayoutParams(-1, dp(58)));
            edgePanelItems.add(empty);
        }
        scroll.addView(list, new ScrollView.LayoutParams(-1, -2));
        panel.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));

        int panelWidth = 78;
        FrameLayout.LayoutParams panelParams = new FrameLayout.LayoutParams(dp(panelWidth), -1,
                Gravity.RIGHT | Gravity.TOP);
        panelParams.topMargin = dp(10);
        panelParams.bottomMargin = dp(10);
        panelParams.rightMargin = dp(5);
        scrim.addView(panel, panelParams);
        FrameLayout decor = (FrameLayout) getWindow().getDecorView();
        decor.addView(scrim, new FrameLayout.LayoutParams(-1, -1));
        edgePanelOverlay = scrim;
        edgePanelFocusIndex = 0;
        if (!edgePanelItems.isEmpty()) edgePanelItems.get(0).requestFocus();
        else settings.requestFocus();
    }

    private void showEdgePanelSettings() {
        final List<ResolveInfo> choices = new ArrayList<ResolveInfo>();
        for (ResolveInfo info : installedApps) if (!isFolder(info)) choices.add(info);
        final java.util.LinkedHashSet<String> selected = new java.util.LinkedHashSet<String>();
        for (int i = 0; i < choices.size(); i++) {
            if (isEdgeAppSelected(choices.get(i), installedApps.indexOf(choices.get(i))))
                selected.add(componentKey(choices.get(i)));
        }

        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(8), dp(4), dp(8), dp(4));
        final android.widget.CheckBox transparent = new android.widget.CheckBox(this);
        transparent.setText("Transparent Edge Bar background");
        transparent.setTextSize(13);
        transparent.setChecked(getSharedPreferences("qins_edge_panel", MODE_PRIVATE).getBoolean("transparent", false));
        transparent.setFocusable(true);
        transparent.setFocusableInTouchMode(false);
        content.addView(transparent, new LinearLayout.LayoutParams(-1, dp(46)));

        TextView appsTitle = new TextView(this);
        appsTitle.setText("Choose applications");
        appsTitle.setTextColor(appearance().text);
        appsTitle.setTextSize(14);
        appsTitle.setPadding(dp(4), dp(6), dp(4), dp(6));
        content.addView(appsTitle);
        final ArrayList<android.widget.CheckBox> appChecks = new ArrayList<android.widget.CheckBox>();
        for (int i = 0; i < choices.size(); i++) {
            final ResolveInfo info = choices.get(i);
            android.widget.CheckBox check = new android.widget.CheckBox(this);
            check.setText(info.loadLabel(getPackageManager()));
            check.setTextSize(13);
            check.setChecked(selected.contains(componentKey(info)));
            check.setFocusable(true);
            check.setFocusableInTouchMode(false);
            appChecks.add(check);
            content.addView(check, new LinearLayout.LayoutParams(-1, dp(44)));
        }
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(false);
        scroll.setVerticalScrollBarEnabled(true);
        scroll.addView(content, new ScrollView.LayoutParams(-1, -2));
        final android.app.AlertDialog dialog = new android.app.AlertDialog.Builder(this)
                .setTitle("Edit Edge Bar")
                .setView(scroll)
                .setPositiveButton("Save", new android.content.DialogInterface.OnClickListener() {
                    @Override public void onClick(android.content.DialogInterface d, int which) {
                        StringBuilder value = new StringBuilder();
                        for (int i = 0; i < choices.size(); i++) {
                            if (!appChecks.get(i).isChecked()) continue;
                            if (value.length() > 0) value.append('|');
                            value.append(componentKey(choices.get(i)));
                        }
                        getSharedPreferences("qins_edge_panel", MODE_PRIVATE).edit()
                                .putString("apps", value.toString())
                                .putBoolean("transparent", transparent.isChecked())
                                .putBoolean("enabled", true).commit();
                        showEdgePanel();
                    }
                })
                .setNeutralButton(R.string.launcher_edge_disable, new android.content.DialogInterface.OnClickListener() {
                    @Override public void onClick(android.content.DialogInterface d, int which) {
                        getSharedPreferences("qins_edge_panel", MODE_PRIVATE).edit()
                                .putBoolean("enabled", false).commit();
                        closeEdgePanel();
                    }
                })
                .setNegativeButton(android.R.string.cancel, null).create();
        dialog.show();
    }

    private void showFolderActions(final ResolveInfo folder) {
        final String[] actions = new String[] {
                "Open folder", "Add app", "Rename folder", "Ungroup apps"
        };
        new android.app.AlertDialog.Builder(this)
                .setTitle(getFolderName(folder))
                .setItems(actions, new android.content.DialogInterface.OnClickListener() {
                    @Override public void onClick(android.content.DialogInterface dialog, int which) {
                        if (which == 0) openHomeFolder(folder);
                        else if (which == 1) showFolderAddPicker(folder);
                        else if (which == 2) renameHomeFolder(folder);
                        else unpackHomeFolder(folder);
                    }
                }).setNegativeButton(android.R.string.cancel, null).show();
    }

    private void showFolderAddPicker(final ResolveInfo folder) {
        final List<ResolveInfo> candidates = new ArrayList<ResolveInfo>();
        for (ResolveInfo info : installedApps) {
            if (!isPinned(info) && !isFolder(info)) candidates.add(info);
        }
        if (candidates.isEmpty()) {
            android.widget.Toast.makeText(this, R.string.launcher_no_results,
                    android.widget.Toast.LENGTH_SHORT).show();
            return;
        }
        String[] labels = new String[candidates.size()];
        for (int i = 0; i < candidates.size(); i++) labels[i] = candidates.get(i).loadLabel(getPackageManager()).toString();
        new android.app.AlertDialog.Builder(this)
                .setTitle(R.string.launcher_choose_folder_app)
                .setItems(labels, new android.content.DialogInterface.OnClickListener() {
                    @Override public void onClick(android.content.DialogInterface dialog, int which) {
                        String key = componentKey(folder);
                        SharedPreferences prefs = getSharedPreferences(FOLDER_PREFS, MODE_PRIVATE);
                        String raw = prefs.getString("apps:" + key, key);
                        String addKey = componentKey(candidates.get(which));
                        if (!containsComponent(getFolderApps(folder), addKey)) {
                            prefs.edit().putString("apps:" + key, raw + "\n" + addKey).commit();
                        }
                        showHome(false);
                    }
                }).setNegativeButton(android.R.string.cancel, null).show();
    }

    private void renameHomeFolder(final ResolveInfo folder) {
        final EditText name = new EditText(this);
        name.setSingleLine(true);
        name.setText(getFolderName(folder));
        new android.app.AlertDialog.Builder(this)
                .setTitle(R.string.launcher_folder)
                .setView(name)
                .setPositiveButton(android.R.string.ok, new android.content.DialogInterface.OnClickListener() {
                    @Override public void onClick(android.content.DialogInterface dialog, int which) {
                        String value = name.getText().toString().trim();
                        if (value.length() == 0) value = getString(R.string.launcher_folder);
                        getSharedPreferences(FOLDER_PREFS, MODE_PRIVATE).edit()
                                .putString("name:" + componentKey(folder), value).commit();
                        showHome(false);
                    }
                }).setNegativeButton(android.R.string.cancel, null).show();
    }

    private void unpackHomeFolder(ResolveInfo folder) {
        List<ResolveInfo> apps = getFolderApps(folder);
        int position = pinnedApps.indexOf(folder);
        if (position < 0) return;
        String folderKey = componentKey(folder);
        pinnedApps.remove(position);
        getSharedPreferences(FOLDER_PREFS, MODE_PRIVATE).edit()
                .remove("apps:" + folderKey)
                .remove("name:" + folderKey).commit();
        for (ResolveInfo info : apps) {
            if (!isPinned(info)) pinnedApps.add(Math.min(position++, pinnedApps.size()), info);
        }
        savePinnedApps();
        selectedHomeIndex = -1;
        editMode = false;
        page = Math.min(page, Math.max(0, pageCount() - 1));
        showHome(false);
    }

    private void removeSelectedApp() {
        if (selectedHomeIndex < 0 || selectedHomeIndex >= pinnedApps.size()) return;
        ResolveInfo removed = pinnedApps.get(selectedHomeIndex);
        if (isFolder(removed)) {
            SharedPreferences folders = getSharedPreferences(FOLDER_PREFS, MODE_PRIVATE);
            folders.edit().remove("apps:" + componentKey(removed))
                    .remove("name:" + componentKey(removed)).commit();
        }
        pinnedApps.remove(selectedHomeIndex);
        savePinnedApps();
        if (selectedHomeIndex >= pinnedApps.size()) selectedHomeIndex = pinnedApps.size() - 1;
        if (selectedHomeIndex < 0) page = 0;
        else page = selectedHomeIndex / APPS_PER_PAGE;
        editMode = false;
        showHome(false);
    }

    private int drawerColumns() {
        return getSharedPreferences(DRAWER_PREFS, MODE_PRIVATE).getInt("columns", 3);
    }

    private int drawerRows() {
        return getSharedPreferences(DRAWER_PREFS, MODE_PRIVATE).getInt("rows", 4);
    }

    private void showDrawerGridSettings() {
        final String[] choices = new String[] {"3 × 4", "4 × 4", "4 × 5", "5 × 5"};
        new android.app.AlertDialog.Builder(this)
                .setTitle(R.string.launcher_grid_layout)
                .setItems(choices, new android.content.DialogInterface.OnClickListener() {
                    @Override public void onClick(android.content.DialogInterface dialog, int which) {
                        int columns = which == 0 ? 3 : (which == 3 ? 5 : 4);
                        int rows = which == 0 || which == 1 ? 4 : 5;
                        getSharedPreferences(DRAWER_PREFS, MODE_PRIVATE).edit()
                                .putInt("columns", columns).putInt("rows", rows).commit();
                        drawerPage = 0;
                        showDrawer(pinSelectionMode);
                    }
                }).setNegativeButton(android.R.string.cancel, null).show();
    }

    private View createDrawerAppTile(final ResolveInfo info, ThemeManager.Appearance a) {
        final boolean folder = isFolder(info);
        final boolean classic = !ThemeManager.isModernUiEnabled(this);
        final QinsuiQuickSettingsManager.OemPalette p =
                QinsuiQuickSettingsManager.OemPalette.forContext(this, a.id);
        final int tileFocus = classic ? 0xFF60A5FA : p.focus;
        final int tileText = classic ? 0xFFFFFFFF : p.text;
        final int tileAccent = classic ? 0xFF3B82F6 : p.accent;
        final float tileCorner = classic ? 10f : (p.mono ? 14f : 18f);

        LinearLayout tile = new LinearLayout(this);
        tile.setOrientation(LinearLayout.VERTICAL);
        tile.setGravity(Gravity.CENTER);
        tile.setPadding(dp(2), dp(4), dp(2), dp(3));
        tile.setFocusable(true);
        tile.setFocusableInTouchMode(false);
        tile.setClickable(true);
        tile.setLongClickable(true);
        tile.setTag("drawer:" + componentKey(info));
        tile.setContentDescription((folder ? getFolderName(info) : info.loadLabel(getPackageManager())) +
                (folder ? ". Folder. Press to open, long press for options." : ". Press to open, long press to pin."));
        // Keep the drawer grid clean and open; focused item receives a crisp OEM focus halo.
        styleSurface(tile, 0x00000000, 0x00000000, tileFocus, tileCorner);

        int widthIconSize = clamp(screenWidthDp() / Math.max(1, drawerColumns()) - 14, 40, 62);
        int heightIconSize = clamp((screenHeightDp() - 110) / Math.max(1, drawerRows()) - 24, 36, 58);
        int iconSize = Math.round(Math.min(widthIconSize, heightIconSize) * 0.96f);
        if (folder) {
            FrameLayout preview = new FrameLayout(this);
            GradientDrawable folderBg = new GradientDrawable();
            folderBg.setShape(GradientDrawable.RECTANGLE);
            folderBg.setCornerRadius(dp(p.mono ? 12 : 16));
            folderBg.setColor(classic ? 0xFF222226 : p.tileInactive);
            if (p.mono) folderBg.setStroke(dp(1), p.border);
            preview.setBackgroundDrawable(folderBg);
            preview.setPadding(dp(4), dp(4), dp(4), dp(4));
            LinearLayout previewGrid = new LinearLayout(this);
            previewGrid.setOrientation(LinearLayout.VERTICAL);
            previewGrid.setGravity(Gravity.CENTER);
            List<ResolveInfo> children = getFolderApps(info);
            int count = Math.min(4, children.size());
            int mini = count >= 4 ? 13 : (count >= 3 ? 16 : 20);
            for (int rowIndex = 0; rowIndex < (count + 1) / 2; rowIndex++) {
                LinearLayout previewRow = new LinearLayout(this);
                previewRow.setGravity(Gravity.CENTER);
                for (int col = 0; col < 2; col++) {
                    int childIndex = rowIndex * 2 + col;
                    if (childIndex >= count) { previewRow.addView(new View(this), new LinearLayout.LayoutParams(dp(mini), dp(mini))); continue; }
                    ImageView childIcon = new ImageView(this);
                    childIcon.setImageDrawable(loadThemedAppIcon(children.get(childIndex)));
                    childIcon.setScaleType(ImageView.ScaleType.FIT_CENTER);

                    LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(dp(mini), dp(mini));
                    cp.setMargins(dp(1), dp(1), dp(1), dp(1));
                    previewRow.addView(childIcon, cp);
                }
                previewGrid.addView(previewRow, new LinearLayout.LayoutParams(-2, -2));
            }
            preview.addView(previewGrid, new FrameLayout.LayoutParams(-1, -1, Gravity.CENTER));
            tile.addView(preview, new LinearLayout.LayoutParams(dp(iconSize), dp(iconSize)));
        } else {
            final ImageView icon = new ImageView(this);
            icon.setImageDrawable(loadThemedAppIcon(info));
            icon.setScaleType(ImageView.ScaleType.FIT_CENTER);
            tile.addView(icon, new LinearLayout.LayoutParams(dp(iconSize), dp(iconSize)));
        }

        TextView label = new TextView(this);
        String appName = folder ? getFolderName(info) : info.loadLabel(getPackageManager()).toString();
        label.setText(isPinned(info) ? ("• " + appName) : appName);
        label.setTextColor(isPinned(info) ? tileText : tileText);
        label.setTextSize(screenWidthDp() < 210 ? 8.5f : 10f);
        label.setGravity(Gravity.CENTER);
        label.setSingleLine(true);
        label.setEllipsize(android.text.TextUtils.TruncateAt.END);
        if (!classic && p.mono) label.setTypeface(Typeface.SANS_SERIF, Typeface.NORMAL);
        LinearLayout.LayoutParams lblLp = new LinearLayout.LayoutParams(-1, dp(18));
        lblLp.topMargin = dp(3);
        tile.addView(label, lblLp);

        if (isPinned(info)) {
            View pinDot = new View(this);
            GradientDrawable pinBg = new GradientDrawable();
            pinBg.setShape(GradientDrawable.OVAL);
            pinBg.setColor(tileAccent);
            pinDot.setBackgroundDrawable(pinBg);
            LinearLayout.LayoutParams pdLp = new LinearLayout.LayoutParams(dp(4), dp(4));
            pdLp.topMargin = dp(1);
            tile.addView(pinDot, pdLp);
        }

        tile.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (pinSelectionMode) pinApp(info, true);
                else if (isFolder(info)) openHomeFolder(info);
                else launchApp(info);
            }
        });
        tile.setOnLongClickListener(new View.OnLongClickListener() {
            @Override public boolean onLongClick(View v) {
                if (isFolder(info)) showDrawerFolderActions(info);
                else if (pinSelectionMode) pinApp(info, false);
                else showDrawerAppActions(info);
                return true;
            }
        });
        return tile;
    }


    private boolean isDrawerAppHidden(ResolveInfo info) {
        if (info == null) return false;
        String hidden = getSharedPreferences(DRAWER_PREFS, MODE_PRIVATE).getString("hidden_apps", "");
        String key = componentKey(info);
        for (String item : hidden.split(";")) if (key.equals(item)) return true;
        return false;
    }

    private void setDrawerAppHidden(ResolveInfo info, boolean hidden) {
        if (info == null) return;
        SharedPreferences prefs = getSharedPreferences(DRAWER_PREFS, MODE_PRIVATE);
        java.util.LinkedHashSet<String> values = new java.util.LinkedHashSet<String>();
        String raw = prefs.getString("hidden_apps", "");
        for (String item : raw.split(";")) if (item.length() > 0 && !item.equals(componentKey(info))) values.add(item);
        if (hidden) values.add(componentKey(info));
        StringBuilder out = new StringBuilder();
        for (String item : values) { if (out.length() > 0) out.append(";"); out.append(item); }
        prefs.edit().putString("hidden_apps", out.toString()).commit();
    }

    private void showDrawerAppActions(final ResolveInfo info) {
        final String[] actions = new String[] {"הוספה למסך הבית", "הסתרה מיישומים"};
        new android.app.AlertDialog.Builder(this).setTitle(info.loadLabel(getPackageManager()))
                .setItems(actions, new android.content.DialogInterface.OnClickListener() {
                    @Override public void onClick(android.content.DialogInterface dialog, int which) {
                        if (which == 0) pinApp(info, false);
                        else { setDrawerAppHidden(info, true); drawerPage = 0; showDrawer(false); }
                    }
                }).setNegativeButton(android.R.string.cancel, null).show();
    }

    private void showHiddenDrawerApps() {
        final List<ResolveInfo> hidden = new ArrayList<ResolveInfo>();
        for (ResolveInfo info : installedApps) if (isDrawerAppHidden(info)) hidden.add(info);
        if (hidden.isEmpty()) {
            android.widget.Toast.makeText(this, "אין יישומים מוסתרים", android.widget.Toast.LENGTH_SHORT).show();
            return;
        }
        String[] labels = new String[hidden.size()];
        for (int i = 0; i < hidden.size(); i++) labels[i] = hidden.get(i).loadLabel(getPackageManager()).toString();
        new android.app.AlertDialog.Builder(this).setTitle("יישומים מוסתרים · בחרו לשחזור")
                .setItems(labels, new android.content.DialogInterface.OnClickListener() {
                    @Override public void onClick(android.content.DialogInterface dialog, int which) {
                        setDrawerAppHidden(hidden.get(which), false);
                        showDrawer(false);
                    }
                }).setNegativeButton(android.R.string.cancel, null).show();
    }

    private void showDrawer(boolean chooseToPin) {
        removeCompactPanelOverlay();
        if (root != null && root.getChildCount() > 0) {
            root.getChildAt(0).setVisibility(View.VISIBLE);
            root.setPadding(0, 0, 0, 0);
        }
        drawerVisible = true;
        quickPanelVisible = false;
        quickPanelExpanded = false;
        pinSelectionMode = chooseToPin;
        editMode = false;
        pageContent.removeAllViews();
        pageContent.setBackgroundColor(0x00000000);
        ThemeManager.Appearance a = appearance();
        final boolean classic = !ThemeManager.isModernUiEnabled(this);
        final QinsuiQuickSettingsManager.OemPalette p = QinsuiQuickSettingsManager.OemPalette.forContext(this, a.id);
        final boolean nothing = !classic && ThemeManager.APPEARANCE_NOTHING.equals(a.id);
        final boolean pixel = !classic && ThemeManager.APPEARANCE_PIXEL.equals(a.id);
        final boolean oneUi = !classic && !nothing && !pixel;

        int bgSurface = classic ? 0xFF000000 : p.bg;
        int cardFill = classic ? 0xFF1A1A1D : p.card;
        int chipFill = classic ? 0xFF222226 : p.tileInactive;
        int borderCol = classic ? 0xFF33353A : p.border;
        int focusCol = classic ? 0xFF60A5FA : p.focus;
        int accentCol = classic ? 0xFF3B82F6 : p.accent;
        int textCol = classic ? 0xFFFFFFFF : p.text;
        int mutedCol = classic ? 0xFFA3A7B0 : p.muted;
        boolean mono = nothing;
        float pillCorner = classic ? 8f : (nothing ? 16f : (pixel ? 20f : 22f));
        float cardCorner = classic ? 10f : (nothing ? 18f : (pixel ? 22f : 26f));

        updateNavigationButton();
        // Paint the full Activity root with solid bgSurface so wallpaper edges NEVER peek around the App Drawer!
        if (root != null) {
            root.setBackgroundColor(bgSurface);
            if (root.getChildCount() > 0) {
                root.getChildAt(0).setPadding(dp(8), dp(2), dp(8), 0);
            }
        }

        ScrollView scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(bgSurface);
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setPadding(dp(8), dp(6), dp(8), dp(10));
        scroll.addView(list, new ScrollView.LayoutParams(-1, -2));
        pageContent.addView(scroll, new LinearLayout.LayoutParams(-1, -1));

        List<ResolveInfo> drawerApps = getDrawerApps();

        // Nothing OS 3 iconic top minimal header (APPS · dot indicator)
        if (nothing) {
            LinearLayout nothingHdr = new LinearLayout(this);
            nothingHdr.setOrientation(LinearLayout.HORIZONTAL);
            nothingHdr.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
            nothingHdr.setGravity(Gravity.CENTER_VERTICAL);
            View redDot = new View(this);
            GradientDrawable rd = new GradientDrawable();
            rd.setShape(GradientDrawable.OVAL);
            rd.setColor(accentCol);
            redDot.setBackgroundDrawable(rd);
            LinearLayout.LayoutParams rdp = new LinearLayout.LayoutParams(dp(6), dp(6));
            rdp.rightMargin = dp(6);
            nothingHdr.addView(redDot, rdp);
            TextView nt = new TextView(this);
            nt.setText("APPS · " + getString(R.string.launcher_all_apps));
            nt.setTextColor(textCol);
            nt.setTextSize(10);
            nt.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
            nothingHdr.addView(nt, new LinearLayout.LayoutParams(0, -2, 1f));
            TextView countBadge = new TextView(this);
            countBadge.setText(String.valueOf(drawerApps.size()));
            countBadge.setTextColor(mutedCol);
            countBadge.setTextSize(9.5f);
            countBadge.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
            nothingHdr.addView(countBadge);
            LinearLayout.LayoutParams nhLp = new LinearLayout.LayoutParams(-1, -2);
            nhLp.bottomMargin = dp(6);
            list.addView(nothingHdr, nhLp);
        }

        // Authentic OEM Search Capsule (Android 16 M3E / One UI 9 Finder / Nothing OS 3 Matte Pill)
        LinearLayout searchRow = new LinearLayout(this);
        searchRow.setOrientation(LinearLayout.HORIZONTAL);
        searchRow.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        searchRow.setGravity(Gravity.CENTER_VERTICAL);
        searchRow.setPadding(dp(12), dp(3), dp(6), dp(3));
        GradientDrawable searchBg = new GradientDrawable();
        searchBg.setShape(GradientDrawable.RECTANGLE);
        searchBg.setColor(oneUi ? (p.dark ? 0xFF1A1C22 : 0xFFFFFFFF) : cardFill);
        searchBg.setCornerRadius(dp(pillCorner));
        if (nothing) searchBg.setStroke(dp(1), borderCol);
        else if (!oneUi) searchBg.setStroke(dp(1), (borderCol & 0x00FFFFFF) | 0x66000000);
        searchRow.setBackgroundDrawable(searchBg);

        TextView searchIcon = new TextView(this);
        searchIcon.setText(pixel ? "G" : "⌕");
        searchIcon.setTextColor(accentCol);
        searchIcon.setTextSize(pixel ? 12 : 14);
        searchIcon.setTypeface(Typeface.SANS_SERIF, Typeface.BOLD);
        searchIcon.setPadding(0, 0, dp(7), 0);
        searchRow.addView(searchIcon, new LinearLayout.LayoutParams(-2, -2));

        TextView searchText = new TextView(this);
        String placeholder = oneUi ? "חיפוש Finder (מקשי ספרות T9)..."
                : (nothing ? "SEARCH APPS · T9" : getString(R.string.launcher_search_hint));
        searchText.setText(drawerSearchQuery.length() == 0 ? placeholder : "T9 · " + drawerSearchQuery);
        searchText.setTextColor(drawerSearchQuery.length() == 0 ? mutedCol : textCol);
        searchText.setTextSize(10);
        searchText.setSingleLine(true);
        searchText.setEllipsize(android.text.TextUtils.TruncateAt.END);
        if (mono) searchText.setTypeface(Typeface.MONOSPACE);
        searchRow.addView(searchText, new LinearLayout.LayoutParams(0, -2, 1));

        TextView clearSearch = new TextView(this);
        clearSearch.setText(drawerSearchQuery.length() == 0 ? getString(R.string.launcher_search_clear) : "✕");
        clearSearch.setTextColor(drawerSearchQuery.length() == 0 ? mutedCol : accentCol);
        clearSearch.setTextSize(10);
        clearSearch.setGravity(Gravity.CENTER);
        clearSearch.setFocusable(true);
        clearSearch.setFocusableInTouchMode(false);
        clearSearch.setTag("drawer-search-clear");
        clearSearch.setPadding(dp(8), 0, dp(8), 0);
        styleSurface(clearSearch, chipFill, nothing ? borderCol : 0x00000000, focusCol, pillCorner);
        clearSearch.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { drawerSearchQuery = ""; drawerPage = 0; showDrawer(pinSelectionMode); }
        });
        searchRow.addView(clearSearch, new LinearLayout.LayoutParams(-2, dp(26)));
        LinearLayout.LayoutParams srLp = new LinearLayout.LayoutParams(-1, dp(38));
        srLp.bottomMargin = dp(8);
        list.addView(searchRow, srLp);

        // Compact OEM Action Pills Row (+ תיקייה / מוסתרים / רשת)
        LinearLayout chipRow = new LinearLayout(this);
        chipRow.setOrientation(LinearLayout.HORIZONTAL);
        chipRow.setGravity(Gravity.CENTER_VERTICAL);
        if (!nothing) {
            TextView allTitle = new TextView(this);
            allTitle.setText(getString(R.string.launcher_all_apps));
            allTitle.setTextColor(textCol);
            allTitle.setTextSize(12);
            allTitle.setTypeface(Typeface.SANS_SERIF, Typeface.BOLD);
            allTitle.setSingleLine(true);
            chipRow.addView(allTitle, new LinearLayout.LayoutParams(0, -2, 1));
        } else {
            chipRow.addView(new View(this), new LinearLayout.LayoutParams(0, dp(1), 1));
        }

        int chipBorder = nothing ? borderCol : 0x00000000;
        TextView createFolder = new TextView(this);
        createFolder.setText("+ תיקייה");
        createFolder.setTextColor(textCol);
        createFolder.setTextSize(9);
        createFolder.setGravity(Gravity.CENTER);
        createFolder.setFocusable(true);
        createFolder.setFocusableInTouchMode(false);
        createFolder.setPadding(dp(8), 0, dp(8), 0);
        if (mono) createFolder.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        styleSurface(createFolder, chipFill, chipBorder, focusCol, pillCorner);
        createFolder.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { showDrawerCreateFolderDialog(); }
        });
        LinearLayout.LayoutParams createFolderParams = new LinearLayout.LayoutParams(-2, dp(26));
        createFolderParams.setMarginEnd(dp(4));
        chipRow.addView(createFolder, createFolderParams);

        TextView hiddenApps = new TextView(this);
        hiddenApps.setText("מוסתרים");
        hiddenApps.setTextColor(textCol);
        hiddenApps.setTextSize(9);
        hiddenApps.setGravity(Gravity.CENTER);
        hiddenApps.setFocusable(true);
        hiddenApps.setFocusableInTouchMode(false);
        hiddenApps.setPadding(dp(8), 0, dp(8), 0);
        if (mono) hiddenApps.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        styleSurface(hiddenApps, chipFill, chipBorder, focusCol, pillCorner);
        hiddenApps.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { showHiddenDrawerApps(); } });
        LinearLayout.LayoutParams hiddenParams = new LinearLayout.LayoutParams(-2, dp(26));
        hiddenParams.setMarginEnd(dp(4));
        chipRow.addView(hiddenApps, hiddenParams);

        TextView editGrid = new TextView(this);
        editGrid.setText(getString(R.string.launcher_edit_grid));
        editGrid.setTextColor(accentCol);
        editGrid.setTextSize(9);
        editGrid.setGravity(Gravity.CENTER);
        editGrid.setFocusable(true);
        editGrid.setFocusableInTouchMode(false);
        editGrid.setPadding(dp(8), 0, dp(8), 0);
        if (mono) editGrid.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        styleSurface(editGrid, chipFill, chipBorder, focusCol, pillCorner);
        editGrid.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { showDrawerGridSettings(); }
        });
        chipRow.addView(editGrid, new LinearLayout.LayoutParams(-2, dp(26)));
        LinearLayout.LayoutParams ghLp = new LinearLayout.LayoutParams(-1, dp(30));
        ghLp.bottomMargin = dp(6);
        list.addView(chipRow, ghLp);

        // Main App Sheet Container:
        // - One UI 9: sleek floating rounded translucent/solid sheet containing Frequent + hairline + Grid
        // - Android 16 & Nothing OS 3: clean frequent pill card + open borderless grid directly on the drawer surface
        LinearLayout sheetContainer = new LinearLayout(this);
        sheetContainer.setOrientation(LinearLayout.VERTICAL);
        if (oneUi) {
            sheetContainer.setPadding(dp(6), dp(8), dp(6), dp(8));
            GradientDrawable oneUiSheet = new GradientDrawable();
            oneUiSheet.setShape(GradientDrawable.RECTANGLE);
            oneUiSheet.setColor(cardFill);
            oneUiSheet.setCornerRadius(dp(cardCorner));
            sheetContainer.setBackgroundDrawable(oneUiSheet);
        }

        // Frequent / Suggested Apps Row
        List<ResolveInfo> frequentApps = drawerSearchQuery.length() == 0
                ? getFrequentlyUsedApps(4) : Collections.<ResolveInfo>emptyList();
        if (!frequentApps.isEmpty()) {
            LinearLayout freqWrap = new LinearLayout(this);
            freqWrap.setOrientation(LinearLayout.VERTICAL);
            if (!oneUi && !classic) {
                freqWrap.setPadding(dp(5), dp(6), dp(5), dp(4));
                GradientDrawable freqBg = new GradientDrawable();
                freqBg.setShape(GradientDrawable.RECTANGLE);
                freqBg.setColor(cardFill);
                freqBg.setCornerRadius(dp(cardCorner));
                if (nothing) freqBg.setStroke(dp(1), borderCol);
                freqWrap.setBackgroundDrawable(freqBg);
            }

            TextView frequentTitle = new TextView(this);
            String freqLabel = nothing ? "FREQUENT · תכופים" : getString(R.string.launcher_frequent);
            frequentTitle.setText(freqLabel);
            frequentTitle.setTextColor(nothing ? accentCol : mutedCol);
            frequentTitle.setTextSize(8.5f);
            frequentTitle.setTypeface(mono ? Typeface.MONOSPACE : Typeface.SANS_SERIF, Typeface.BOLD);
            frequentTitle.setPadding(dp(6), 0, dp(6), dp(2));
            freqWrap.addView(frequentTitle, new LinearLayout.LayoutParams(-1, -2));

            LinearLayout frequentRow = new LinearLayout(this);
            frequentRow.setOrientation(LinearLayout.HORIZONTAL);
            frequentRow.setGravity(Gravity.CENTER);
            for (final ResolveInfo frequentInfo : frequentApps) {
                View item = createDrawerAppTile(frequentInfo, a);
                LinearLayout.LayoutParams itemParams = new LinearLayout.LayoutParams(0, dp(66), 1);
                itemParams.setMargins(dp(2), 0, dp(2), 0);
                frequentRow.addView(item, itemParams);
            }
            freqWrap.addView(frequentRow, new LinearLayout.LayoutParams(-1, dp(68)));

            if (oneUi) {
                sheetContainer.addView(freqWrap, new LinearLayout.LayoutParams(-1, -2));
                View divider = new View(this);
                divider.setBackgroundColor(p.dark ? 0x22FFFFFF : 0x18000000);
                LinearLayout.LayoutParams divLp = new LinearLayout.LayoutParams(-1, dp(1));
                divLp.setMargins(dp(10), dp(4), dp(10), dp(6));
                sheetContainer.addView(divider, divLp);
            } else {
                LinearLayout.LayoutParams fcLp = new LinearLayout.LayoutParams(-1, -2);
                fcLp.bottomMargin = dp(8);
                list.addView(freqWrap, fcLp);
            }
        }

        // App Grid
        LinearLayout gridCard = new LinearLayout(this);
        gridCard.setOrientation(LinearLayout.VERTICAL);
        gridCard.setPadding(dp(2), dp(2), dp(2), dp(4));

        final int columns = drawerColumns();
        final int rows = drawerRows();
        int pageSize = columns * rows;
        int pageCount = Math.max(1, (drawerApps.size() + pageSize - 1) / pageSize);
        drawerPage = Math.max(0, Math.min(drawerPage, pageCount - 1));
        int first = drawerPage * pageSize;
        int last = Math.min(drawerApps.size(), first + pageSize);
        int cellHeight = clamp((screenHeightDp() - 125) / rows, 72, 92);
        for (int rowIndex = 0; rowIndex < rows; rowIndex++) {
            LinearLayout gridRow = new LinearLayout(this);
            gridRow.setOrientation(LinearLayout.HORIZONTAL);
            gridRow.setGravity(Gravity.CENTER);
            for (int col = 0; col < columns; col++) {
                int appIndex = first + rowIndex * columns + col;
                View cell;
                if (appIndex < last) cell = createDrawerAppTile(drawerApps.get(appIndex), a);
                else cell = new View(this);
                LinearLayout.LayoutParams cellParams = new LinearLayout.LayoutParams(0, dp(cellHeight), 1);
                cellParams.setMargins(dp(2), dp(2), dp(2), dp(2));
                gridRow.addView(cell, cellParams);
            }
            gridCard.addView(gridRow, new LinearLayout.LayoutParams(-1, dp(cellHeight + 4)));
        }

        if (oneUi) {
            sheetContainer.addView(gridCard, new LinearLayout.LayoutParams(-1, -2));
            list.addView(sheetContainer, new LinearLayout.LayoutParams(-1, -2));
        } else {
            list.addView(gridCard, new LinearLayout.LayoutParams(-1, -2));
        }

        // Authentic OEM Pagination Bar with visual page indicator dots + sleek prev/next chevrons
        LinearLayout pager = new LinearLayout(this);
        pager.setOrientation(LinearLayout.HORIZONTAL);
        pager.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        pager.setGravity(Gravity.CENTER);

        TextView previous = new TextView(this);
        previous.setText("‹");
        previous.setTextSize(20);
        previous.setTextColor(drawerPage > 0 ? accentCol : mutedCol);
        previous.setGravity(Gravity.CENTER);
        previous.setFocusable(drawerPage > 0);
        previous.setFocusableInTouchMode(false);
        previous.setTag("drawer-page-prev");
        styleSurface(previous, oneUi ? 0x00000000 : cardFill, nothing ? borderCol : 0x00000000, focusCol, pillCorner);
        previous.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { if (drawerPage > 0) { drawerPage--; showDrawer(pinSelectionMode); } }
        });
        pager.addView(previous, new LinearLayout.LayoutParams(dp(42), dp(30)));

        LinearLayout dotsWrap = new LinearLayout(this);
        dotsWrap.setOrientation(LinearLayout.HORIZONTAL);
        dotsWrap.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        dotsWrap.setGravity(Gravity.CENTER);
        if (pageCount <= 7) {
            for (int pi = 0; pi < pageCount; pi++) {
                View dot = new View(this);
                boolean active = (pi == drawerPage);
                GradientDrawable dbg = new GradientDrawable();
                dbg.setShape(GradientDrawable.RECTANGLE);
                dbg.setCornerRadius(dp(4));
                dbg.setColor(active ? accentCol : ((mutedCol & 0x00FFFFFF) | 0x66000000));
                dot.setBackgroundDrawable(dbg);
                LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(dp(active ? 16 : 6), dp(6));
                dlp.setMargins(dp(3), 0, dp(3), 0);
                dotsWrap.addView(dot, dlp);
            }
        } else {
            TextView pageLabel = new TextView(this);
            pageLabel.setText((drawerPage + 1) + " / " + pageCount);
            pageLabel.setTextColor(textCol);
            pageLabel.setTextSize(10);
            pageLabel.setGravity(Gravity.CENTER);
            if (mono) pageLabel.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
            dotsWrap.addView(pageLabel);
        }
        pager.addView(dotsWrap, new LinearLayout.LayoutParams(0, dp(30), 1f));

        TextView next = new TextView(this);
        next.setText("›");
        next.setTextSize(20);
        next.setTextColor(drawerPage + 1 < pageCount ? accentCol : mutedCol);
        next.setGravity(Gravity.CENTER);
        next.setFocusable(drawerPage + 1 < pageCount);
        next.setFocusableInTouchMode(false);
        next.setTag("drawer-page-next");
        styleSurface(next, oneUi ? 0x00000000 : cardFill, nothing ? borderCol : 0x00000000, focusCol, pillCorner);
        next.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { if (drawerPage + 1 < pageCount) { drawerPage++; showDrawer(pinSelectionMode); } }
        });
        pager.addView(next, new LinearLayout.LayoutParams(dp(42), dp(30)));
        LinearLayout.LayoutParams pgLp = new LinearLayout.LayoutParams(-1, dp(34));
        pgLp.topMargin = dp(8);
        list.addView(pager, pgLp);

        if (last > first) {
            int focusIndex = first;
            for (int i = first; i < last; i++) {
                if (isPinned(drawerApps.get(i))) { focusIndex = i; break; }
            }
            int rowIndex = (focusIndex - first) / columns;
            int colIndex = (focusIndex - first) % columns;
            View focusRow = gridCard.getChildAt(rowIndex);
            if (focusRow instanceof LinearLayout) {
                LinearLayout row = (LinearLayout) focusRow;
                if (colIndex < row.getChildCount()) row.getChildAt(colIndex).requestFocus();
            }
        } else if (drawerApps.isEmpty()) {
            TextView noResults = new TextView(this);
            noResults.setText(R.string.launcher_no_results);
            noResults.setTextColor(mutedCol);
            noResults.setGravity(Gravity.CENTER);
            noResults.setTextSize(12);
            list.addView(noResults, new LinearLayout.LayoutParams(-1, dp(52)));
            clearSearch.requestFocus();
        } else editGrid.requestFocus();
    }

    private boolean isDrawerFolderMember(ResolveInfo info) {
        if (info == null) return false;
        String key = componentKey(info);
        for (ResolveInfo possibleFolder : installedApps) {
            if (possibleFolder != info && isFolder(possibleFolder) &&
                    containsComponent(getFolderApps(possibleFolder), key)) return true;
        }
        return false;
    }

    private List<ResolveInfo> getDrawerApps() {
        List<ResolveInfo> result = new ArrayList<ResolveInfo>();
        String query = drawerSearchQuery;
        for (ResolveInfo info : installedApps) {
            if (isDrawerFolderMember(info) || isDrawerAppHidden(info)) continue;
            String label = isFolder(info) ? getFolderName(info) :
                    info.loadLabel(getPackageManager()).toString();
            if (T9Matcher.matches(label, query)) result.add(info);
        }
        return result;
    }

    private void showDrawerCreateFolderDialog() {
        final List<ResolveInfo> candidates = new ArrayList<ResolveInfo>();
        final List<String> labels = new ArrayList<String>();
        for (ResolveInfo info : installedApps) {
            if (!isFolder(info) && !isDrawerFolderMember(info)) {
                candidates.add(info);
                labels.add(info.loadLabel(getPackageManager()).toString());
            }
        }
        if (candidates.size() < 2) {
            android.widget.Toast.makeText(this, "Select at least two apps to create a folder", android.widget.Toast.LENGTH_SHORT).show();
            return;
        }
        LinearLayout form = new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding(dp(12), dp(6), dp(12), dp(6));
        final EditText folderName = new EditText(this);
        folderName.setSingleLine(true);
        folderName.setHint("Folder name");
        form.addView(folderName, new LinearLayout.LayoutParams(-1, dp(48)));
        TextView hint = new TextView(this);
        hint.setText("Select two or more apps");
        hint.setTextSize(12);
        hint.setPadding(0, dp(5), 0, dp(5));
        form.addView(hint);
        final android.widget.ListView choices = new android.widget.ListView(this);
        choices.setChoiceMode(android.widget.ListView.CHOICE_MODE_MULTIPLE);
        choices.setAdapter(new android.widget.ArrayAdapter<String>(this,
                android.R.layout.simple_list_item_multiple_choice, labels));
        form.addView(choices, new LinearLayout.LayoutParams(-1, dp(250)));
        new android.app.AlertDialog.Builder(this).setTitle("Create app folder")
                .setView(form)
                .setPositiveButton("Create", new android.content.DialogInterface.OnClickListener() {
                    @Override public void onClick(android.content.DialogInterface dialog, int which) {
                        android.util.SparseBooleanArray checked = choices.getCheckedItemPositions();
                        List<ResolveInfo> selected = new ArrayList<ResolveInfo>();
                        for (int i = 0; i < candidates.size(); i++) if (checked.get(i)) selected.add(candidates.get(i));
                        if (selected.size() < 2) {
                            android.widget.Toast.makeText(QinsLauncherActivity.this, "Choose at least two apps", android.widget.Toast.LENGTH_SHORT).show();
                            return;
                        }
                        String name = folderName.getText().toString().trim();
                        if (name.length() == 0) name = "Folder";
                        StringBuilder members = new StringBuilder();
                        for (ResolveInfo info : selected) {
                            if (members.length() > 0) members.append('\n');
                            members.append(componentKey(info));
                        }
                        String anchorKey = componentKey(selected.get(0));
                        getSharedPreferences(FOLDER_PREFS, MODE_PRIVATE).edit()
                                .putString("apps:" + anchorKey, members.toString())
                                .putString("name:" + anchorKey, name).commit();
                        drawerPage = 0;
                        showDrawer(false);
                    }
                }).setNegativeButton(android.R.string.cancel, null).show();
    }

    private void showDrawerFolderActions(final ResolveInfo folder) {
        final String[] actions = new String[] {"Open folder", "Add apps", "Rename", "Ungroup", "Add folder to Home"};
        new android.app.AlertDialog.Builder(this).setTitle(getFolderName(folder))
                .setItems(actions, new android.content.DialogInterface.OnClickListener() {
                    @Override public void onClick(android.content.DialogInterface dialog, int which) {
                        if (which == 0) openHomeFolder(folder);
                        else if (which == 1) showDrawerFolderAddPicker(folder);
                        else if (which == 2) renameDrawerFolder(folder);
                        else if (which == 3) {
                            getSharedPreferences(FOLDER_PREFS, MODE_PRIVATE).edit()
                                    .remove("apps:" + componentKey(folder))
                                    .remove("name:" + componentKey(folder)).commit();
                            drawerPage = 0;
                            showDrawer(false);
                        } else pinApp(folder, false);
                    }
                }).setNegativeButton(android.R.string.cancel, null).show();
    }

    private void showDrawerFolderAddPicker(final ResolveInfo folder) {
        final List<ResolveInfo> candidates = new ArrayList<ResolveInfo>();
        for (ResolveInfo info : installedApps) {
            if (info != folder && !isFolder(info) && !isDrawerFolderMember(info)) candidates.add(info);
        }
        if (candidates.isEmpty()) return;
        String[] names = new String[candidates.size()];
        for (int i = 0; i < candidates.size(); i++) names[i] = candidates.get(i).loadLabel(getPackageManager()).toString();
        new android.app.AlertDialog.Builder(this).setTitle("Add apps to " + getFolderName(folder))
                .setItems(names, new android.content.DialogInterface.OnClickListener() {
                    @Override public void onClick(android.content.DialogInterface dialog, int which) {
                        String key = componentKey(folder);
                        String raw = getSharedPreferences(FOLDER_PREFS, MODE_PRIVATE).getString("apps:" + key, key);
                        String add = componentKey(candidates.get(which));
                        getSharedPreferences(FOLDER_PREFS, MODE_PRIVATE).edit()
                                .putString("apps:" + key, raw + "\n" + add).commit();
                        showDrawer(false);
                    }
                }).setNegativeButton(android.R.string.cancel, null).show();
    }

    private void renameDrawerFolder(final ResolveInfo folder) {
        final EditText name = new EditText(this);
        name.setSingleLine(true);
        name.setText(getFolderName(folder));
        new android.app.AlertDialog.Builder(this).setTitle("Rename folder")
                .setView(name).setPositiveButton(android.R.string.ok, new android.content.DialogInterface.OnClickListener() {
                    @Override public void onClick(android.content.DialogInterface dialog, int which) {
                        String value = name.getText().toString().trim();
                        if (value.length() == 0) value = "Folder";
                        getSharedPreferences(FOLDER_PREFS, MODE_PRIVATE).edit()
                                .putString("name:" + componentKey(folder), value).commit();
                        showDrawer(false);
                    }
                }).setNegativeButton(android.R.string.cancel, null).show();
    }

    private int digitFromKeyCode(int keyCode) {
        if (keyCode >= KeyEvent.KEYCODE_0 && keyCode <= KeyEvent.KEYCODE_9) {
            return keyCode - KeyEvent.KEYCODE_0;
        }
        if (keyCode >= KeyEvent.KEYCODE_NUMPAD_0 && keyCode <= KeyEvent.KEYCODE_NUMPAD_9) {
            return keyCode - KeyEvent.KEYCODE_NUMPAD_0;
        }
        return -1;
    }

    private void pinApp(ResolveInfo info, boolean returnHome) {
        if (isPinned(info)) {
            android.widget.Toast.makeText(this, R.string.launcher_already_pinned,
                    android.widget.Toast.LENGTH_SHORT).show();
            if (returnHome) showHome(false);
            else showDrawer(false);
            return;
        }
        pinnedApps.add(info);
        savePinnedApps();
        if (returnHome) {
            selectedHomeIndex = pinnedApps.size() - 1;
            page = selectedHomeIndex / APPS_PER_PAGE;
            editMode = true;
            showHome(false);
            focusHomeIndex(selectedHomeIndex);
        } else {
            showDrawer(false);
            android.widget.Toast.makeText(this, R.string.launcher_added,
                    android.widget.Toast.LENGTH_SHORT).show();
        }
    }

    private void showPagePicker() {
        final String[] labels = new String[pageCount()];
        for (int i = 0; i < labels.length; i++) labels[i] = "Page " + (i + 1) + (i == page ? "  •" : "");
        new android.app.AlertDialog.Builder(this).setTitle("Go to page")
                .setItems(labels, new android.content.DialogInterface.OnClickListener() {
                    @Override public void onClick(android.content.DialogInterface dialog, int which) {
                        page = which; editMode = false; showHome(false);
                    }
                }).setNegativeButton("Cancel", null).show();
    }

    private void showAddPageDialog() {
        if (pageCount() >= 12) {
            android.widget.Toast.makeText(this, "Maximum 12 pages", android.widget.Toast.LENGTH_SHORT).show();
            return;
        }
        new android.app.AlertDialog.Builder(this).setTitle("Add a home page?")
                .setMessage("Create another page for your apps.")
                .setPositiveButton("＋ Add page", new android.content.DialogInterface.OnClickListener() {
                    @Override public void onClick(android.content.DialogInterface dialog, int which) { addHomePage(); }
                }).setNegativeButton("Cancel", null).show();
    }

    private void showThemePicker() {
        final ThemeManager.Appearance[] options = ThemeManager.getAppearances();
        final List<ThemeManager.CustomThemePreset> presets = ThemeManager.getCustomThemePresets(this);
        final boolean modernUi = ThemeManager.isModernUiEnabled(this);
        final boolean hideApps = isHomeAppsHidden();
        final String currentId = appearance().id;
        final String activePresetId = ThemeManager.getActiveCustomPresetId(this);
        final QinsuiQuickSettingsManager.OemPalette pal =
                QinsuiQuickSettingsManager.OemPalette.forContext(this, currentId);

        int baseCount = options.length;
        int presetCount = presets.size();
        String[] labels = new String[baseCount + presetCount + 3];
        int selected = -1;
        for (int i = 0; i < baseCount; i++) {
            boolean active = modernUi && options[i].id.equals(currentId) && activePresetId.length() == 0;
            String title = ThemeManager.APPEARANCE_GALAXY.equals(options[i].id) ? "One UI 9 (Samsung)"
                    : (ThemeManager.APPEARANCE_PIXEL.equals(options[i].id) ? "Android 16 (Pixel)" : "Nothing OS 3");
            labels[i] = title + (active ? "  ✓" : "");
            if (active) selected = i;
        }
        for (int i = 0; i < presetCount; i++) {
            ThemeManager.CustomThemePreset pr = presets.get(i);
            boolean active = modernUi && pr.id.equals(activePresetId);
            labels[baseCount + i] = "🎨 " + pr.name + (active ? "  ✓" : "");
            if (active) selected = baseCount + i;
        }
        final int idxGoodLock = baseCount + presetCount;
        final int idxClassic = idxGoodLock + 1;
        final int idxHideApps = idxClassic + 1;

        labels[idxGoodLock] = "🎨 עיצוב ערכה מותאמת (Good Lock · צבע סמן ועוד)";
        labels[idxClassic] = modernUi
                ? "לאונצ'ר רגיל של QINS (כבה עדכון)"
                : "לאונצ'ר רגיל של QINS  ✓  (לחץ להפעיל עדכון)";
        if (!modernUi) selected = idxClassic;
        labels[idxHideApps] = hideApps
                ? "אפליקציות במסך הבית: מוסתרות  ✓"
                : "הסתר אפליקציות ממסך הבית (מסך נקי)";

        android.app.AlertDialog.Builder builder = new android.app.AlertDialog.Builder(this)
                .setTitle(R.string.launcher_choose_theme)
                .setSingleChoiceItems(labels, selected, new android.content.DialogInterface.OnClickListener() {
                    @Override public void onClick(android.content.DialogInterface dialog, int which) {
                        dialog.dismiss();
                        if (which < options.length) {
                            ThemeManager.setModernUiEnabled(QinsLauncherActivity.this, true);
                            ThemeManager.applyAppearance(QinsLauncherActivity.this, options[which].id);
                            getSharedPreferences("qins_interface", MODE_PRIVATE).edit()
                                    .remove("active_custom_preset_id").commit();
                            refreshLauncherSurface();
                        } else if (which < idxGoodLock) {
                            ThemeManager.applyCustomThemePreset(QinsLauncherActivity.this,
                                    presets.get(which - options.length));
                            refreshLauncherSurface();
                        } else if (which == idxGoodLock) {
                            showThemeEditor();
                        } else if (which == idxClassic) {
                            boolean nextModern = !modernUi;
                            ThemeManager.setModernUiEnabled(QinsLauncherActivity.this, nextModern);
                            if (!nextModern && HomeModeManager.isBridgeModeEnabled(QinsLauncherActivity.this)) {
                                android.widget.Toast.makeText(QinsLauncherActivity.this,
                                        "עדכון הממשק כובה — חוזר ללאונצ'ר המקורי של QINS",
                                        android.widget.Toast.LENGTH_SHORT).show();
                                HomeModeManager.launchStockLauncher(QinsLauncherActivity.this);
                                finish();
                            } else {
                                refreshLauncherSurface();
                            }
                        } else {
                            setHomeAppsHidden(!hideApps);
                            refreshLauncherSurface();
                        }
                    }
                })
                .setNeutralButton(R.string.launcher_smart_colors, new android.content.DialogInterface.OnClickListener() {
                    @Override public void onClick(android.content.DialogInterface dialog, int which) { applySmartColors(); }
                })
                .setNegativeButton(android.R.string.cancel, null);

        // Nothing OS 3 stays strictly Dark Mode only (no Light/White mode switch).
        if (modernUi && !ThemeManager.APPEARANCE_NOTHING.equals(currentId)) {
            builder.setPositiveButton(ThemeManager.isDarkMode(this) ? R.string.launcher_light_mode : R.string.launcher_dark_mode,
                    new android.content.DialogInterface.OnClickListener() {
                @Override public void onClick(android.content.DialogInterface dialog, int which) {
                    ThemeManager.toggleDarkMode(QinsLauncherActivity.this);
                    refreshLauncherSurface();
                }
            });
        }
        android.app.AlertDialog dialog = builder.create();
        dialog.show();
        KeyboardSupport.styleDialogButtons(dialog, pal);
    }

    private void applySmartColors() {
        ThemeManager.Appearance current=appearance();int accent=ThemeManager.smartAccent(loadWallpaperBitmap(),current.accent);ThemeManager.setCustomColor(this,current.id,"accent",accent);refreshLauncherSurface();android.widget.Toast.makeText(this,R.string.launcher_smart_colors_applied,android.widget.Toast.LENGTH_SHORT).show();
    }

    private void cycleAppearance() {
        String[] ids = new String[] {ThemeManager.APPEARANCE_GALAXY, ThemeManager.APPEARANCE_PIXEL, ThemeManager.APPEARANCE_NOTHING};
        String current = appearance().id;
        int next = 0;
        for (int i = 0; i < ids.length; i++) if (ids[i].equals(current)) next = (i + 1) % ids.length;
        ThemeManager.applyAppearance(this, ids[next]);
        if (quickPanelExpanded) showQuickPanel(false);
        else showCompactQuickPanel(false);
    }

    private String clockStyleKey(ThemeManager.Appearance a) { return "clock_" + a.id; }
    private String clockStyle(ThemeManager.Appearance a) {
        return getSharedPreferences("qins_clock", MODE_PRIVATE).getString(clockStyleKey(a), defaultClockStyle(a));
    }
    private String defaultClockStyle(ThemeManager.Appearance a) {
        if (ThemeManager.APPEARANCE_NOTHING.equals(a.id)) return "dot";
        if (ThemeManager.APPEARANCE_PIXEL.equals(a.id)) return "material";
        return "oneui";
    }
    private String[] clockStyleOptions(ThemeManager.Appearance a) {
        if (ThemeManager.APPEARANCE_NOTHING.equals(a.id)) return new String[] {"dot", "mono", "digital", "stacked", "compact", "analog", "condensed", "serif"};
        if (ThemeManager.APPEARANCE_PIXEL.equals(a.id)) return new String[] {"material", "bold", "stacked", "compact", "analog", "condensed", "serif"};
        return new String[] {"oneui", "stacked", "compact", "analog", "condensed", "serif"};
    }
    private String[] clockStyleLabels(ThemeManager.Appearance a) {
        if (ThemeManager.APPEARANCE_NOTHING.equals(a.id)) return new String[] {"Nothing dot matrix", "Monospace", "Digital bold", "Stacked red dots", "Compact", "Analog", "Condensed", "Serif"};
        if (ThemeManager.APPEARANCE_PIXEL.equals(a.id)) return new String[] {"Material", "Bold digital", "Stacked clock", "Compact", "Analog", "Condensed", "Serif"};
        return new String[] {"One UI large", "Stacked digital", "Compact", "Analog", "Condensed", "Serif"};
    }
    private String clockBackgroundKey(ThemeManager.Appearance a) {
        return "clock_background_" + a.id;
    }

    private boolean clockBackgroundFilled(ThemeManager.Appearance a) {
        return getSharedPreferences("qins_clock", MODE_PRIVATE)
                .getBoolean(clockBackgroundKey(a), false);
    }

    private int clockBackgroundColor(ThemeManager.Appearance a) {
        return getSharedPreferences("qins_clock", MODE_PRIVATE)
                .getInt("clock_background_color_" + a.id, a.surface);
    }

    private void showClockBackgroundPicker() {
        final ThemeManager.Appearance a = appearance();
        final String[] labels = new String[] {
                "Transparent", "Theme color", "Charcoal", "White", "Blue", "Purple",
                "Teal", "Amber", "Red", "Green"
        };
        final int[] colors = new int[] {
                0x00000000, a.surface, 0xFF292D32, 0xFFF4F4F1, 0xFF315B9A,
                0xFF654A87, 0xFF176D68, 0xFF9A6A20, 0xFF9D3434, 0xFF426B45
        };
        final android.content.SharedPreferences prefs = getSharedPreferences("qins_clock", MODE_PRIVATE);
        int selected = 0;
        if (clockBackgroundFilled(a)) {
            int saved = prefs.getInt("clock_background_color_" + a.id, a.surface);
            selected = 1;
            for (int i = 1; i < colors.length; i++) if (colors[i] == saved) { selected = i; break; }
        }
        new android.app.AlertDialog.Builder(this)
                .setTitle(R.string.launcher_clock_background)
                .setSingleChoiceItems(labels, selected,
                        new android.content.DialogInterface.OnClickListener() {
                    @Override public void onClick(android.content.DialogInterface dialog, int which) {
                        android.content.SharedPreferences.Editor edit = prefs.edit();
                        edit.putBoolean(clockBackgroundKey(a), which != 0);
                        if (which != 0) edit.putInt("clock_background_color_" + a.id, colors[which]);
                        edit.commit();
                        dialog.dismiss();
                        int chosen = which == 0 ? 0x00000000 : colors[which];
                        if (clockEditorPreviewCard != null) {
                            styleSurface(clockEditorPreviewCard, chosen, which == 0 ? 0x00000000 : a.border, a.focus, a.cardCornerDp);
                        }
                        if (clockView != null) {
                            styleSurface(clockView, chosen, which == 0 ? 0x00000000 : a.border, a.focus, a.cardCornerDp);
                        }
                    }
                }).setNegativeButton(android.R.string.cancel, null).show();
    }

    private void showClockColorPicker(final ThemeManager.Appearance a, final Runnable onChanged) {
        final QinsuiQuickSettingsManager.OemPalette pal =
                QinsuiQuickSettingsManager.OemPalette.forContext(this, a.id);
        final String[] names = new String[] {
                "ברירת מחדל של המערכת", "לבן נקי", "כחול סמסונג", "אדום Nothing",
                "מנטה Pixel", "זהב / ענבר", "סגול ניאון", "טורקיז", "שחור כהה"
        };
        final int[] vals = new int[] {
                0, 0xFFFFFFFF, 0xFF3B82F6, 0xFFD71921,
                0xFF4FB380, 0xFFF59E0B, 0xFF8B5CF6, 0xFF06B6D4, 0xFF14161A
        };
        final android.content.SharedPreferences prefs = getSharedPreferences("qins_clock", MODE_PRIVATE);
        int cur = prefs.getInt("clock_text_color_" + a.id, 0);
        int sel = 0;
        for (int i = 0; i < vals.length; i++) if (vals[i] == cur) { sel = i; break; }
        android.app.AlertDialog dlg = new android.app.AlertDialog.Builder(this)
                .setTitle("צבע השעון")
                .setSingleChoiceItems(names, sel, new android.content.DialogInterface.OnClickListener() {
                    @Override public void onClick(android.content.DialogInterface d, int which) {
                        prefs.edit().putInt("clock_text_color_" + a.id, vals[which]).commit();
                        d.dismiss();
                        if (onChanged != null) onChanged.run();
                        showHome(false);
                    }
                }).setNegativeButton("ביטול", null).create();
        dlg.show();
        KeyboardSupport.styleDialogButtons(dlg, pal);
    }

    private void showClockStylePicker() {
        final ThemeManager.Appearance a = appearance();
        final QinsuiQuickSettingsManager.OemPalette pal =
                QinsuiQuickSettingsManager.OemPalette.forContext(this, a.id);
        final String[] values = clockStyleOptions(a);
        final String[] labels = clockStyleLabels(a);
        final android.content.SharedPreferences prefs = getSharedPreferences("qins_clock", MODE_PRIVATE);
        final String[] selectedStyle = new String[] {clockStyle(a)};

        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(10), dp(6), dp(10), dp(8));
        content.setBackgroundColor(pal.bg);

        // Good Lock (ClockFace) live interactive preview with target circle + callout
        final GoodLockClockPreviewView glPreview = new GoodLockClockPreviewView(this);
        clockEditorPreviewCard = null;
        content.addView(glPreview, new LinearLayout.LayoutParams(-1, dp(132)));

        TextView hint = new TextView(this);
        hint.setText("העיגול בתצוגה מראה בדיוק מה משתנה בשעון כעת");
        hint.setTextColor(pal.muted);
        hint.setTextSize(10);
        hint.setPadding(dp(2), dp(5), dp(2), dp(5));
        content.addView(hint);

        final Runnable[] render = new Runnable[1];
        final Runnable refreshGoodLockPreview = new Runnable() {
            @Override public void run() {
                int customText = prefs.getInt("clock_text_color_" + a.id, 0);
                int clkColor = customText != 0 ? customText : pal.text;
                int align = prefs.getInt("clock_alignment", 0);
                boolean compactTop = prefs.getBoolean("clock_compact_top", false);
                glPreview.update(a.id, selectedStyle[0], pal.bg, clkColor, pal.accent,
                        clockBackgroundFilled(a), clockBackgroundColor(a), align, compactTop);
            }
        };

        // Action pills organized with Good Lock role highlighting on focus!
        LinearLayout actionRowOne = new LinearLayout(this);
        actionRowOne.setOrientation(LinearLayout.HORIZONTAL);
        actionRowOne.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        LinearLayout.LayoutParams ar1 = new LinearLayout.LayoutParams(-1, dp(36));
        ar1.bottomMargin = dp(5);
        content.addView(actionRowOne, ar1);

        LinearLayout actionRowTwo = new LinearLayout(this);
        actionRowTwo.setOrientation(LinearLayout.HORIZONTAL);
        actionRowTwo.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        LinearLayout.LayoutParams ar2 = new LinearLayout.LayoutParams(-1, dp(36));
        ar2.bottomMargin = dp(7);
        content.addView(actionRowTwo, ar2);

        TextView colorBtn = quickEditorButton("2 · צבע שעון", pal, new View.OnClickListener() {
            @Override public void onClick(View v) {
                glPreview.setHighlightedRole(GoodLockClockPreviewView.ROLE_COLOR);
                showClockColorPicker(a, refreshGoodLockPreview);
            }
        });
        attachGoodLockRoleFocus(colorBtn, glPreview, GoodLockClockPreviewView.ROLE_COLOR);
        actionRowOne.addView(colorBtn, new LinearLayout.LayoutParams(0, -1, 1));

        TextView background = quickEditorButton("3 · רקע לשעון", pal, new View.OnClickListener() {
            @Override public void onClick(View v) {
                glPreview.setHighlightedRole(GoodLockClockPreviewView.ROLE_BACKGROUND);
                showClockBackgroundPicker();
            }
        });
        attachGoodLockRoleFocus(background, glPreview, GoodLockClockPreviewView.ROLE_BACKGROUND);
        LinearLayout.LayoutParams bgP = new LinearLayout.LayoutParams(0, -1, 1);
        bgP.leftMargin = dp(4);
        actionRowOne.addView(background, bgP);

        TextView display = quickEditorButton("4 · תצוגה", pal, new View.OnClickListener() {
            @Override public void onClick(View v) {
                glPreview.setHighlightedRole(GoodLockClockPreviewView.ROLE_POSITION);
                showClockDisplayPicker();
            }
        });
        attachGoodLockRoleFocus(display, glPreview, GoodLockClockPreviewView.ROLE_POSITION);
        actionRowTwo.addView(display, new LinearLayout.LayoutParams(0, -1, 1));

        TextView position = quickEditorButton("מיקום", pal, new View.OnClickListener() {
            @Override public void onClick(View v) {
                glPreview.setHighlightedRole(GoodLockClockPreviewView.ROLE_POSITION);
                showClockPositionPicker();
            }
        });
        attachGoodLockRoleFocus(position, glPreview, GoodLockClockPreviewView.ROLE_POSITION);
        LinearLayout.LayoutParams posP = new LinearLayout.LayoutParams(0, -1, 1);
        posP.leftMargin = dp(4);
        actionRowTwo.addView(position, posP);

        TextView alignment = quickEditorButton("יישור", pal, new View.OnClickListener() {
            @Override public void onClick(View v) {
                glPreview.setHighlightedRole(GoodLockClockPreviewView.ROLE_POSITION);
                showClockAlignmentPicker();
            }
        });
        attachGoodLockRoleFocus(alignment, glPreview, GoodLockClockPreviewView.ROLE_POSITION);
        LinearLayout.LayoutParams alignP = new LinearLayout.LayoutParams(0, -1, 1);
        alignP.leftMargin = dp(4);
        actionRowTwo.addView(alignment, alignP);

        TextView styleHeading = new TextView(this);
        styleHeading.setText("1 · בחר סגנון שעון");
        styleHeading.setTextColor(pal.accent);
        styleHeading.setTextSize(10);
        styleHeading.setTypeface(pal.mono ? Typeface.MONOSPACE : Typeface.SANS_SERIF, Typeface.BOLD);
        styleHeading.setPadding(dp(2), 0, dp(2), dp(4));
        content.addView(styleHeading);

        final LinearLayout grid = new LinearLayout(this);
        grid.setOrientation(LinearLayout.VERTICAL);
        content.addView(grid, new LinearLayout.LayoutParams(-1, -2));

        render[0] = new Runnable() {
            @Override public void run() {
                refreshGoodLockPreview.run();
                grid.removeAllViews();
                LinearLayout row = null;
                float cardCorner = pal.mono ? 14f : 18f;
                for (int i = 0; i < values.length; i++) {
                    if (i % 2 == 0) {
                        row = new LinearLayout(QinsLauncherActivity.this);
                        row.setOrientation(LinearLayout.HORIZONTAL);
                        row.setGravity(Gravity.CENTER_VERTICAL);
                        LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(-1, dp(56));
                        if (i > 0) rp.topMargin = dp(4);
                        grid.addView(row, rp);
                    }
                    final String value = values[i];
                    boolean selected = value.equals(selectedStyle[0]);
                    LinearLayout option = new LinearLayout(QinsLauncherActivity.this);
                    option.setOrientation(LinearLayout.VERTICAL);
                    option.setGravity(Gravity.CENTER);
                    option.setPadding(dp(3), dp(3), dp(3), dp(3));
                    styleSurface(option, selected ? pal.tileActive : pal.card,
                            selected ? pal.accent : pal.border, pal.focus, cardCorner);
                    attachGoodLockRoleFocus(option, glPreview, GoodLockClockPreviewView.ROLE_STYLE);
                    TextView sample = new TextView(QinsLauncherActivity.this);
                    sample.setText("stacked".equals(value) ? "12\n45" : "12:45");
                    sample.setTextColor(selected ? pal.textOnActive : pal.text);
                    sample.setGravity(Gravity.CENTER);
                    sample.setIncludeFontPadding(false);
                    sample.setTextSize("compact".equals(value) ? 16 : 20);
                    sample.setTypeface(clockTypefaceForStyle(a, value),
                            ("bold".equals(value) || "digital".equals(value)) ? Typeface.BOLD : Typeface.NORMAL);
                    option.addView(sample, new LinearLayout.LayoutParams(-1, dp(32)));
                    TextView name = new TextView(QinsLauncherActivity.this);
                    name.setText(labels[i]);
                    name.setTextColor(selected ? pal.textOnActive : pal.muted);
                    name.setTextSize(8.5f);
                    name.setGravity(Gravity.CENTER);
                    name.setSingleLine(true);
                    name.setEllipsize(android.text.TextUtils.TruncateAt.END);
                    option.addView(name, new LinearLayout.LayoutParams(-1, dp(16)));
                    option.setFocusable(true);
                    option.setFocusableInTouchMode(false);
                    option.setClickable(true);
                    option.setOnClickListener(new View.OnClickListener() {
                        @Override public void onClick(View v) {
                            selectedStyle[0] = value;
                            prefs.edit().putString(clockStyleKey(a), value).commit();
                            glPreview.setHighlightedRole(GoodLockClockPreviewView.ROLE_STYLE);
                            render[0].run();
                            showHome(false);
                        }
                    });
                    LinearLayout.LayoutParams op = new LinearLayout.LayoutParams(0, -1, 1);
                    if (i % 2 == 1) op.leftMargin = dp(4);
                    row.addView(option, op);
                }
                if (values.length % 2 == 1 && row != null) {
                    View filler = new View(QinsLauncherActivity.this);
                    row.addView(filler, new LinearLayout.LayoutParams(0, -1, 1));
                }
            }
        };

        ScrollView editorScroll = new ScrollView(this);
        editorScroll.setFillViewport(false);
        editorScroll.setVerticalScrollBarEnabled(true);
        editorScroll.setBackgroundColor(pal.bg);
        editorScroll.addView(content, new ScrollView.LayoutParams(-1, -2));
        android.app.AlertDialog dialog = new android.app.AlertDialog.Builder(this)
                .setTitle("Good Lock · עריכת שעון")
                .setView(editorScroll)
                .setPositiveButton("סיום", new android.content.DialogInterface.OnClickListener() {
                    @Override public void onClick(android.content.DialogInterface d, int which) {
                        showHome(false);
                    }
                })
                .setNegativeButton("ביטול", null)
                .create();
        dialog.show();
        KeyboardSupport.styleDialogButtons(dialog, pal);
        if (dialog.getWindow() != null) {
            int maxEditorHeight = Math.max(dp(200), Math.min(dp(420), dp(screenHeightDp() - 56)));
            dialog.getWindow().setLayout(-1, maxEditorHeight);
        }
        render[0].run();
    }

    private void attachGoodLockRoleFocus(View target, final GoodLockClockPreviewView preview, final int role) {
        final View.OnFocusChangeListener prev = target.getOnFocusChangeListener();
        target.setOnFocusChangeListener(new View.OnFocusChangeListener() {
            @Override public void onFocusChange(View v, boolean hasFocus) {
                if (prev != null) prev.onFocusChange(v, hasFocus);
                if (hasFocus && preview != null) preview.setHighlightedRole(role);
            }
        });
    }
    private float clockSizeForTheme(ThemeManager.Appearance a, boolean small) {
        String style = clockStyle(a);
        if ("compact".equals(style)) return small ? 23 : 31;
        if ("stacked".equals(style)) return small ? 27 : 37;
        if ("bold".equals(style) || "digital".equals(style)) return small ? 30 : 43;
        if ("mono".equals(style)) return small ? 27 : 38;
        if ("condensed".equals(style)) return small ? 30 : 42;
        if ("serif".equals(style)) return small ? 28 : 39;
        return small ? 29 : 42;
    }
    private Typeface clockTypefaceForStyle(ThemeManager.Appearance a, String style) {
        if ("mono".equals(style) || "dot".equals(style) || a.useMonoType) return Typeface.MONOSPACE;
        if ("digital".equals(style)) return Typeface.create("monospace", Typeface.BOLD);
        if ("condensed".equals(style)) return Typeface.create("sans-serif-condensed", Typeface.NORMAL);
        if ("serif".equals(style)) return Typeface.SERIF;
        if ("bold".equals(style) || "material".equals(style)) return Typeface.create("sans-serif-medium", Typeface.NORMAL);
        return Typeface.create("sans-serif-light", Typeface.NORMAL);
    }

    private Typeface clockTypefaceForTheme(ThemeManager.Appearance a) {
        return clockTypefaceForStyle(a, clockStyle(a));
    }
    private int clockTypefaceStyle() {
        String style = clockStyle(appearance());
        return ("bold".equals(style) || "digital".equals(style)) ? Typeface.BOLD : Typeface.NORMAL;
    }
    private String formatClockForTheme(String time) {
        String style = clockStyle(appearance());
        if ("stacked".equals(style)) return time.replace(":", "\n");
        if ("dot".equals(style)) return time;
        return time;
    }

    private final class ThemePreview extends LinearLayout {
        private final TextView heading;
        private final TextView body;
        private final TextView activeButton;
        private final TextView inactiveButton;
        private final String themeId;
        ThemePreview(Context context) {
            super(context);
            themeId = appearance().id;
            boolean nothing = ThemeManager.APPEARANCE_NOTHING.equals(themeId);
            setOrientation(LinearLayout.VERTICAL);
            setPadding(dp(10), dp(8), dp(10), dp(8));
            heading = new TextView(context);
            heading.setText(nothing ? "NOTHING OS 5  ·  LIVE PREVIEW"
                    : (ThemeManager.APPEARANCE_PIXEL.equals(themeId)
                    ? "ANDROID 17  ·  LIVE PREVIEW" : "ONE UI 8  ·  LIVE PREVIEW"));
            heading.setTextSize(9);
            if (nothing) heading.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
            addView(heading, new LinearLayout.LayoutParams(-1, dp(16)));
            body = new TextView(context);
            body.setText("12:45  ·  82%");
            body.setTextSize(16);
            body.setGravity(Gravity.CENTER_VERTICAL);
            body.setPadding(dp(10), dp(4), dp(10), dp(4));
            if (nothing) body.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
            LinearLayout.LayoutParams bodyParams = new LinearLayout.LayoutParams(-1, dp(48));
            bodyParams.bottomMargin = dp(6);
            addView(body, bodyParams);
            LinearLayout row = new LinearLayout(context);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
            activeButton = new TextView(context);
            activeButton.setText(nothing ? "WI-FI · ON" : "Wi-Fi  ·  ON");
            activeButton.setGravity(Gravity.CENTER);
            activeButton.setTextSize(10);
            if (nothing) activeButton.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
            inactiveButton = new TextView(context);
            inactiveButton.setText(nothing ? "BT · OFF" : "Bluetooth  ·  OFF");
            inactiveButton.setGravity(Gravity.CENTER);
            inactiveButton.setTextSize(10);
            if (nothing) inactiveButton.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
            LinearLayout.LayoutParams cell = new LinearLayout.LayoutParams(0, dp(34), 1);
            row.addView(activeButton, cell);
            LinearLayout.LayoutParams second = new LinearLayout.LayoutParams(0, dp(34), 1);
            second.leftMargin = dp(6);
            row.addView(inactiveButton, second);
            addView(row);
        }
        void update(int[] colors) {
            int radius = ThemeManager.APPEARANCE_GALAXY.equals(themeId) ? 18 :
                    (ThemeManager.APPEARANCE_PIXEL.equals(themeId) ? 17 : 14);
            setBackgroundDrawable(makeShape(colors[1], colors[1], 14, false));
            heading.setTextColor(colors[3]);
            body.setBackgroundDrawable(makeShape(colors[2], colors[2], radius, false));
            body.setTextColor(colors[3]);
            activeButton.setBackgroundDrawable(makeShape(colors[0], colors[0], radius, false));
            activeButton.setTextColor(0xFFFFFFFF);
            inactiveButton.setBackgroundDrawable(makeShape(colors[2], colors[2], radius, false));
            inactiveButton.setTextColor(colors[3]);
        }
    }

    private int[] themeDefaultColors(ThemeManager.Appearance base) {
        return new int[] {base.accent, base.background, base.surface, base.text};
    }

    private String backgroundStyleTitle(String value) {
        if ("theme_2".equals(value)) return "Theme artwork 02";
        if ("theme_3".equals(value)) return "Theme artwork 03";
        if ("gradient".equals(value)) return "Soft gradient";
        if ("minimal".equals(value)) return "Minimal";
        if ("dots".equals(value)) return "Dot pattern";
        if ("photo".equals(value)) return "Photo";
        return "Theme artwork";
    }

    private void showThemeCustomColorPicker(final int roleIndex, final String roleName,
                                             final int[] colors, final ThemePreview preview,
                                             final TextView roleView, final int[] selectedChoices) {
        final int[] channels = new int[] {
                android.graphics.Color.red(colors[roleIndex]),
                android.graphics.Color.green(colors[roleIndex]),
                android.graphics.Color.blue(colors[roleIndex])
        };
        final int[] selectedColor = new int[] {colors[roleIndex]};
        final String[] channelNames = new String[] {"Red", "Green", "Blue"};
        final TextView[] values = new TextView[3];
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(12), dp(8), dp(12), dp(4));
        final TextView swatch = new TextView(this);
        swatch.setText("Preview  ·  " + String.format("#%06X", selectedColor[0] & 0xFFFFFF));
        swatch.setTextColor(0xFFFFFFFF);
        swatch.setGravity(Gravity.CENTER);
        swatch.setBackgroundDrawable(makeShape(selectedColor[0], selectedColor[0], 12, false));
        content.addView(swatch, new LinearLayout.LayoutParams(-1, dp(42)));
        for (int i = 0; i < 3; i++) {
            final int channel = i;
            LinearLayout row = new LinearLayout(this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            TextView label = new TextView(this);
            label.setText(channelNames[i]);
            label.setTextColor(appearance().text);
            label.setTextSize(12);
            row.addView(label, new LinearLayout.LayoutParams(dp(42), -2));
            android.widget.SeekBar slider = new android.widget.SeekBar(this);
            slider.setMax(255);
            slider.setProgress(channels[i]);
            slider.setFocusable(true);
            slider.setFocusableInTouchMode(false);
            row.addView(slider, new LinearLayout.LayoutParams(0, dp(34), 1));
            values[i] = new TextView(this);
            values[i].setText(String.valueOf(channels[i]));
            values[i].setTextColor(appearance().muted);
            values[i].setGravity(Gravity.RIGHT | Gravity.CENTER_VERTICAL);
            values[i].setTextSize(11);
            row.addView(values[i], new LinearLayout.LayoutParams(dp(30), -2));
            content.addView(row, new LinearLayout.LayoutParams(-1, dp(42)));
            slider.setOnSeekBarChangeListener(new android.widget.SeekBar.OnSeekBarChangeListener() {
                @Override public void onProgressChanged(android.widget.SeekBar bar, int progress, boolean fromUser) {
                    channels[channel] = progress;
                    selectedColor[0] = 0xFF000000 | (channels[0] << 16) | (channels[1] << 8) | channels[2];
                    values[channel].setText(String.valueOf(progress));
                    swatch.setText("Preview  ·  " + String.format("#%06X", selectedColor[0] & 0xFFFFFF));
                    swatch.setBackgroundDrawable(makeShape(selectedColor[0], selectedColor[0], 12, false));
                }
                @Override public void onStartTrackingTouch(android.widget.SeekBar bar) { }
                @Override public void onStopTrackingTouch(android.widget.SeekBar bar) { }
            });
        }
        new android.app.AlertDialog.Builder(this)
                .setTitle("Custom " + roleName)
                .setView(content)
                .setPositiveButton("Apply", new android.content.DialogInterface.OnClickListener() {
                    @Override public void onClick(android.content.DialogInterface dialog, int which) {
                        colors[roleIndex] = selectedColor[0];
                        selectedChoices[roleIndex] = 8;
                        preview.update(colors);
                        roleView.setText(roleName + "  ·  Custom");
                        roleView.setCompoundDrawables(null, null, null, null);
                        GradientDrawable dot = new GradientDrawable();
                        dot.setShape(GradientDrawable.OVAL);
                        dot.setColor(selectedColor[0]);
                        dot.setSize(dp(13), dp(13));
                        roleView.setCompoundDrawables(dot, null, null, null);
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void showThemeEditor() {
        final String editingAppearanceId = ThemeManager.isModernUiEnabled(this)
                ? appearance().id : ThemeManager.APPEARANCE_GALAXY;
        final QinsuiQuickSettingsManager.OemPalette basePal = QinsuiQuickSettingsManager.OemPalette.forTheme(
                QinsuiQuickSettingsManager.OemPalette.themeForAppearanceId(editingAppearanceId),
                ThemeManager.isEffectiveDarkMode(this, editingAppearanceId));
        final QinsuiQuickSettingsManager.OemPalette activePal =
                QinsuiQuickSettingsManager.OemPalette.forContext(this, editingAppearanceId);

        // Role order matches GoodLockThemePreviewView: 0=focus, 1=accent, 2=surface, 3=background, 4=text
        final String[] roleKeys = new String[] {"focus", "accent", "surface", "background", "text"};
        final String[] roles = new String[] {
                "1 · צבע סמן (פוקוס)",
                "2 · צבע הדגשה (אריחים וסליידר)",
                "3 · כרטיסים ופאנלים",
                "4 · רקע מסך ווילון",
                "5 · טקסט ושעון"
        };
        final int[] defaults = new int[] {
                basePal.focus, basePal.accent, basePal.card, basePal.bg, basePal.text
        };
        final int[] colors = new int[] {
                ThemeManager.getCustomColor(this, editingAppearanceId, "focus", defaults[0]),
                ThemeManager.getCustomColor(this, editingAppearanceId, "accent", defaults[1]),
                ThemeManager.getCustomColor(this, editingAppearanceId, "surface", defaults[2]),
                ThemeManager.getCustomColor(this, editingAppearanceId, "background", defaults[3]),
                ThemeManager.getCustomColor(this, editingAppearanceId, "text", defaults[4])
        };
        final String[] names = new String[] {
                "ברירת מחדל של המערכת", "כחול סמסונג", "אדום Nothing", "מנטה Pixel",
                "סגול ניאון", "טורקיז", "זהב / ענבר", "ורוד קורל",
                "שחור OLED", "פחם כהה", "לבן נקי", "צבע RGB מותאם..."
        };
        final int[] choices = new int[] {
                0, 0xFF3B82F6, 0xFFD71921, 0xFF4FB380,
                0xFF8B5CF6, 0xFF06B6D4, 0xFFF59E0B, 0xFFEC4899,
                0xFF000000, 0xFF1A1C22, 0xFFFFFFFF
        };
        final int[] selectedChoices = new int[5];
        final TextView[] roleViews = new TextView[5];
        for (int i = 0; i < 5; i++) {
            selectedChoices[i] = 11;
            if (colors[i] == defaults[i]) selectedChoices[i] = 0;
            for (int j = 1; j < choices.length; j++) {
                if (colors[i] == choices[j]) selectedChoices[i] = j;
            }
        }

        final String[] backgroundStyles = new String[] {"theme", "theme_2", "theme_3", "gradient", "minimal", "dots", "photo"};
        final String[] backgroundLabels = ThemeManager.APPEARANCE_NOTHING.equals(editingAppearanceId)
                ? new String[] {"Glyph field", "Signal red slash", "Red orbit", "Soft gradient", "Minimal", "Dot pattern", "Photo wallpaper"}
                : (ThemeManager.APPEARANCE_PIXEL.equals(editingAppearanceId)
                    ? new String[] {"Green / teal flow", "Floating capsules", "Sage petals", "Soft gradient", "Minimal", "Dot pattern", "Photo wallpaper"}
                    : new String[] {"Silver S ribbon", "Metal halo", "Brushed folds", "Soft gradient", "Minimal", "Dot pattern", "Photo wallpaper"});
        final String[] selectedBackground = new String[] {
                getSharedPreferences(BACKGROUND_PREFS, MODE_PRIVATE)
                        .getString(backgroundStyleKey(editingAppearanceId), "theme")
        };

        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(10), dp(6), dp(10), dp(6));
        content.setBackgroundColor(activePal.bg);

        // Live Good Lock (Theme Park) Preview with target ring & Hebrew callout
        final GoodLockThemePreviewView preview = new GoodLockThemePreviewView(this);
        preview.setThemePreview(editingAppearanceId, colors[0], colors[1], colors[2], colors[3], colors[4]);
        preview.setHighlightedRole(GoodLockThemePreviewView.ROLE_FOCUS);
        content.addView(preview, new LinearLayout.LayoutParams(-1, dp(148)));

        TextView hint = new TextView(this);
        hint.setText("העיגול הצהוב בתצוגה מראה בדיוק מה משתנה כעת. בחר צבע ושמור כערכה אישית.");
        hint.setTextSize(10.5f);
        hint.setTextColor(activePal.muted);
        hint.setPadding(dp(2), dp(6), dp(2), dp(6));
        content.addView(hint);

        final float rowRadius = activePal.mono ? 14f : 18f;
        for (int i = 0; i < roles.length; i++) {
            final int roleIndex = i;
            final TextView option = new TextView(this);
            roleViews[i] = option;
            option.setText(roles[i] + "  ·  " + names[selectedChoices[i]]);
            option.setTextSize(12);
            option.setTextColor(activePal.text);
            option.setGravity(Gravity.CENTER_VERTICAL);
            option.setPadding(dp(10), 0, dp(10), 0);
            option.setFocusable(true);
            option.setFocusableInTouchMode(false);
            GradientDrawable swatch = new GradientDrawable();
            swatch.setShape(GradientDrawable.OVAL);
            swatch.setColor(colors[i]);
            swatch.setStroke(dp(1), 0x88FFFFFF);
            swatch.setBounds(0, 0, dp(14), dp(14));
            option.setCompoundDrawables(swatch, null, null, null);
            option.setCompoundDrawablePadding(dp(8));
            styleSurface(option, activePal.card, activePal.border, activePal.focus, rowRadius);
            final View.OnFocusChangeListener baseFocus = option.getOnFocusChangeListener();
            option.setOnFocusChangeListener(new View.OnFocusChangeListener() {
                @Override public void onFocusChange(View v, boolean hasFocus) {
                    if (baseFocus != null) baseFocus.onFocusChange(v, hasFocus);
                    if (hasFocus) preview.setHighlightedRole(roleIndex);
                }
            });
            LinearLayout.LayoutParams op = new LinearLayout.LayoutParams(-1, dp(40));
            op.topMargin = dp(5);
            content.addView(option, op);
            option.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    preview.setHighlightedRole(roleIndex);
                    android.app.AlertDialog pick = new android.app.AlertDialog.Builder(QinsLauncherActivity.this)
                            .setTitle(roles[roleIndex])
                            .setItems(names, new android.content.DialogInterface.OnClickListener() {
                                @Override public void onClick(android.content.DialogInterface dialog, int which) {
                                    if (which == 11) {
                                        dialog.dismiss();
                                        showGoodLockRgbPicker(roleIndex, roles[roleIndex], editingAppearanceId,
                                                colors, preview, roleViews[roleIndex], selectedChoices, activePal);
                                        return;
                                    }
                                    if (which == 0) colors[roleIndex] = defaults[roleIndex];
                                    else if (which < choices.length) colors[roleIndex] = choices[which];
                                    selectedChoices[roleIndex] = which;
                                    preview.setThemePreview(editingAppearanceId, colors[0], colors[1], colors[2], colors[3], colors[4]);
                                    preview.setHighlightedRole(roleIndex);
                                    roleViews[roleIndex].setText(roles[roleIndex] + "  ·  " + names[which]);
                                    GradientDrawable dot = new GradientDrawable();
                                    dot.setShape(GradientDrawable.OVAL);
                                    dot.setColor(colors[roleIndex]);
                                    dot.setStroke(dp(1), 0x88FFFFFF);
                                    dot.setBounds(0, 0, dp(14), dp(14));
                                    roleViews[roleIndex].setCompoundDrawables(dot, null, null, null);
                                }
                            }).setNegativeButton("ביטול", null).create();
                    pick.show();
                    KeyboardSupport.styleDialogButtons(pick, activePal);
                }
            });
        }

        // Background style selector
        final TextView backgroundChoice = new TextView(this);
        backgroundChoice.setText("סגנון רקע  ·  " + backgroundStyleTitle(selectedBackground[0]));
        backgroundChoice.setTextSize(12);
        backgroundChoice.setTextColor(activePal.text);
        backgroundChoice.setGravity(Gravity.CENTER_VERTICAL);
        backgroundChoice.setPadding(dp(10), 0, dp(10), 0);
        backgroundChoice.setFocusable(true);
        backgroundChoice.setFocusableInTouchMode(false);
        styleSurface(backgroundChoice, activePal.card, activePal.border, activePal.focus, rowRadius);
        final View.OnFocusChangeListener bgFocus = backgroundChoice.getOnFocusChangeListener();
        backgroundChoice.setOnFocusChangeListener(new View.OnFocusChangeListener() {
            @Override public void onFocusChange(View v, boolean hasFocus) {
                if (bgFocus != null) bgFocus.onFocusChange(v, hasFocus);
                if (hasFocus) preview.setHighlightedRole(GoodLockThemePreviewView.ROLE_BACKGROUND);
            }
        });
        LinearLayout.LayoutParams bgLp = new LinearLayout.LayoutParams(-1, dp(40));
        bgLp.topMargin = dp(7);
        content.addView(backgroundChoice, bgLp);
        backgroundChoice.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                int selected = 0;
                for (int i = 0; i < backgroundStyles.length; i++) {
                    if (backgroundStyles[i].equals(selectedBackground[0])) selected = i;
                }
                android.app.AlertDialog bgPick = new android.app.AlertDialog.Builder(QinsLauncherActivity.this)
                        .setTitle("בחר רקע")
                        .setSingleChoiceItems(backgroundLabels, selected,
                                new android.content.DialogInterface.OnClickListener() {
                            @Override public void onClick(android.content.DialogInterface dialog, int which) {
                                selectedBackground[0] = backgroundStyles[which];
                                backgroundChoice.setText("סגנון רקע  ·  " + backgroundLabels[which]);
                                dialog.dismiss();
                            }
                        }).setNegativeButton("ביטול", null).create();
                bgPick.show();
                KeyboardSupport.styleDialogButtons(bgPick, activePal);
            }
        });

        // Save as Custom Theme Preset button right inside Good Lock Editor
        TextView saveAsPreset = new TextView(this);
        saveAsPreset.setText("💾 שמור כערכת נושא מותאמת אישית");
        saveAsPreset.setTextSize(12);
        saveAsPreset.setTextColor(activePal.accent);
        saveAsPreset.setTypeface(activePal.mono ? Typeface.MONOSPACE : Typeface.SANS_SERIF, Typeface.BOLD);
        saveAsPreset.setGravity(Gravity.CENTER);
        saveAsPreset.setFocusable(true);
        saveAsPreset.setFocusableInTouchMode(false);
        styleSurface(saveAsPreset, activePal.tileInactive, activePal.border, activePal.focus, rowRadius);
        LinearLayout.LayoutParams spLp = new LinearLayout.LayoutParams(-1, dp(40));
        spLp.topMargin = dp(8);
        content.addView(saveAsPreset, spLp);
        saveAsPreset.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                final android.widget.EditText nameInput = new android.widget.EditText(QinsLauncherActivity.this);
                nameInput.setHint("שם הערכה (לדוגמה: כחול שלי)");
                nameInput.setSingleLine(true);
                android.app.AlertDialog nameDlg = new android.app.AlertDialog.Builder(QinsLauncherActivity.this)
                        .setTitle("שמירת ערכת נושא מותאמת")
                        .setView(nameInput)
                        .setPositiveButton("שמור", new android.content.DialogInterface.OnClickListener() {
                            @Override public void onClick(android.content.DialogInterface d2, int w2) {
                                String n = nameInput.getText().toString().trim();
                                if (n.length() == 0) n = "ערכה מותאמת " + (ThemeManager.getCustomThemePresets(QinsLauncherActivity.this).size() + 1);
                                ThemeManager.CustomThemePreset saved = ThemeManager.saveCustomThemePreset(
                                        QinsLauncherActivity.this, n, editingAppearanceId,
                                        colors[0] == defaults[0] ? 0 : colors[0],
                                        colors[1] == defaults[1] ? 0 : colors[1],
                                        colors[2] == defaults[2] ? 0 : colors[2],
                                        colors[3] == defaults[3] ? 0 : colors[3],
                                        colors[4] == defaults[4] ? 0 : colors[4]);
                                if (saved != null) {
                                    ThemeManager.applyCustomThemePreset(QinsLauncherActivity.this, saved);
                                    android.widget.Toast.makeText(QinsLauncherActivity.this,
                                            "נשמרה ערכת הנושא: " + saved.name, android.widget.Toast.LENGTH_SHORT).show();
                                    refreshLauncherSurface();
                                }
                            }
                        })
                        .setNegativeButton("ביטול", null)
                        .create();
                nameDlg.show();
                KeyboardSupport.styleDialogButtons(nameDlg, activePal);
            }
        });

        ScrollView editorScroll = new ScrollView(this);
        editorScroll.setFillViewport(false);
        editorScroll.setVerticalScrollBarEnabled(true);
        editorScroll.addView(content, new ScrollView.LayoutParams(-1, -2));
        android.app.AlertDialog dialog = new android.app.AlertDialog.Builder(this)
                .setTitle("Good Lock · עריכת ערכת נושא")
                .setView(editorScroll)
                .setPositiveButton("החל", new android.content.DialogInterface.OnClickListener() {
                    @Override public void onClick(android.content.DialogInterface d, int which) {
                        for (int i = 0; i < 5; i++) {
                            ThemeManager.setCustomColor(QinsLauncherActivity.this, editingAppearanceId,
                                    roleKeys[i], colors[i] == defaults[i] ? 0 : colors[i]);
                        }
                        getSharedPreferences(BACKGROUND_PREFS, MODE_PRIVATE).edit()
                                .putString(backgroundStyleKey(editingAppearanceId), selectedBackground[0]).commit();
                        refreshLauncherSurface();
                    }
                })
                .setNeutralButton("איפוס", new android.content.DialogInterface.OnClickListener() {
                    @Override public void onClick(android.content.DialogInterface d, int which) {
                        ThemeManager.clearCustomColors(QinsLauncherActivity.this, editingAppearanceId);
                        refreshLauncherSurface();
                    }
                })
                .setNegativeButton("ביטול", null)
                .create();
        dialog.show();
        KeyboardSupport.styleDialogButtons(dialog, activePal);
    }

    private void showGoodLockRgbPicker(final int roleIndex, final String roleName,
                                       final String editingAppearanceId, final int[] colors,
                                       final GoodLockThemePreviewView preview, final TextView roleView,
                                       final int[] selectedChoices,
                                       final QinsuiQuickSettingsManager.OemPalette pal) {
        final int[] channels = new int[] {
                android.graphics.Color.red(colors[roleIndex]),
                android.graphics.Color.green(colors[roleIndex]),
                android.graphics.Color.blue(colors[roleIndex])
        };
        final int[] selectedColor = new int[] {colors[roleIndex]};
        final String[] channelNames = new String[] {"R", "G", "B"};
        final TextView[] values = new TextView[3];
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(12), dp(8), dp(12), dp(4));
        final TextView swatch = new TextView(this);
        swatch.setText(String.format("#%06X", selectedColor[0] & 0xFFFFFF));
        swatch.setTextColor(ThemeManager.isColorLight(selectedColor[0]) ? 0xFF121418 : 0xFFFFFFFF);
        swatch.setGravity(Gravity.CENTER);
        swatch.setBackgroundDrawable(makeShape(selectedColor[0], selectedColor[0], 14, false));
        content.addView(swatch, new LinearLayout.LayoutParams(-1, dp(40)));
        for (int i = 0; i < 3; i++) {
            final int channel = i;
            LinearLayout row = new LinearLayout(this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            TextView label = new TextView(this);
            label.setText(channelNames[i]);
            label.setTextColor(pal.text);
            label.setTextSize(12);
            row.addView(label, new LinearLayout.LayoutParams(dp(26), -2));
            android.widget.SeekBar slider = new android.widget.SeekBar(this);
            slider.setMax(255);
            slider.setProgress(channels[i]);
            slider.setFocusable(true);
            slider.setFocusableInTouchMode(false);
            row.addView(slider, new LinearLayout.LayoutParams(0, dp(34), 1));
            values[i] = new TextView(this);
            values[i].setText(String.valueOf(channels[i]));
            values[i].setTextColor(pal.muted);
            values[i].setGravity(Gravity.RIGHT | Gravity.CENTER_VERTICAL);
            values[i].setTextSize(11);
            row.addView(values[i], new LinearLayout.LayoutParams(dp(30), -2));
            content.addView(row, new LinearLayout.LayoutParams(-1, dp(40)));
            slider.setOnSeekBarChangeListener(new android.widget.SeekBar.OnSeekBarChangeListener() {
                @Override public void onProgressChanged(android.widget.SeekBar bar, int progress, boolean fromUser) {
                    channels[channel] = progress;
                    selectedColor[0] = 0xFF000000 | (channels[0] << 16) | (channels[1] << 8) | channels[2];
                    values[channel].setText(String.valueOf(progress));
                    swatch.setText(String.format("#%06X", selectedColor[0] & 0xFFFFFF));
                    swatch.setTextColor(ThemeManager.isColorLight(selectedColor[0]) ? 0xFF121418 : 0xFFFFFFFF);
                    swatch.setBackgroundDrawable(makeShape(selectedColor[0], selectedColor[0], 14, false));
                }
                @Override public void onStartTrackingTouch(android.widget.SeekBar bar) { }
                @Override public void onStopTrackingTouch(android.widget.SeekBar bar) { }
            });
        }
        android.app.AlertDialog dlg = new android.app.AlertDialog.Builder(this)
                .setTitle(roleName)
                .setView(content)
                .setPositiveButton("אישור", new android.content.DialogInterface.OnClickListener() {
                    @Override public void onClick(android.content.DialogInterface dialog, int which) {
                        colors[roleIndex] = selectedColor[0];
                        selectedChoices[roleIndex] = 11;
                        preview.setThemePreview(editingAppearanceId, colors[0], colors[1], colors[2], colors[3], colors[4]);
                        preview.setHighlightedRole(roleIndex);
                        roleView.setText(roleName + "  ·  " + String.format("#%06X", selectedColor[0] & 0xFFFFFF));
                        GradientDrawable dot = new GradientDrawable();
                        dot.setShape(GradientDrawable.OVAL);
                        dot.setColor(selectedColor[0]);
                        dot.setStroke(dp(1), 0x88FFFFFF);
                        dot.setBounds(0, 0, dp(14), dp(14));
                        roleView.setCompoundDrawables(dot, null, null, null);
                    }
                })
                .setNegativeButton("ביטול", null)
                .create();
        dlg.show();
        KeyboardSupport.styleDialogButtons(dlg, pal);
    }

    private boolean isExpandedQuickOption(String key) {
        if (isQuickOption(key)) return true;
        return "clock".equals(key) || "location".equals(key) || "airplane".equals(key) ||
                "media".equals(key) || "notifications".equals(key) || "home".equals(key) ||
                "apps".equals(key);
    }

    private String expandedOrderPrefsKey(String appearanceId) {
        return "expanded_oem_order_" + appearanceId;
    }

    private String[] getExpandedQuickTileKeys() {
        QinsuiQuickSettingsManager.ThemeType theme =
                QinsuiQuickSettingsManager.OemPalette.themeForAppearanceId(appearance().id);
        String[] defaults = QinsuiQuickSettingsManager.defaultExpandedKeys(theme);
        String saved = getSharedPreferences(QUICK_PREFS, MODE_PRIVATE)
                .getString(expandedOrderPrefsKey(appearance().id), "");
        if (saved.length() == 0) return defaults;
        String[] parts = saved.split(",");
        String[] result = new String[defaults.length];
        for (int i = 0; i < defaults.length; i++) {
            result[i] = (i < parts.length && isExpandedQuickOption(parts[i])) ? parts[i] : defaults[i];
        }
        return result;
    }

    private void saveExpandedQuickTileKeys(String[] keys) {
        if (keys == null) return;
        StringBuilder value = new StringBuilder();
        for (int i = 0; i < keys.length; i++) {
            if (i > 0) value.append(',');
            value.append(keys[i]);
        }
        getSharedPreferences(QUICK_PREFS, MODE_PRIVATE).edit()
                .putString(expandedOrderPrefsKey(appearance().id), value.toString()).commit();
    }

    private void showExpandedQuickTileEditor(final int index) {
        final String[] keys = getExpandedQuickTileKeys();
        if (index < 0 || index >= keys.length) return;
        new android.app.AlertDialog.Builder(this)
                .setTitle("Choose expanded tile " + (index + 1))
                .setItems(quickLabels(), new android.content.DialogInterface.OnClickListener() {
                    @Override public void onClick(android.content.DialogInterface dialog, int which) {
                        keys[index] = QUICK_OPTIONS[which];
                        saveExpandedQuickTileKeys(keys);
                        showQuickPanel(true);
                    }
                }).setNegativeButton("Cancel", null).show();
    }

    private void showQuickSettingsEditor() { showQuickSettingsEditor(false); }

    private TextView quickEditorButton(String label, ThemeManager.Appearance a,
                                       View.OnClickListener listener) {
        return quickEditorButton(label,
                QinsuiQuickSettingsManager.OemPalette.forContext(this, a.id), listener);
    }

    private TextView quickEditorButton(String label, QinsuiQuickSettingsManager.OemPalette p,
                                       View.OnClickListener listener) {
        TextView button = new TextView(this);
        button.setText(p.mono ? label.toUpperCase(Locale.US) : label);
        button.setTextColor(p.text);
        button.setTextSize(10);
        if (p.mono) button.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        button.setGravity(Gravity.CENTER);
        button.setFocusable(true);
        button.setFocusableInTouchMode(false);
        button.setClickable(true);
        KeyboardSupport.makeFocusable(button);
        styleSurface(button, p.card, p.border, p.focus, p.mono ? 14f : 18f);
        button.setOnClickListener(listener);
        return button;
    }

    private View makeEditorMiniPill(int bgColor, int strokeColor, int radiusDp, String text, int textColor, boolean mono) {
        TextView v = new TextView(this);
        v.setText(text);
        v.setTextColor(textColor);
        v.setTextSize(8);
        v.setSingleLine(true);
        v.setGravity(Gravity.CENTER);
        if (mono) v.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        GradientDrawable shape = new GradientDrawable();
        shape.setShape(GradientDrawable.RECTANGLE);
        shape.setColor(bgColor);
        shape.setCornerRadius(dp(radiusDp));
        if (strokeColor != 0) shape.setStroke(dp(1), strokeColor);
        v.setBackgroundDrawable(shape);
        return v;
    }

    private void showQuickSettingsEditor(boolean startCompact) {
        final ThemeManager.Appearance a = appearance();
        final QinsuiQuickSettingsManager.OemPalette p =
                QinsuiQuickSettingsManager.OemPalette.forContext(this, a.id);
        final boolean galaxy = ThemeManager.APPEARANCE_GALAXY.equals(a.id);
        final boolean pixel = ThemeManager.APPEARANCE_PIXEL.equals(a.id);
        final boolean nothing = ThemeManager.APPEARANCE_NOTHING.equals(a.id);
        final boolean[] compactMode = new boolean[] {startCompact};
        final int[] expandedPage = new int[] {quickTilePage};
        final int[] selected = new int[] {0};
        final String[][] working = new String[][] {getQuickTileKeys(), getExpandedQuickTileKeys()};
        final int tilesPerExpandedPage = QinsuiQuickSettingsManager.tilesPerPage(p.theme);

        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setBackgroundColor(p.bg);
        content.setPadding(dp(8), dp(6), dp(8), dp(8));

        LinearLayout tabs = new LinearLayout(this);
        tabs.setOrientation(LinearLayout.HORIZONTAL);
        tabs.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        final TextView compactTab = quickEditorButton("מצומצם", p, null);
        final TextView expandedTab1 = quickEditorButton("מורחב · 1", p, null);
        final TextView expandedTab2 = quickEditorButton("מורחב · 2", p, null);
        tabs.addView(compactTab, new LinearLayout.LayoutParams(0, dp(32), 1));
        LinearLayout.LayoutParams e1p = new LinearLayout.LayoutParams(0, dp(32), 1);
        e1p.leftMargin = dp(4);
        tabs.addView(expandedTab1, e1p);
        LinearLayout.LayoutParams e2p = new LinearLayout.LayoutParams(0, dp(32), 1);
        e2p.leftMargin = dp(4);
        tabs.addView(expandedTab2, e2p);
        content.addView(tabs);

        TextView hint = new TextView(this);
        hint.setText("בחר אריח בתצוגה כדי להחליף או להזיז · נתמכים 2 עמודי אריחים בכל הערכות");
        hint.setTextColor(p.muted);
        hint.setTextSize(9);
        hint.setPadding(dp(2), dp(5), dp(2), dp(5));
        content.addView(hint);

        final LinearLayout preview = new LinearLayout(this);
        preview.setOrientation(LinearLayout.VERTICAL);
        preview.setPadding(dp(7), dp(7), dp(7), dp(7));
        GradientDrawable previewBg = new GradientDrawable();
        previewBg.setShape(GradientDrawable.RECTANGLE);
        previewBg.setColor(p.bg);
        previewBg.setCornerRadius(dp(18));
        previewBg.setStroke(dp(1), p.border);
        preview.setBackgroundDrawable(previewBg);
        LinearLayout.LayoutParams previewLp = new LinearLayout.LayoutParams(-1, -2);
        previewLp.leftMargin = dp(8);
        previewLp.rightMargin = dp(8);
        content.addView(preview, previewLp);

        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        actions.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        actions.setPadding(0, dp(7), 0, 0);
        content.addView(actions);
        LinearLayout extras = new LinearLayout(this);
        extras.setOrientation(LinearLayout.HORIZONTAL);
        extras.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        LinearLayout.LayoutParams extrasParams = new LinearLayout.LayoutParams(-1, dp(32));
        extrasParams.topMargin = dp(5);
        content.addView(extras, extrasParams);
        TextView tileSizes = quickEditorButton("גודל", p, new View.OnClickListener() {
            @Override public void onClick(View v) { showQuickTileSizePicker(); }
        });
        extras.addView(tileSizes, new LinearLayout.LayoutParams(0, -1, 1));
        TextView colors = quickEditorButton("צבעים", p, new View.OnClickListener() {
            @Override public void onClick(View v) { showThemeEditor(); }
        });
        LinearLayout.LayoutParams colorsParams = new LinearLayout.LayoutParams(0, -1, 1);
        colorsParams.leftMargin = dp(4); extras.addView(colors, colorsParams);
        TextView clock = quickEditorButton("שעון", p, new View.OnClickListener() {
            @Override public void onClick(View v) { showClockStylePicker(); }
        });
        LinearLayout.LayoutParams clockParams = new LinearLayout.LayoutParams(0, -1, 1);
        clockParams.leftMargin = dp(4); extras.addView(clock, clockParams);
        TextView rightKey = quickEditorButton("מקש ימני", p, new View.OnClickListener() {
            @Override public void onClick(View v) { requestRightKeyBinding(); }
        });
        LinearLayout.LayoutParams rightKeyParams = new LinearLayout.LayoutParams(0, -1, 1);
        rightKeyParams.leftMargin = dp(4); extras.addView(rightKey, rightKeyParams);

        ScrollView editorScroll = new ScrollView(this);
        editorScroll.setFillViewport(false);
        editorScroll.setVerticalScrollBarEnabled(true);
        editorScroll.setBackgroundColor(p.bg);
        editorScroll.addView(content, new ScrollView.LayoutParams(-1, -2));
        final android.app.AlertDialog dialog = new android.app.AlertDialog.Builder(this)
                .setTitle("עריכת הגדרות מהירות")
                .setView(editorScroll)
                .setPositiveButton("סיום", null)
                .create();
        dialog.setOnDismissListener(new android.content.DialogInterface.OnDismissListener() {
            @Override public void onDismiss(android.content.DialogInterface d) {
                if (quickPanelVisible && quickPanelExpanded) showQuickPanel(false);
                else if (quickPanelVisible) showCompactQuickPanel(false);
            }
        });

        final Runnable[] render = new Runnable[1];
        final View[] selectedPreviewTile = new View[1];
        final Runnable save = new Runnable() {
            @Override public void run() {
                if (compactMode[0]) saveQuickTileKeys(working[0]);
                else saveExpandedQuickTileKeys(working[1]);
            }
        };

        compactTab.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { compactMode[0] = true; selected[0] = 0; render[0].run(); }
        });
        expandedTab1.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { compactMode[0] = false; expandedPage[0] = 0; quickTilePage = 0; selected[0] = 0; render[0].run(); }
        });
        expandedTab2.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { compactMode[0] = false; expandedPage[0] = 1; quickTilePage = 1; selected[0] = 0; render[0].run(); }
        });

        render[0] = new Runnable() {
            @Override public void run() {
                float tabR = p.mono ? 14f : 18f;
                styleSurface(compactTab, compactMode[0] ? p.tileActive : p.card, p.border, p.focus, tabR);
                compactTab.setTextColor(compactMode[0] ? p.textOnActive : p.text);
                boolean onE1 = !compactMode[0] && expandedPage[0] == 0;
                boolean onE2 = !compactMode[0] && expandedPage[0] == 1;
                styleSurface(expandedTab1, onE1 ? p.tileActive : p.card, p.border, p.focus, tabR);
                expandedTab1.setTextColor(onE1 ? p.textOnActive : p.text);
                styleSurface(expandedTab2, onE2 ? p.tileActive : p.card, p.border, p.focus, tabR);
                expandedTab2.setTextColor(onE2 ? p.textOnActive : p.text);
                preview.removeAllViews();
                selectedPreviewTile[0] = null;

                final String[] keys = working[compactMode[0] ? 0 : 1];
                final int pageOffset = compactMode[0] ? 0 : (expandedPage[0] * tilesPerExpandedPage);
                final int count = compactMode[0] ? 4 : tilesPerExpandedPage;
                final int columns = 4;

                if (!compactMode[0] && pixel) {
                    LinearLayout sliderBar = new LinearLayout(QinsLauncherActivity.this);
                    sliderBar.setOrientation(LinearLayout.HORIZONTAL);
                    sliderBar.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
                    sliderBar.setGravity(Gravity.CENTER_VERTICAL);
                    View activeFill = makeEditorMiniPill(p.tileActive, 0, 12, "☀", p.textOnActive, false);
                    sliderBar.addView(activeFill, new LinearLayout.LayoutParams(0, dp(22), 0.62f));
                    View grip = makeEditorMiniPill(p.focus, 0, 2, "", p.textOnActive, false);
                    LinearLayout.LayoutParams gp = new LinearLayout.LayoutParams(dp(3), dp(22));
                    gp.leftMargin = dp(3); gp.rightMargin = dp(3);
                    sliderBar.addView(grip, gp);
                    View rail = makeEditorMiniPill(p.tileInactive, 0, 5, "", p.muted, false);
                    sliderBar.addView(rail, new LinearLayout.LayoutParams(0, dp(10), 0.38f));
                    LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(-1, dp(24));
                    sp.bottomMargin = dp(7);
                    preview.addView(sliderBar, sp);

                    LinearLayout pills = new LinearLayout(QinsLauncherActivity.this);
                    pills.setOrientation(LinearLayout.HORIZONTAL);
                    pills.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
                    pills.addView(makeEditorMiniPill(p.tileActive, 0, 16, "Internet", p.textOnActive, false),
                            new LinearLayout.LayoutParams(0, dp(32), 1f));
                    LinearLayout.LayoutParams btP = new LinearLayout.LayoutParams(0, dp(32), 1f);
                    btP.leftMargin = dp(5);
                    pills.addView(makeEditorMiniPill(p.tileInactive, 0, 16, "Bluetooth", p.text, false), btP);
                    LinearLayout.LayoutParams pp = new LinearLayout.LayoutParams(-1, dp(32));
                    pp.bottomMargin = dp(8);
                    preview.addView(pills, pp);
                } else if (!compactMode[0] && galaxy) {
                    LinearLayout pills = new LinearLayout(QinsLauncherActivity.this);
                    pills.setOrientation(LinearLayout.HORIZONTAL);
                    pills.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
                    pills.addView(makeEditorMiniPill(p.tileActive, 0, 16, "Wi-Fi", p.textOnActive, false),
                            new LinearLayout.LayoutParams(0, dp(30), 1f));
                    LinearLayout.LayoutParams btP = new LinearLayout.LayoutParams(0, dp(30), 1f);
                    btP.leftMargin = dp(5);
                    pills.addView(makeEditorMiniPill(p.card, p.border, 16, "Bluetooth", p.text, false), btP);
                    LinearLayout.LayoutParams pp = new LinearLayout.LayoutParams(-1, dp(30));
                    pp.bottomMargin = dp(7);
                    preview.addView(pills, pp);
                }

                LinearLayout tileHost = preview;
                if (compactMode[0] || galaxy) {
                    LinearLayout wrapper = new LinearLayout(QinsLauncherActivity.this);
                    wrapper.setOrientation(LinearLayout.VERTICAL);
                    wrapper.setPadding(dp(5), dp(7), dp(5), dp(7));
                    GradientDrawable wrapBg = new GradientDrawable();
                    wrapBg.setShape(GradientDrawable.RECTANGLE);
                    wrapBg.setColor(compactMode[0] ? p.scrimBg : p.card);
                    wrapBg.setCornerRadius(dp(18));
                    if (compactMode[0]) wrapBg.setStroke(dp(1), p.border);
                    wrapper.setBackgroundDrawable(wrapBg);
                    LinearLayout.LayoutParams wp = new LinearLayout.LayoutParams(-1, -2);
                    wp.bottomMargin = dp(7);
                    preview.addView(wrapper, wp);
                    tileHost = wrapper;
                }

                LinearLayout row = null;
                for (int i = 0; i < count; i++) {
                    if (i % columns == 0) {
                        row = new LinearLayout(QinsLauncherActivity.this);
                        row.setOrientation(LinearLayout.HORIZONTAL);
                        row.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
                        row.setGravity(Gravity.CENTER);
                        LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(-1, dp(compactMode[0] ? 68 : 54));
                        if (i > 0) rowParams.topMargin = dp(6);
                        tileHost.addView(row, rowParams);
                    }
                    final int localIdx = i;
                    final int globalIdx = pageOffset + i;
                    boolean isSel = (localIdx == selected[0]);
                    LinearLayout tile = new LinearLayout(QinsLauncherActivity.this);
                    tile.setOrientation(LinearLayout.VERTICAL);
                    tile.setGravity(Gravity.CENTER);
                    tile.setPadding(dp(2), dp(2), dp(2), dp(2));
                    if (compactMode[0] && pixel) {
                        styleSurface(tile, isSel ? p.tileActive : p.tileInactive,
                                isSel ? p.focus : p.border, p.focus, 16f);
                    } else {
                        tile.setBackgroundDrawable(new FocusSurfaceDrawable(
                                0x00000000, isSel ? p.focus : 0x00000000, p.focus, 16f, isSel));
                    }

                    FrameLayout iconBox = new FrameLayout(QinsLauncherActivity.this);
                    if (!compactMode[0] || !pixel) {
                        GradientDrawable iconShape = new GradientDrawable();
                        iconShape.setShape(GradientDrawable.OVAL);
                        iconShape.setColor(isSel ? p.tileActive : p.tileInactive);
                        if (isSel) iconShape.setStroke(dp(2), p.focus);
                        iconBox.setBackgroundDrawable(iconShape);
                    }
                    QinsGlyphView glyph = new QinsGlyphView(QinsLauncherActivity.this,
                            glyphForQuickKey(keys[globalIdx % keys.length]), isSel ? p.textOnActive : p.text);
                    glyph.setVisualStyle(a.id);
                    int iconSize = compactMode[0] ? 18 : 17;
                    iconBox.addView(glyph, new FrameLayout.LayoutParams(dp(iconSize), dp(iconSize), Gravity.CENTER));
                    int boxSize = compactMode[0] ? (pixel ? 26 : 34) : 34;
                    tile.addView(iconBox, new LinearLayout.LayoutParams(dp(boxSize), dp(boxSize)));

                    TextView name = new TextView(QinsLauncherActivity.this);
                    String labelText = quickLabel(keys[globalIdx % keys.length]);
                    name.setText(p.mono ? labelText.toUpperCase(Locale.US) : labelText);
                    name.setTextColor((compactMode[0] && pixel && isSel) ? p.textOnActive : p.text);
                    name.setTextSize(8);
                    name.setGravity(Gravity.CENTER);
                    name.setSingleLine(true);
                    name.setEllipsize(android.text.TextUtils.TruncateAt.END);
                    if (p.mono) name.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
                    LinearLayout.LayoutParams nameLp = new LinearLayout.LayoutParams(-1, -2);
                    nameLp.topMargin = dp(2);
                    tile.addView(name, nameLp);

                    tile.setFocusable(true);
                    tile.setFocusableInTouchMode(false);
                    tile.setClickable(true);
                    tile.setOnClickListener(new View.OnClickListener() {
                        @Override public void onClick(View v) { selected[0] = localIdx; render[0].run(); }
                    });
                    if (isSel) selectedPreviewTile[0] = tile;
                    LinearLayout.LayoutParams tileParams = new LinearLayout.LayoutParams(0, -1, 1);
                    if (i % columns > 0) tileParams.leftMargin = dp(3);
                    row.addView(tile, tileParams);
                }

                if (compactMode[0]) {
                    View handle = makeEditorMiniPill(p.muted, 0, 2, "", p.muted, false);
                    LinearLayout.LayoutParams hp = new LinearLayout.LayoutParams(dp(28), dp(3));
                    hp.gravity = Gravity.CENTER_HORIZONTAL;
                    hp.topMargin = dp(5);
                    tileHost.addView(handle, hp);
                } else if (pixel) {
                    LinearLayout.LayoutParams mp = new LinearLayout.LayoutParams(-1, dp(26));
                    mp.topMargin = dp(7);
                    preview.addView(makeEditorMiniPill(p.tileInactive, 0, 12, "▶  Music", p.text, false), mp);
                } else if (galaxy) {
                    for (int s = 0; s < 2; s++) {
                        LinearLayout sRow = new LinearLayout(QinsLauncherActivity.this);
                        sRow.setOrientation(LinearLayout.HORIZONTAL);
                        sRow.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
                        sRow.setGravity(Gravity.CENTER_VERTICAL);
                        sRow.addView(makeEditorMiniPill(p.tileActive, 0, 11, s == 0 ? "☀" : "🔊", p.textOnActive, false),
                                new LinearLayout.LayoutParams(0, dp(22), 0.55f));
                        sRow.addView(makeEditorMiniPill(p.tileInactive, 0, 11, "", p.muted, false),
                                new LinearLayout.LayoutParams(0, dp(22), 0.30f));
                        LinearLayout.LayoutParams dotP = new LinearLayout.LayoutParams(dp(22), dp(22));
                        dotP.leftMargin = dp(5);
                        sRow.addView(makeEditorMiniPill(p.tileInactive, 0, 11, "", p.text, false), dotP);
                        LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(-1, dp(22));
                        if (s > 0) rp.topMargin = dp(6);
                        preview.addView(sRow, rp);
                    }
                } else if (nothing) {
                    LinearLayout mid = new LinearLayout(QinsLauncherActivity.this);
                    mid.setOrientation(LinearLayout.HORIZONTAL);
                    mid.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
                    View mediaBox = makeEditorMiniPill(p.card, p.border, 12, "♫", p.accent, true);
                    LinearLayout.LayoutParams mP = new LinearLayout.LayoutParams(0, dp(96), 1.06f);
                    mP.rightMargin = dp(7);
                    mid.addView(mediaBox, mP);
                    LinearLayout slRow = new LinearLayout(QinsLauncherActivity.this);
                    slRow.setOrientation(LinearLayout.HORIZONTAL);
                    slRow.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
                    LinearLayout.LayoutParams vP = new LinearLayout.LayoutParams(0, dp(96), 1f);
                    vP.rightMargin = dp(5);
                    slRow.addView(makeEditorMiniPill(p.tileInactive, p.border, 16, "🔊", p.text, true), vP);
                    LinearLayout.LayoutParams bP = new LinearLayout.LayoutParams(0, dp(96), 1f);
                    bP.leftMargin = dp(5);
                    slRow.addView(makeEditorMiniPill(p.tileActive, 0, 16, "☀", p.textOnActive, true), bP);
                    mid.addView(slRow, new LinearLayout.LayoutParams(0, dp(96), 0.94f));
                    LinearLayout.LayoutParams midP = new LinearLayout.LayoutParams(-1, dp(96));
                    midP.topMargin = dp(7);
                    midP.bottomMargin = dp(7);
                    preview.addView(mid, midP);
                    preview.addView(makeEditorMiniPill(p.card, p.border, 12, "NOTIFICATIONS", p.muted, true),
                            new LinearLayout.LayoutParams(-1, dp(30)));
                }

                if (selectedPreviewTile[0] != null) selectedPreviewTile[0].requestFocus();
                actions.removeAllViews();
                TextView change = quickEditorButton("החלף", p, new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        final String[] labels = quickLabels();
                        android.app.AlertDialog pick = new android.app.AlertDialog.Builder(QinsLauncherActivity.this)
                                .setTitle("בחר אריח")
                                .setItems(labels, new android.content.DialogInterface.OnClickListener() {
                                    @Override public void onClick(android.content.DialogInterface d, int which) {
                                        String[] current = working[compactMode[0] ? 0 : 1];
                                        int targetIdx = pageOffset + selected[0];
                                        if (targetIdx >= 0 && targetIdx < current.length) {
                                            current[targetIdx] = QUICK_OPTIONS[which];
                                            save.run();
                                            render[0].run();
                                        }
                                    }
                                }).setNegativeButton("ביטול", null).create();
                        pick.show();
                        KeyboardSupport.styleDialogButtons(pick, p);
                    }
                });
                actions.addView(change, new LinearLayout.LayoutParams(0, dp(34), 1));
                String[] moveLabels = new String[] {"←", "→", "↑", "↓"};
                final int[] deltas = new int[] {-1, 1, -columns, columns};
                for (int m = 0; m < moveLabels.length; m++) {
                    final int delta = deltas[m];
                    TextView move = quickEditorButton(moveLabels[m], p, new View.OnClickListener() {
                        @Override public void onClick(View v) {
                            String[] current = working[compactMode[0] ? 0 : 1];
                            int targetLocal = selected[0] + delta;
                            if (targetLocal < 0 || targetLocal >= count) return;
                            if ((delta == -1 || delta == 1) && selected[0] / columns != targetLocal / columns) return;
                            int srcG = pageOffset + selected[0];
                            int dstG = pageOffset + targetLocal;
                            if (srcG < current.length && dstG < current.length) {
                                String temp = current[srcG]; current[srcG] = current[dstG]; current[dstG] = temp;
                                selected[0] = targetLocal; save.run(); render[0].run();
                            }
                        }
                    });
                    LinearLayout.LayoutParams moveParams = new LinearLayout.LayoutParams(0, dp(34), 0.62f);
                    moveParams.leftMargin = dp(3);
                    actions.addView(move, moveParams);
                }
            }
        };

        dialog.show();
        KeyboardSupport.styleDialogButtons(dialog, p);
        render[0].run();
        if (dialog.getWindow() != null) dialog.getWindow().setLayout(-1, -2);
        if (selectedPreviewTile[0] != null) selectedPreviewTile[0].requestFocus();
        else compactTab.requestFocus();
    }

    private void switchQuickPanelPage(int page) {
        if (!quickPanelVisible || !quickPanelExpanded) return;
        int target = Math.max(0, Math.min(1, page));
        if (quickPanelPage == target) return;
        quickPanelPage = target;
        showQuickPanel(target == 0);
    }

    private View findFirstFocusable(View rootView) {
        if (rootView == null || rootView.getVisibility() != View.VISIBLE) return null;
        if (rootView.isFocusable()) return rootView;
        if (rootView instanceof android.view.ViewGroup) {
            android.view.ViewGroup group = (android.view.ViewGroup) rootView;
            for (int i = 0; i < group.getChildCount(); i++) {
                View found = findFirstFocusable(group.getChildAt(i));
                if (found != null) return found;
            }
        }
        return null;
    }

    private void openNotificationAccessSettings() {
        Intent listenerSettings = new Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS");
        try {
            if (getPackageManager().resolveActivity(listenerSettings, 0) != null) {
                startActivity(listenerSettings);
            } else {
                // Android 4.4 keeps Notification access under Security settings.
                startActivity(new Intent(Settings.ACTION_SECURITY_SETTINGS));
                android.widget.Toast.makeText(this,
                        "Open Notification access in the Security settings", android.widget.Toast.LENGTH_LONG).show();
            }
        } catch (RuntimeException error) {
            try {
                startActivity(new Intent(Settings.ACTION_SECURITY_SETTINGS));
                android.widget.Toast.makeText(this,
                        "Open Notification access in the Security settings", android.widget.Toast.LENGTH_LONG).show();
            } catch (RuntimeException unavailable) {
                android.widget.Toast.makeText(this, "Notification access settings unavailable", android.widget.Toast.LENGTH_LONG).show();
            }
        }
    }

    private void requestRightKeyBinding() {
        awaitingRightKeyBind = true;
        android.widget.Toast.makeText(this, R.string.launcher_press_upper_right_key, android.widget.Toast.LENGTH_LONG).show();
    }

    private View makeOemToolPill(String glyphKey, String label, QinsuiQuickSettingsManager.OemPalette qs,
                                 ThemeManager.Appearance a, boolean accentTint,
                                 final View.OnClickListener clickListener) {
        final boolean pixel = (qs.theme == QinsuiQuickSettingsManager.ThemeType.ANDROID_17);
        final boolean nothing = (qs.theme == QinsuiQuickSettingsManager.ThemeType.NOTHING_OS_5);
        float radius = nothing ? 18f : (pixel ? 22f : 24f);
        int fillColor = pixel ? qs.tileInactive : qs.card;
        int borderColor = pixel ? (qs.dark ? 0x00000000 : qs.border) : qs.border;

        LinearLayout pill = new LinearLayout(this);
        pill.setOrientation(LinearLayout.HORIZONTAL);
        pill.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        pill.setGravity(Gravity.CENTER);
        pill.setPadding(dp(8), dp(4), dp(8), dp(4));
        pill.setFocusable(true);
        pill.setFocusableInTouchMode(false);
        pill.setClickable(true);
        styleSurface(pill, fillColor, borderColor, qs.focus, radius);

        QinsGlyphView glyph = new QinsGlyphView(this, glyphKey, accentTint ? qs.accent : qs.text);
        glyph.setVisualStyle(a.id);
        LinearLayout.LayoutParams gp = new LinearLayout.LayoutParams(dp(15), dp(15));
        gp.rightMargin = dp(5);
        pill.addView(glyph, gp);

        TextView txt = new TextView(this);
        txt.setText(qs.mono ? label.toUpperCase(Locale.US) : label);
        txt.setTextColor(accentTint ? qs.accent : qs.text);
        txt.setTextSize(9);
        txt.setSingleLine(true);
        txt.setEllipsize(android.text.TextUtils.TruncateAt.END);
        txt.setTypeface(qs.mono ? Typeface.MONOSPACE : Typeface.DEFAULT, Typeface.BOLD);
        pill.addView(txt, new LinearLayout.LayoutParams(-2, -2));

        pill.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(final View v) {
                if (pixel) {
                    animatePixelTileBounce(v, new Runnable() {
                        @Override public void run() { if (clickListener != null) clickListener.onClick(v); }
                    });
                } else if (clickListener != null) {
                    clickListener.onClick(v);
                }
            }
        });
        return pill;
    }

    private void showQuickPanel(boolean focusFirst) {
        final String savedFocusTag;
        final int savedScrollY = quickPanelScrollView != null ? quickPanelScrollView.getScrollY() : 0;
        View prevFocus = getCurrentFocus();
        savedFocusTag = (!focusFirst && prevFocus != null && prevFocus.getTag() instanceof String)
                ? (String) prevFocus.getTag() : null;

        boolean shouldAnimate = focusFirst && (!quickPanelVisible || !quickPanelExpanded);
        getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_FULLSCREEN);
        removeCompactPanelOverlay();
        wifiState = null; bluetoothState = null; soundState = null;
        wifiTile = null; bluetoothTile = null; soundTile = null; flashlightTile = null;
        quickGridFirstTile = null; quickGridLastTile = null;
        quickPanelVisible = true;
        quickPanelExpanded = true;
        drawerVisible = false;
        pinSelectionMode = false;
        editMode = false;
        pageContent.removeAllViews();
        if (root != null && root.getChildCount() > 0) {
            root.getChildAt(0).setVisibility(View.GONE);
            // Expanded Quick Settings is truly edge-to-edge with zero outer side gutters.
            root.setPadding(0, 0, 0, 0);
        }
        ThemeManager.Appearance a = appearance();
        final boolean classic = !ThemeManager.isModernUiEnabled(this);
        final QinsuiQuickSettingsManager.OemPalette qs =
                QinsuiQuickSettingsManager.OemPalette.forContext(this, a.id);
        final QinsuiQuickSettingsManager.ThemeType quickTheme = qs.theme;

        pageContent.setBackgroundColor(0x00000000);
        updateNavigationButton();

        ScrollView scroll = new ScrollView(this);
        quickPanelScrollView = scroll;
        scroll.setSmoothScrollingEnabled(true);
        scroll.setFillViewport(true);
        // Never reserve an inset scrollbar gutter on 240x320.
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setScrollBarStyle(View.SCROLLBARS_INSIDE_OVERLAY);
        scroll.setFocusable(false);
        scroll.setDescendantFocusability(android.view.ViewGroup.FOCUS_AFTER_DESCENDANTS);
        scroll.setPadding(0, 0, 0, 0);
        scroll.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(classic ? 0xF5000000 : qs.scrimBg));
        scroll.setClipToPadding(false);

        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setClipChildren(false);
        panel.setClipToPadding(false);
        panel.setPadding(0, dp(2), 0, dp(6));
        panel.setBackgroundColor(0x00000000);
        scroll.addView(panel, new ScrollView.LayoutParams(-1, -2));
        pageContent.addView(scroll, new LinearLayout.LayoutParams(-1, -1));

        // Ultra-slim single-row top utility bar (28dp) so the OEM Quick Settings fills
        // almost the entire 240x320 portrait screen without feeling horizontal or squashed.
        panelDate = null;
        panelBluetoothLabel = null;
        panelSoundLabel = null;

        float chromeCorner = classic ? 8f : (qs.mono ? 12f : 14f);
        LinearLayout topUtility = new LinearLayout(this);
        topUtility.setOrientation(LinearLayout.HORIZONTAL);
        topUtility.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        topUtility.setGravity(Gravity.CENTER_VERTICAL);
        topUtility.setPadding(dp(8), dp(2), dp(8), 0);

        panelClock = new TextView(this);
        panelClock.setTextColor(classic ? 0xFFFFFFFF : qs.text);
        panelClock.setTextSize(12);
        panelClock.setIncludeFontPadding(false);
        panelClock.setTypeface(!classic && qs.mono ? Typeface.MONOSPACE : Typeface.DEFAULT, Typeface.BOLD);
        topUtility.addView(panelClock, new LinearLayout.LayoutParams(-2, -2));

        panelBattery = new TextView(this);
        panelBattery.setTextColor(classic ? 0xFFA3A7B0 : qs.muted);
        panelBattery.setTextSize(9);
        panelBattery.setIncludeFontPadding(false);
        if (!classic && qs.mono) panelBattery.setTypeface(Typeface.MONOSPACE);
        LinearLayout.LayoutParams battParams = new LinearLayout.LayoutParams(-2, -2);
        battParams.leftMargin = dp(6);
        topUtility.addView(panelBattery, battParams);

        panelBluetoothStatus = new QinsGlyphView(this, "bluetooth", classic ? 0xFFA3A7B0 : qs.muted);
        panelBluetoothStatus.setVisualStyle(a.id);
        LinearLayout.LayoutParams btIconParams = new LinearLayout.LayoutParams(dp(13), dp(14));
        btIconParams.leftMargin = dp(6);
        topUtility.addView(panelBluetoothStatus, btIconParams);

        panelSoundStatus = new QinsGlyphView(this, "sound", classic ? 0xFFA3A7B0 : qs.muted);
        panelSoundStatus.setVisualStyle(a.id);
        LinearLayout.LayoutParams sndIconParams = new LinearLayout.LayoutParams(dp(13), dp(14));
        sndIconParams.leftMargin = dp(4);
        topUtility.addView(panelSoundStatus, sndIconParams);

        topUtility.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1f));

        final TextView pageToggle = new TextView(this);
        pageToggle.setTag("qs:page-toggle");
        int notificationCount = NotificationBridgeService.snapshot().size();
        if (quickPanelPage == 0) {
            pageToggle.setText(getString(R.string.launcher_notifications_tab) +
                    (notificationCount > 0 ? " (" + notificationCount + ")" : ""));
        } else {
            pageToggle.setText(R.string.launcher_controls_tab);
        }
        pageToggle.setTextSize(9);
        pageToggle.setSingleLine(true);
        if (!classic && qs.mono) pageToggle.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        pageToggle.setGravity(Gravity.CENTER);
        pageToggle.setPadding(dp(8), 0, dp(8), 0);
        pageToggle.setTextColor(quickPanelPage == 1 ? qs.textOnActive : (classic ? 0xFFFFFFFF : qs.text));
        pageToggle.setFocusable(true);
        pageToggle.setFocusableInTouchMode(false);
        styleSurface(pageToggle, quickPanelPage == 1 ? qs.tileActive : (classic ? 0xFF1A1A1D : qs.card),
                quickPanelPage == 1 ? qs.tileActive : (classic ? 0xFF33353A : qs.border), qs.focus, chromeCorner);
        pageToggle.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { switchQuickPanelPage(quickPanelPage == 0 ? 1 : 0); }
        });
        topUtility.addView(pageToggle, new LinearLayout.LayoutParams(-2, dp(24)));

        // Show Light/Dark toggle only when Modern UI is active and NOT on Nothing OS 5 (Dark Mode only).
        if (!classic && quickTheme != QinsuiQuickSettingsManager.ThemeType.NOTHING_OS_5) {
            TextView modeToggle = new TextView(this);
            modeToggle.setTag("qs:mode-toggle");
            modeToggle.setText(qs.dark ? "☀" : "☾");
            modeToggle.setTextColor(qs.text);
            modeToggle.setTextSize(12);
            modeToggle.setGravity(Gravity.CENTER);
            modeToggle.setContentDescription(getString(qs.dark ? R.string.launcher_light_mode : R.string.launcher_dark_mode));
            modeToggle.setFocusable(true);
            modeToggle.setFocusableInTouchMode(false);
            KeyboardSupport.makeFocusable(modeToggle);
            modeToggle.setBackgroundDrawable(new FocusSurfaceDrawable(0x00000000, 0x00000000, qs.focus, 8f, false));
            modeToggle.setOnFocusChangeListener(new View.OnFocusChangeListener() {
                @Override public void onFocusChange(View v, boolean focused) {
                    v.setBackgroundDrawable(new FocusSurfaceDrawable(
                            focused ? qs.card : 0x00000000,
                            focused ? qs.focus : 0x00000000, qs.focus, 8f, focused));
                }
            });
            modeToggle.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    ThemeManager.toggleDarkMode(QinsLauncherActivity.this);
                    showQuickPanel(false);
                }
            });
            LinearLayout.LayoutParams modeParams = new LinearLayout.LayoutParams(dp(24), dp(24));
            modeParams.leftMargin = dp(4);
            topUtility.addView(modeToggle, modeParams);
        }

        TextView editQuick = new TextView(this);
        editQuick.setTag("qs:edit-quick");
        editQuick.setText("✎");
        editQuick.setTextColor(classic ? 0xFF3B82F6 : qs.accent);
        editQuick.setTextSize(13);
        editQuick.setGravity(Gravity.CENTER);
        editQuick.setContentDescription(getString(R.string.launcher_edit_shortcuts));
        editQuick.setFocusable(true);
        editQuick.setFocusableInTouchMode(false);
        KeyboardSupport.makeFocusable(editQuick);
        editQuick.setBackgroundDrawable(new FocusSurfaceDrawable(0x00000000, 0x00000000, qs.focus, 8f, false));
        editQuick.setOnFocusChangeListener(new View.OnFocusChangeListener() {
            @Override public void onFocusChange(View v, boolean focused) {
                v.setBackgroundDrawable(new FocusSurfaceDrawable(
                        focused ? qs.card : 0x00000000,
                        focused ? qs.focus : 0x00000000, qs.focus, 8f, focused));
            }
        });
        LinearLayout.LayoutParams editParams = new LinearLayout.LayoutParams(dp(24), dp(24));
        editParams.leftMargin = dp(2);
        topUtility.addView(editQuick, editParams);
        editQuick.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { showQuickSettingsEditor(false); }
        });

        panel.addView(topUtility, new LinearLayout.LayoutParams(-1, dp(28)));

        if (quickPanelPage == 1) {
            showNotificationPage(panel, a);
            updateClockAndBattery();
            updateQuickStates();
            pageToggle.requestFocus();
            if (shouldAnimate) animateQuickShadeOpen(scroll);
            return;
        }

        if (classic) {
            // Classic Stock QINS Quick Panel (when Modern UI Update is OFF)
            LinearLayout classicBody = new LinearLayout(this);
            classicBody.setOrientation(LinearLayout.VERTICAL);
            classicBody.setPadding(dp(10), dp(12), dp(10), dp(10));
            final String[] cKeys = new String[] {"wifi", "bluetooth", "sound", "flashlight", "settings"};
            final String[] cLabels = new String[] {"Wi-Fi", "Bluetooth", "קול / רטט", "פנס", "הגדרות מערכת"};
            View firstClassic = null;
            for (int i = 0; i < cKeys.length; i++) {
                final String key = cKeys[i];
                TextView rowBtn = new TextView(this);
                rowBtn.setText(cLabels[i]);
                rowBtn.setTextColor(0xFFFFFFFF);
                rowBtn.setTextSize(13);
                rowBtn.setGravity(Gravity.CENTER_VERTICAL);
                rowBtn.setPadding(dp(12), 0, dp(12), 0);
                rowBtn.setFocusable(true);
                rowBtn.setFocusableInTouchMode(false);
                styleSurface(rowBtn, 0xFF1A1A1D, 0xFF33353A, 0xFF60A5FA, 8f);
                rowBtn.setOnClickListener(new View.OnClickListener() {
                    @Override public void onClick(View v) { performQuickAction(key); }
                });
                LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(-1, dp(42));
                rp.bottomMargin = dp(7);
                classicBody.addView(rowBtn, rp);
                if (firstClassic == null) firstClassic = rowBtn;
            }
            TextView enableModern = new TextView(this);
            enableModern.setText("הפעל עדכון ממשק QINS UI");
            enableModern.setTextColor(0xFF60A5FA);
            enableModern.setTextSize(12);
            enableModern.setGravity(Gravity.CENTER);
            enableModern.setFocusable(true);
            enableModern.setFocusableInTouchMode(false);
            styleSurface(enableModern, 0xFF162030, 0xFF3B82F6, 0xFF60A5FA, 8f);
            enableModern.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    ThemeManager.setModernUiEnabled(QinsLauncherActivity.this, true);
                    showQuickPanel(true);
                }
            });
            LinearLayout.LayoutParams ep = new LinearLayout.LayoutParams(-1, dp(42));
            ep.topMargin = dp(6);
            classicBody.addView(enableModern, ep);
            panel.addView(classicBody, new LinearLayout.LayoutParams(-1, -2));
            updateClockAndBattery();
            updateQuickStates();
            if (focusFirst && firstClassic != null) firstClassic.requestFocus();
            if (shouldAnimate) animateQuickShadeOpen(scroll);
            return;
        }

        // Quick Settings has its own three-layout design system. The launcher
        // appearance selects the matching OEM layout without changing the home theme.
        QinsuiQuickSettingsManager quickSettingsUi = new QinsuiQuickSettingsManager(
                this, quickSettingsController(), new QinsuiQuickSettingsManager.Listener() {
            @Override public void onAction(String action) {
                if (action != null && action.startsWith("brightness_applied:")) {
                    try {
                        applyWindowBrightness(Integer.parseInt(action.substring("brightness_applied:".length())));
                    } catch (NumberFormatException ignored) { }
                } else if ("refresh".equals(action)) {
                    showQuickPanel(false);
                } else if ("media".equals(action)) {
                    NotificationBridgeService.sendMediaKey(QinsLauncherActivity.this,
                            KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE);
                } else if ("sleep".equals(action)) {
                    toggleSleepMode();
                    showQuickPanel(false);
                } else if ("location".equals(action)) {
                    openQuickSetting("location");
                } else if ("clock".equals(action)) {
                    openQuickSetting("clock");
                } else if ("airplane".equals(action)) {
                    openQuickSetting("airplane");
                } else if ("home".equals(action)) {
                    closeQuickPanelAnimated(new Runnable() {
                        @Override public void run() { showHome(false); }
                    });
                } else if ("apps".equals(action)) {
                    showDrawer(false);
                } else {
                    performQuickAction(action);
                }
            }
            @Override public void onLongAction(String action) {
                openQuickSetting(action);
            }
            @Override public void onSwitchTilePage(int nextPage) {
                quickTilePage = Math.max(0, Math.min(1, nextPage));
                showQuickPanel(false);
            }
            @Override public void onOpenNotifications() {
                switchQuickPanelPage(1);
            }
        });
        quickSettingsUi.setFlashlightActive(flashlightEnabled);
        quickSettingsUi.setTilePage(quickTilePage);
        View themedQuickSettings = quickSettingsUi.build(quickTheme, getExpandedQuickTileKeys());
        // Allocate the full remaining portrait viewport height to ALL three OEM layouts so
        // Android 16, One UI 9, and Nothing OS 3 fill the 240x320 screen vertically.
        int qsViewportPx = Math.max(dp(260),
                getResources().getDisplayMetrics().heightPixels - dp(30));
        panel.addView(themedQuickSettings, new LinearLayout.LayoutParams(-1, qsViewportPx));

        // OEM-styled customization tools cleanly below the initial portrait viewport (reachable via D-pad Down).
        LinearLayout tools = new LinearLayout(this);
        tools.setOrientation(LinearLayout.HORIZONTAL);
        tools.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        tools.setPadding(dp(8), 0, dp(8), 0);
        LinearLayout.LayoutParams toolsParams = new LinearLayout.LayoutParams(-1, dp(40));
        toolsParams.topMargin = dp(8);
        toolsParams.bottomMargin = dp(8);
        panel.addView(tools, toolsParams);

        View customize = makeOemToolPill("settings", getString(R.string.launcher_customize_quick),
                qs, a, false, new View.OnClickListener() {
            @Override public void onClick(View v) { showQuickSettingsEditor(false); }
        });
        customize.setTag("qs:tool-customize");
        tools.addView(customize, new LinearLayout.LayoutParams(0, -1, 1f));

        View themeSettings = makeOemToolPill("palette", getString(R.string.launcher_theme_settings),
                qs, a, true, new View.OnClickListener() {
            @Override public void onClick(View v) { showThemeEditor(); }
        });
        themeSettings.setTag("qs:tool-theme");
        LinearLayout.LayoutParams themeParams = new LinearLayout.LayoutParams(0, -1, 1f);
        themeParams.leftMargin = dp(7);
        tools.addView(themeSettings, themeParams);

        updateClockAndBattery();
        updateQuickStates();
        if (focusFirst) {
            View firstFocusable = findFirstFocusable(themedQuickSettings);
            if (firstFocusable != null) firstFocusable.requestFocus();
            else pageToggle.requestFocus();
        } else if (savedFocusTag != null) {
            View restored = findViewByTagRecursive(panel, savedFocusTag);
            if (restored != null && restored.isFocusable()) {
                restored.requestFocus();
            } else {
                View firstFocusable = findFirstFocusable(themedQuickSettings);
                if (firstFocusable != null) firstFocusable.requestFocus();
            }
            if (savedScrollY > 0) {
                scroll.post(new Runnable() {
                    @Override public void run() { scroll.scrollTo(0, savedScrollY); }
                });
            }
        }
        if (shouldAnimate) animateQuickShadeOpen(scroll);
    }

    private void showNotificationPage(LinearLayout panel, ThemeManager.Appearance a) {
        final boolean classic = !ThemeManager.isModernUiEnabled(this);
        final QinsuiQuickSettingsManager.OemPalette qs =
                QinsuiQuickSettingsManager.OemPalette.forContext(this, a.id);
        final boolean nothing = !classic && ThemeManager.APPEARANCE_NOTHING.equals(a.id);
        final boolean pixel = !classic && ThemeManager.APPEARANCE_PIXEL.equals(a.id);
        final boolean galaxy = !classic && !nothing && !pixel;
        float cardCorner = classic ? 10f : (nothing ? 20f : (pixel ? 24f : 22f));

        boolean enabled = NotificationBridgeService.isAccessEnabled(this);
        if (!enabled) {
            LinearLayout permCard = new LinearLayout(this);
            permCard.setOrientation(LinearLayout.VERTICAL);
            permCard.setPadding(dp(12), dp(12), dp(12), dp(12));
            GradientDrawable permBg = new GradientDrawable();
            permBg.setShape(GradientDrawable.RECTANGLE);
            permBg.setColor(classic ? 0xFF1A1A1D : qs.card);
            permBg.setCornerRadius(dp(cardCorner));
            permBg.setStroke(dp(1), classic ? 0xFF33353A : (nothing ? 0xFF2B2B30 : qs.border));
            permCard.setBackgroundDrawable(permBg);

            TextView permTitle = new TextView(this);
            permTitle.setText(nothing ? "NOTIFICATIONS · ACCESS" : getString(R.string.launcher_notifications_tab));
            permTitle.setTextColor(nothing ? 0xFFD71921 : qs.accent);
            permTitle.setTextSize(nothing ? 10 : 12);
            permTitle.setTypeface(nothing ? Typeface.MONOSPACE : Typeface.SANS_SERIF, Typeface.BOLD);
            permCard.addView(permTitle);

            TextView explanation = new TextView(this);
            explanation.setText(R.string.launcher_notification_access_explanation);
            explanation.setTextColor(qs.muted);
            explanation.setTextSize(10);
            explanation.setPadding(0, dp(6), 0, dp(10));
            permCard.addView(explanation);

            Button access = new Button(this);
            access.setText(nothing
                    ? getString(R.string.launcher_enable_notification_access).toUpperCase(Locale.US)
                    : getString(R.string.launcher_enable_notification_access));
            access.setTextColor(nothing ? 0xFFFFFFFF : qs.textOnActive);
            access.setTextSize(10);
            access.setTypeface(nothing ? Typeface.MONOSPACE : Typeface.SANS_SERIF, Typeface.BOLD);
            access.setFocusable(true);
            access.setFocusableInTouchMode(false);
            styleSurface(access, nothing ? 0xFFD71921 : qs.tileActive,
                    nothing ? 0xFFD71921 : qs.tileActive, qs.focus, nothing ? 16f : 20f);
            permCard.addView(access, new LinearLayout.LayoutParams(-1, dp(38)));
            access.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { openNotificationAccessSettings(); }
            });
            LinearLayout.LayoutParams pcLp = new LinearLayout.LayoutParams(-1, -2);
            pcLp.setMargins(dp(8), dp(8), dp(8), dp(8));
            panel.addView(permCard, pcLp);
            return;
        }

        List<NotificationBridgeService.NotificationItem> items = NotificationBridgeService.snapshot();

        // OEM-specific Notifications section header
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(dp(10), dp(6), dp(10), dp(6));

        TextView headerTitle = new TextView(this);
        headerTitle.setText(nothing
                ? "NOTIFICATIONS"
                : getString(R.string.launcher_notifications_tab));
        headerTitle.setTextColor(qs.text);
        headerTitle.setTextSize(nothing ? 11 : (galaxy ? 14 : 13));
        headerTitle.setTypeface(nothing ? Typeface.MONOSPACE : Typeface.SANS_SERIF, Typeface.BOLD);
        header.addView(headerTitle, new LinearLayout.LayoutParams(0, -2, 1f));

        TextView countBadge = new TextView(this);
        countBadge.setText(String.valueOf(items.size()));
        countBadge.setTextSize(10);
        countBadge.setGravity(Gravity.CENTER);
        countBadge.setPadding(dp(8), dp(2), dp(8), dp(2));
        countBadge.setTypeface(nothing ? Typeface.MONOSPACE : Typeface.SANS_SERIF, Typeface.BOLD);
        countBadge.setTextColor(items.isEmpty() ? qs.muted : (nothing ? 0xFFFFFFFF : qs.textOnActive));
        GradientDrawable countBg = new GradientDrawable();
        countBg.setShape(GradientDrawable.RECTANGLE);
        countBg.setCornerRadius(dp(12));
        countBg.setColor(items.isEmpty() ? qs.tileInactive : (nothing ? 0xFFD71921 : qs.tileActive));
        countBadge.setBackgroundDrawable(countBg);
        header.addView(countBadge, new LinearLayout.LayoutParams(-2, -2));
        panel.addView(header, new LinearLayout.LayoutParams(-1, -2));

        if (items.isEmpty()) {
            LinearLayout emptyCard = new LinearLayout(this);
            emptyCard.setOrientation(LinearLayout.VERTICAL);
            emptyCard.setGravity(Gravity.CENTER);
            emptyCard.setPadding(dp(14), dp(18), dp(14), dp(18));
            GradientDrawable emptyBg = new GradientDrawable();
            emptyBg.setShape(GradientDrawable.RECTANGLE);
            emptyBg.setColor(classic ? 0xFF1A1A1D : qs.card);
            emptyBg.setCornerRadius(dp(cardCorner));
            emptyBg.setStroke(dp(1), classic ? 0xFF33353A : (nothing ? 0xFF28292E : qs.border));
            emptyCard.setBackgroundDrawable(emptyBg);

            if (nothing) {
                // Iconic Nothing OS 5 muted circular badge strip in empty state
                LinearLayout strip = new LinearLayout(this);
                strip.setOrientation(LinearLayout.HORIZONTAL);
                strip.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
                strip.setGravity(Gravity.CENTER);
                String[] glyphs = new String[] {"notifications", "sound", "media", "location", "settings"};
                for (int i = 0; i < glyphs.length; i++) {
                    FrameLayout c = new FrameLayout(this);
                    GradientDrawable cBg = new GradientDrawable();
                    cBg.setShape(GradientDrawable.OVAL);
                    cBg.setColor(i < 2 ? 0x66D71921 : 0xFF232429);
                    c.setBackgroundDrawable(cBg);
                    QinsGlyphView g = new QinsGlyphView(this, glyphs[i], i < 2 ? 0xDDFFFFFF : 0x88DCDCE2);
                    g.setVisualStyle("nothing");
                    c.addView(g, new FrameLayout.LayoutParams(dp(17), dp(17), Gravity.CENTER));
                    LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(dp(32), dp(32));
                    if (i > 0) cp.leftMargin = dp(6);
                    strip.addView(c, cp);
                }
                LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(-1, -2);
                sp.bottomMargin = dp(10);
                emptyCard.addView(strip, sp);
            } else {
                FrameLayout bellCircle = new FrameLayout(this);
                GradientDrawable bBg = new GradientDrawable();
                bBg.setShape(GradientDrawable.OVAL);
                bBg.setColor(qs.tileInactive);
                bellCircle.setBackgroundDrawable(bBg);
                QinsGlyphView bell = new QinsGlyphView(this, "notifications", qs.accent);
                bell.setVisualStyle(a.id);
                bellCircle.addView(bell, new FrameLayout.LayoutParams(dp(22), dp(22), Gravity.CENTER));
                LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(dp(42), dp(42));
                bp.bottomMargin = dp(8);
                emptyCard.addView(bellCircle, bp);
            }

            TextView empty = new TextView(this);
            empty.setText(nothing ? "NO ACTIVE NOTIFICATIONS" : getString(R.string.launcher_no_active_notifications));
            empty.setTextColor(qs.muted);
            empty.setGravity(Gravity.CENTER);
            empty.setTextSize(nothing ? 10 : 12);
            if (nothing) empty.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
            emptyCard.addView(empty, new LinearLayout.LayoutParams(-1, -2));

            LinearLayout.LayoutParams ecLp = new LinearLayout.LayoutParams(-1, -2);
            ecLp.setMargins(dp(8), dp(4), dp(8), dp(8));
            panel.addView(emptyCard, ecLp);
            return;
        }

        // One UI 9 groups notifications inside a sleek outer translucent/card surface.
        LinearLayout listHost = panel;
        if (galaxy) {
            LinearLayout oneUiGroup = new LinearLayout(this);
            oneUiGroup.setOrientation(LinearLayout.VERTICAL);
            oneUiGroup.setPadding(dp(6), dp(6), dp(6), dp(6));
            GradientDrawable gBg = new GradientDrawable();
            gBg.setShape(GradientDrawable.RECTANGLE);
            gBg.setColor(qs.card);
            gBg.setCornerRadius(dp(26));
            if (!qs.dark) gBg.setStroke(dp(1), qs.border);
            oneUiGroup.setBackgroundDrawable(gBg);
            LinearLayout.LayoutParams glp = new LinearLayout.LayoutParams(-1, -2);
            glp.setMargins(dp(6), dp(2), dp(6), dp(8));
            panel.addView(oneUiGroup, glp);
            listHost = oneUiGroup;
        }

        for (int idx = 0; idx < items.size(); idx++) {
            final NotificationBridgeService.NotificationItem item = items.get(idx);
            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.HORIZONTAL);
            card.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
            card.setGravity(Gravity.CENTER_VERTICAL);
            card.setPadding(dp(10), dp(8), dp(10), dp(8));
            card.setFocusable(true);
            card.setFocusableInTouchMode(false);
            card.setClickable(true);

            int itemFill = classic ? 0xFF1A1A1D
                    : (galaxy ? (qs.dark ? 0xFF1C2029 : 0xFFF4F7FC)
                    : (pixel ? (qs.dark ? qs.tileInactive : qs.card) : 0xFF141416));
            int itemBorder = classic ? 0xFF33353A
                    : (nothing ? 0xFF28292E : (galaxy ? 0x00000000 : (qs.dark ? 0x00000000 : qs.border)));
            styleSurface(card, itemFill, itemBorder, qs.focus, cardCorner);

            // OEM circular app icon badge on the left
            FrameLayout badge = new FrameLayout(this);
            GradientDrawable badgeBg = new GradientDrawable();
            badgeBg.setShape(GradientDrawable.OVAL);
            int badgeCol = nothing
                    ? (idx < 2 ? 0xFFD71921 : 0xFF26272C)
                    : (pixel ? (qs.dark ? 0xFF2A3B30 : 0xFFDDF0E2) : qs.tileInactive);
            badgeBg.setColor(badgeCol);
            badge.setBackgroundDrawable(badgeBg);

            ImageView appIcon = new ImageView(this);
            try {
                appIcon.setImageDrawable(getPackageManager().getApplicationIcon(item.packageName));
            } catch (Exception ignored) {
                appIcon.setImageResource(android.R.drawable.sym_def_app_icon);
            }
            appIcon.setScaleType(ImageView.ScaleType.FIT_CENTER);
            badge.addView(appIcon, new FrameLayout.LayoutParams(dp(22), dp(22), Gravity.CENTER));
            LinearLayout.LayoutParams bLp = new LinearLayout.LayoutParams(dp(36), dp(36));
            bLp.rightMargin = dp(9);
            card.addView(badge, bLp);

            LinearLayout bodyCol = new LinearLayout(this);
            bodyCol.setOrientation(LinearLayout.VERTICAL);

            LinearLayout metaRow = new LinearLayout(this);
            metaRow.setOrientation(LinearLayout.HORIZONTAL);
            metaRow.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
            metaRow.setGravity(Gravity.CENTER_VERTICAL);

            TextView app = new TextView(this);
            String appLbl = notificationAppLabel(item.packageName);
            app.setText(nothing ? appLbl.toUpperCase(Locale.US) : appLbl);
            app.setTextColor(nothing ? (idx < 2 ? 0xFFFF5A5F : qs.muted) : qs.accent);
            app.setTextSize(9);
            app.setSingleLine(true);
            app.setEllipsize(android.text.TextUtils.TruncateAt.END);
            app.setTypeface(nothing ? Typeface.MONOSPACE : Typeface.SANS_SERIF, Typeface.BOLD);
            metaRow.addView(app, new LinearLayout.LayoutParams(0, -2, 1f));

            TextView when = new TextView(this);
            when.setText(new SimpleDateFormat("HH:mm", Locale.getDefault()).format(new Date(item.postedAt)));
            when.setTextColor(qs.muted);
            when.setTextSize(9);
            if (nothing) when.setTypeface(Typeface.MONOSPACE);
            metaRow.addView(when, new LinearLayout.LayoutParams(-2, -2));
            bodyCol.addView(metaRow, new LinearLayout.LayoutParams(-1, -2));

            TextView title = new TextView(this);
            title.setText(item.title);
            title.setTextColor(qs.text);
            title.setTextSize(nothing ? 11 : 12);
            title.setTypeface(nothing ? Typeface.MONOSPACE : Typeface.SANS_SERIF, Typeface.BOLD);
            title.setMaxLines(2);
            title.setEllipsize(android.text.TextUtils.TruncateAt.END);
            bodyCol.addView(title);

            if (item.text != null && item.text.length() > 0) {
                TextView body = new TextView(this);
                body.setText(item.text);
                body.setTextColor(qs.muted);
                body.setTextSize(10);
                body.setMaxLines(2);
                body.setEllipsize(android.text.TextUtils.TruncateAt.END);
                bodyCol.addView(body);
            }

            card.addView(bodyCol, new LinearLayout.LayoutParams(0, -2, 1f));

            LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(-1, -2);
            cardParams.topMargin = dp(galaxy ? (idx == 0 ? 0 : 5) : 6);
            cardParams.leftMargin = dp(galaxy ? 0 : 7);
            cardParams.rightMargin = dp(galaxy ? 0 : 7);
            listHost.addView(card, cardParams);
            card.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    Runnable open = new Runnable() {
                        @Override public void run() {
                            try {
                                Intent launch = getPackageManager().getLaunchIntentForPackage(item.packageName);
                                if (launch != null) startActivity(launch);
                            } catch (RuntimeException ignored) { }
                        }
                    };
                    if (pixel) animatePixelTileBounce(v, open);
                    else open.run();
                }
            });
        }
    }

    private String notificationAppLabel(String packageName) {
        try {
            android.content.pm.ApplicationInfo info = getPackageManager().getApplicationInfo(packageName, 0);
            return getPackageManager().getApplicationLabel(info).toString();
        } catch (Exception ignored) { return packageName; }
    }

    private int quickSurfaceColor(ThemeManager.Appearance a, int color) {
        return ThemeManager.APPEARANCE_PIXEL.equals(a.id) ? ((color & 0x00FFFFFF) | 0xD8000000) : color;
    }

    private View quickTile(String symbol, String label, ThemeManager.Appearance a) {
        final boolean galaxy = ThemeManager.APPEARANCE_GALAXY.equals(a.id);
        final boolean pixel = ThemeManager.APPEARANCE_PIXEL.equals(a.id);
        final boolean nothing = ThemeManager.APPEARANCE_NOTHING.equals(a.id);
        LinearLayout tile = new LinearLayout(this);
        boolean stackedTile = galaxy || nothing;
        tile.setOrientation(stackedTile ? LinearLayout.VERTICAL : LinearLayout.HORIZONTAL);
        tile.setGravity(stackedTile ? Gravity.CENTER : Gravity.CENTER_VERTICAL);
        tile.setPadding(dp(galaxy ? 2 : (nothing ? 4 : 10)),
                dp(galaxy ? 3 : (nothing ? 5 : 6)),
                dp(galaxy ? 2 : (nothing ? 4 : 10)),
                dp(galaxy ? 3 : (nothing ? 5 : 6)));

        FrameLayout iconWrap = new FrameLayout(this);
        if (galaxy) {
            GradientDrawable iconShape = new GradientDrawable();
            iconShape.setShape(GradientDrawable.OVAL);
            iconShape.setColor(quickSurfaceColor(a, a.tile));
            iconShape.setStroke(dp(1), a.border);
            iconWrap.setBackgroundDrawable(iconShape);
            iconWrap.setTag("quick-icon-shape");
        } else {
            // Pixel and Nothing use the tile surface as the icon's only container.
            // Avoid nesting an extra "bubble" behind the glyph.
            iconWrap.setBackgroundColor(0x00000000);
        }
        QinsGlyphView icon = new QinsGlyphView(this, symbol, a.accent);
        icon.setVisualStyle(a.id);
        icon.setTag("quick-glyph");
        int iconSize = galaxy ? 32 : (pixel ? 29 : 26);
        iconWrap.addView(icon, new FrameLayout.LayoutParams(dp(iconSize), dp(iconSize), Gravity.CENTER));
        LinearLayout.LayoutParams iconParams = new LinearLayout.LayoutParams(
                dp(galaxy ? 44 : (nothing ? 30 : 32)),
                dp(galaxy ? 44 : (nothing ? 30 : 32)));
        if (!galaxy && !nothing) iconParams.rightMargin = dp(9);
        tile.addView(iconWrap, iconParams);

        LinearLayout labels = new LinearLayout(this);
        labels.setOrientation(LinearLayout.VERTICAL);
        labels.setGravity(stackedTile ? Gravity.CENTER : Gravity.CENTER_VERTICAL);
        if (stackedTile) labels.setPadding(0, dp(nothing ? 2 : 2), 0, 0);
        TextView name = new TextView(this);
        name.setText(nothing ? label.toUpperCase(Locale.US) : label);
        name.setTextColor(a.text);
        name.setTextSize(galaxy ? 9 : (pixel ? 12 : 9));
        name.setSingleLine(true);
        name.setGravity(stackedTile ? Gravity.CENTER : Gravity.LEFT);
        labels.addView(name);
        TextView state = new TextView(this);
        state.setTextColor(a.muted);
        state.setTextSize(galaxy ? 8 : (pixel ? 10 : 8));
        state.setSingleLine(true);
        state.setGravity(stackedTile ? Gravity.CENTER : Gravity.LEFT);
        labels.addView(state);
        tile.addView(labels, new LinearLayout.LayoutParams(stackedTile ? -1 : 0, -2,
                stackedTile ? 0 : 1));

        tile.setFocusable(true);
        tile.setFocusableInTouchMode(false);
        tile.setClickable(true);
        if (galaxy) {
            // One UI keeps compact shortcuts as floating circular icon controls;
            // Wi-Fi and Bluetooth remain the dedicated wide focus cards above.
            styleSurface(tile, 0x00000000, 0x00000000, a.focus, a.tileCornerDp);
            state.setVisibility(View.GONE);
        } else if (pixel) {
            // Material 3 Expressive uses pill-shaped inactive tiles; the active
            // state morphs to a tighter rounded rectangle in updateQuickTileVisual.
            styleSurface(tile, a.tile, a.border, a.focus, 36f);
        } else {
            // Nothing uses a compact 3-column icon grid, with no extra icon badge.
            styleSurface(tile, 0xD8242729, 0xB03A3D3F, a.accent, a.tileCornerDp);
            name.setTextColor(0xFFF2F2EF);
            state.setTextColor(0xFF9B9E9F);
        }
        registerQuickTile(symbol, tile, state);
        return tile;
    }

    private boolean isDownloadedApp(ResolveInfo info) {
        try { return info != null && info.activityInfo != null && info.activityInfo.applicationInfo != null &&
                (info.activityInfo.applicationInfo.flags & ApplicationInfo.FLAG_SYSTEM) == 0; }
        catch (RuntimeException ignored) { return false; }
    }

    private void showClockPositionPicker() {
        final String[] choices = new String[] {"Clock display · Large / top row", "Vertical position", "Clock side (left / right)", "Date location", "Battery percentage location"};
        new android.app.AlertDialog.Builder(this).setTitle(R.string.launcher_clock_position)
                .setItems(choices, new android.content.DialogInterface.OnClickListener() {
                    @Override public void onClick(android.content.DialogInterface dialog, int which) {
                        if (which == 0) showClockDisplayPicker();
                        else if (which == 1) showClockVerticalPositionPicker();
                        else if (which == 2) showClockAlignmentPicker();
                        else if (which == 3) showClockDatePositionPicker();
                        else showClockBatteryPositionPicker();
                    }
                }).setNegativeButton(android.R.string.cancel, null).show();
    }

    private void showClockDisplayPicker() {
        final SharedPreferences prefs = getSharedPreferences("qins_clock", MODE_PRIVATE);
        final String[] choices = new String[] {"Large clock on Home", "Remove large clock · keep time in top row"};
        int selected = prefs.getBoolean("clock_compact_top", false) ? 1 : 0;
        new android.app.AlertDialog.Builder(this).setTitle("Clock display")
                .setSingleChoiceItems(choices, selected, new android.content.DialogInterface.OnClickListener() {
                    @Override public void onClick(android.content.DialogInterface dialog, int which) {
                        prefs.edit().putBoolean("clock_compact_top", which == 1).commit();
                        dialog.dismiss();
                        showHome(false);
                    }
                }).setNegativeButton(android.R.string.cancel, null).show();
    }

    private void showClockVerticalPositionPicker() {
        final String[] positions = new String[] {getString(R.string.launcher_clock_top), getString(R.string.launcher_clock_center), getString(R.string.launcher_clock_bottom)};
        final android.content.SharedPreferences prefs = getSharedPreferences("qins_clock", MODE_PRIVATE);
        int selected = Math.max(0, Math.min(2, prefs.getInt("clock_position", 0)));
        new android.app.AlertDialog.Builder(this).setTitle("Clock vertical position")
                .setSingleChoiceItems(positions, selected, new android.content.DialogInterface.OnClickListener() {
                    @Override public void onClick(android.content.DialogInterface dialog, int which) { prefs.edit().putInt("clock_position", which).commit(); dialog.dismiss(); showHome(false); }
                }).setNegativeButton(android.R.string.cancel, null).show();
    }

    private void showClockDatePositionPicker() {
        final String[] positions = new String[] {"Below the clock", "Above the clock", "Hide date"};
        final android.content.SharedPreferences prefs = getSharedPreferences("qins_clock", MODE_PRIVATE);
        int selected = Math.max(0, Math.min(2, prefs.getInt("date_position", 0)));
        new android.app.AlertDialog.Builder(this).setTitle("Date location")
                .setSingleChoiceItems(positions, selected, new android.content.DialogInterface.OnClickListener() {
                    @Override public void onClick(android.content.DialogInterface dialog, int which) { prefs.edit().putInt("date_position", which).commit(); dialog.dismiss(); showHome(false); }
                }).setNegativeButton(android.R.string.cancel, null).show();
    }

    private void showClockBatteryPositionPicker() {
        final String[] positions = new String[] {"Right of clock", "Left of clock", "Below clock and date"};
        final android.content.SharedPreferences prefs = getSharedPreferences("qins_clock", MODE_PRIVATE);
        int selected = Math.max(0, Math.min(2, prefs.getInt("battery_position", 0)));
        new android.app.AlertDialog.Builder(this).setTitle("Battery percentage location")
                .setSingleChoiceItems(positions, selected, new android.content.DialogInterface.OnClickListener() {
                    @Override public void onClick(android.content.DialogInterface dialog, int which) { prefs.edit().putInt("battery_position", which).commit(); dialog.dismiss(); showHome(false); }
                }).setNegativeButton(android.R.string.cancel, null).show();
    }

    private void showClockAlignmentPicker() {
        final android.content.SharedPreferences prefs = getSharedPreferences("qins_clock", MODE_PRIVATE);
        int selected = Math.max(0, Math.min(1, prefs.getInt("clock_alignment", 0)));
        final String[] options = new String[] {"Left", "Right"};
        new android.app.AlertDialog.Builder(this).setTitle("Clock alignment")
                .setSingleChoiceItems(options, selected, new android.content.DialogInterface.OnClickListener() {
                    @Override public void onClick(android.content.DialogInterface dialog, int which) {
                        prefs.edit().putInt("clock_alignment", which).commit();
                        dialog.dismiss();
                        showHome(false);
                    }
                }).setNegativeButton(android.R.string.cancel, null).show();
    }

    private interface NothingSliderChangeListener {
        void onProgressChanged(int progress, boolean fromUser);
        void onStartTrackingTouch();
        void onStopTrackingTouch();
    }

    /**
     * API-19-safe vertical pill slider. It draws its own track instead of rotating
     * a horizontal framework SeekBar, so measurement, touch and D-pad axes agree.
     */
    private final class NothingPillSlider extends View {
        private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint focusPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private int max = 100;
        private int progress = 50;
        private boolean tracking;
        private NothingSliderChangeListener listener;

        NothingPillSlider(Context context, int max, int progress) {
            super(context);
            this.max = Math.max(1, max);
            this.progress = Math.max(0, Math.min(this.max, progress));
            setFocusable(true);
            setFocusableInTouchMode(false);
            setClickable(true);
            setLayerType(View.LAYER_TYPE_SOFTWARE, null);
            trackPaint.setColor(0xFF3A3D3F);
            fillPaint.setColor(0xFFF1F1EF);
            focusPaint.setColor(0xFFD71921);
            focusPaint.setStyle(Paint.Style.STROKE);
            focusPaint.setStrokeWidth(dp(1.5f));
            updateDescription();
        }

        void setOnNothingSliderChangeListener(NothingSliderChangeListener value) {
            listener = value;
        }

        int getProgressValue() { return progress; }

        void setProgressValue(int value) {
            progress = Math.max(0, Math.min(max, value));
            invalidate();
            updateDescription();
        }

        private void updateDescription() {
            int percent = Math.round(progress * 100f / Math.max(1, max));
            setContentDescription(percent + "%");
        }

        private void changeProgress(int value, boolean fromUser) {
            int bounded = Math.max(0, Math.min(max, value));
            if (bounded == progress) return;
            progress = bounded;
            invalidate();
            updateDescription();
            if (listener != null) listener.onProgressChanged(progress, fromUser);
        }

        private int stepSize() {
            return max > 100 ? Math.max(1, max / 32) : 1;
        }

        @Override protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
            int desiredWidth = dp(46);
            int desiredHeight = dp(150);
            int width = resolveSize(desiredWidth, widthMeasureSpec);
            int height = resolveSize(desiredHeight, heightMeasureSpec);
            setMeasuredDimension(width, height);
        }

        @Override protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float width = getWidth();
            float height = getHeight();
            if (width <= 0 || height <= dp(12)) return;

            float railWidth = Math.min(dp(30), Math.max(dp(22), width - dp(12)));
            float left = (width - railWidth) / 2f;
            float right = left + railWidth;
            float top = dp(5);
            float bottom = height - dp(5);
            float radius = railWidth / 2f;
            android.graphics.RectF rail = new android.graphics.RectF(left, top, right, bottom);
            canvas.drawRoundRect(rail, radius, radius, trackPaint);

            float fraction = progress / (float) Math.max(1, max);
            float fillTop = bottom - ((bottom - top) * fraction);
            if (fillTop < bottom) {
                android.graphics.RectF fill = new android.graphics.RectF(left, fillTop, right, bottom);
                float fillRadius = Math.min(radius, Math.max(dp(2), (bottom - fillTop) / 2f));
                canvas.drawRoundRect(fill, fillRadius, fillRadius, fillPaint);
            }

            if (hasFocus()) {
                android.graphics.RectF focus = new android.graphics.RectF(
                        left - dp(3), top - dp(3), right + dp(3), bottom + dp(3));
                canvas.drawRoundRect(focus, radius + dp(3), radius + dp(3), focusPaint);
            }
        }

        private void updateFromTouch(float y) {
            float top = dp(5);
            float bottom = getHeight() - dp(5);
            float usable = Math.max(1f, bottom - top);
            float fraction = Math.max(0f, Math.min(1f, (bottom - y) / usable));
            changeProgress(Math.round(fraction * max), true);
        }

        @Override public boolean onTouchEvent(android.view.MotionEvent event) {
            if (!isEnabled()) return false;
            switch (event.getAction()) {
                case android.view.MotionEvent.ACTION_DOWN:
                    requestFocus();
                    android.view.ViewParent parent = getParent();
                    if (parent != null) parent.requestDisallowInterceptTouchEvent(true);
                    tracking = true;
                    setPressed(true);
                    if (listener != null) listener.onStartTrackingTouch();
                    updateFromTouch(event.getY());
                    return true;
                case android.view.MotionEvent.ACTION_MOVE:
                    if (tracking) updateFromTouch(event.getY());
                    return true;
                case android.view.MotionEvent.ACTION_UP:
                    if (tracking) updateFromTouch(event.getY());
                    tracking = false;
                    setPressed(false);
                    if (listener != null) listener.onStopTrackingTouch();
                    android.view.ViewParent upParent = getParent();
                    if (upParent != null) upParent.requestDisallowInterceptTouchEvent(false);
                    performClick();
                    return true;
                case android.view.MotionEvent.ACTION_CANCEL:
                    tracking = false;
                    setPressed(false);
                    if (listener != null) listener.onStopTrackingTouch();
                    android.view.ViewParent cancelParent = getParent();
                    if (cancelParent != null) cancelParent.requestDisallowInterceptTouchEvent(false);
                    return true;
                default:
                    return true;
            }
        }

        @Override public boolean performClick() {
            super.performClick();
            return true;
        }

        @Override public boolean onKeyDown(int keyCode, KeyEvent event) {
            if (keyCode == KeyEvent.KEYCODE_DPAD_UP) {
                changeProgress(progress + stepSize(), true);
                return true;
            }
            if (keyCode == KeyEvent.KEYCODE_DPAD_DOWN) {
                changeProgress(progress - stepSize(), true);
                return true;
            }
            if (keyCode == KeyEvent.KEYCODE_DPAD_LEFT || keyCode == KeyEvent.KEYCODE_DPAD_RIGHT) {
                View next = focusSearch(keyCode == KeyEvent.KEYCODE_DPAD_LEFT
                        ? View.FOCUS_LEFT : View.FOCUS_RIGHT);
                if (next != null) { next.requestFocus(); return true; }
            }
            return super.onKeyDown(keyCode, event);
        }

        @Override protected void onFocusChanged(boolean focused, int direction,
                                                android.graphics.Rect previouslyFocusedRect) {
            super.onFocusChanged(focused, direction, previouslyFocusedRect);
            invalidate();
        }
    }

    private int blendBrightnessColor(int from, int to, float amount) {
        float t = Math.max(0f, Math.min(1f, amount));
        int alpha = Math.round(((from >>> 24) & 255) * (1f - t) + ((to >>> 24) & 255) * t);
        int red = Math.round(((from >>> 16) & 255) * (1f - t) + ((to >>> 16) & 255) * t);
        int green = Math.round(((from >>> 8) & 255) * (1f - t) + ((to >>> 8) & 255) * t);
        int blue = Math.round((from & 255) * (1f - t) + (to & 255) * t);
        return (alpha << 24) | (red << 16) | (green << 8) | blue;
    }

    private void updateBrightnessCard(View card, ThemeManager.Appearance a, int value, int max) {
        card.setLayerType(View.LAYER_TYPE_SOFTWARE, null);
        float level = max <= 0 ? 0f : Math.max(0f, Math.min(1f, value / (float) max));
        int fillColor = (ThemeManager.APPEARANCE_NOTHING.equals(a.id) || ThemeManager.APPEARANCE_PIXEL.equals(a.id)) ? a.accent : a.tileActive;
        float radius = ThemeManager.APPEARANCE_NOTHING.equals(a.id) ? 10f :
                a.sliderCornerDp;
        int baseSurface = ThemeManager.APPEARANCE_NOTHING.equals(a.id) ? 0xFF25282A : quickSurfaceColor(a, a.surfaceAlt);
        Drawable current = card.getBackground();
        boolean horizontal = true;
        QuickLevelFillDrawable background = current instanceof QuickLevelFillDrawable
                ? (QuickLevelFillDrawable) current
                : new QuickLevelFillDrawable(radius, baseSurface, fillColor, a.border, a.accent, level, horizontal);
        background.setLevelValue(level);
        background.setFocused(card.hasFocus());
        if (current != background) card.setBackgroundDrawable(background);
    }

    private void attachBrightnessFocus(final View card, View focusTarget) {
        focusTarget.setOnFocusChangeListener(new View.OnFocusChangeListener() {
            @Override public void onFocusChange(View view, boolean focused) {
                Drawable bg = card.getBackground();
                if (bg instanceof QuickLevelFillDrawable) ((QuickLevelFillDrawable) bg).setFocused(focused);
            }
        });
    }

    private void styleLevelSeekBar(SeekBar seek, ThemeManager.Appearance a) {
        // The card itself carries the live fill. Keep the native track transparent,
        // but retain an OEM-shaped handle: Samsung uses a round thumb, Pixel a
        // larger Material handle.
        GradientDrawable emptyTrack = new GradientDrawable();
        emptyTrack.setColor(0x00000000);
        GradientDrawable emptyProgress = new GradientDrawable();
        emptyProgress.setColor(0x00000000);
        LayerDrawable layers = new LayerDrawable(new Drawable[] {emptyTrack,
                new ClipDrawable(emptyProgress, Gravity.LEFT, ClipDrawable.HORIZONTAL)});
        layers.setId(0, android.R.id.background);
        layers.setId(1, android.R.id.progress);
        seek.setProgressDrawable(layers);
        if (ThemeManager.APPEARANCE_PIXEL.equals(a.id)) {
            GradientDrawable thumb = new GradientDrawable();
            thumb.setShape(GradientDrawable.RECTANGLE);
            thumb.setCornerRadius(dp(6));
            thumb.setColor(a.accent);
            thumb.setSize(dp(26), dp(10));
            seek.setThumb(thumb);
        } else {
            GradientDrawable hiddenThumb = new GradientDrawable();
            hiddenThumb.setColor(0x00000000);
            hiddenThumb.setSize(dp(1), dp(1));
            seek.setThumb(hiddenThumb);
        }
        seek.setPadding(0, 0, 0, 0);
        seek.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
    }

    private NothingPillSlider addNothingVerticalSliderCard(LinearLayout row, String label,
                                                               int value, int max,
                                                               final boolean brightness) {
        LinearLayout column = new LinearLayout(this);
        column.setOrientation(LinearLayout.VERTICAL);
        column.setGravity(Gravity.CENTER_HORIZONTAL);
        column.setPadding(dp(1), dp(2), dp(1), dp(2));
        column.setBackgroundColor(0x00000000);

        final NothingPillSlider slider = new NothingPillSlider(this, max, value);
        slider.setContentDescription(brightness ? "Screen brightness" : "Media volume");
        LinearLayout.LayoutParams sliderParams = new LinearLayout.LayoutParams(dp(44), 0, 1f);
        sliderParams.gravity = Gravity.CENTER_HORIZONTAL;
        column.addView(slider, sliderParams);

        LinearLayout footer = new LinearLayout(this);
        footer.setOrientation(LinearLayout.HORIZONTAL);
        footer.setGravity(Gravity.CENTER);
        FrameLayout iconBubble = new FrameLayout(this);
        GradientDrawable bubble = new GradientDrawable();
        bubble.setShape(GradientDrawable.OVAL);
        bubble.setColor(0xFF292C2E);
        bubble.setStroke(dp(1), 0xFF45494B);
        iconBubble.setBackgroundDrawable(bubble);
        QinsGlyphView glyph = new QinsGlyphView(this,
                brightness ? "brightness" : "volume", 0xFFF1F1EF);
        glyph.setVisualStyle(ThemeManager.APPEARANCE_NOTHING);
        iconBubble.addView(glyph, new FrameLayout.LayoutParams(dp(14), dp(14), Gravity.CENTER));
        footer.addView(iconBubble, new LinearLayout.LayoutParams(dp(25), dp(25)));

        TextView title = new TextView(this);
        title.setText(brightness ? "BRIGHT" : "VOLUME");
        title.setTextColor(0xFFAEB1B2);
        title.setTextSize(7);
        title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        title.setSingleLine(true);
        LinearLayout.LayoutParams titleParams = new LinearLayout.LayoutParams(-2, -2);
        titleParams.leftMargin = dp(3);
        footer.addView(title, titleParams);
        LinearLayout.LayoutParams footerParams = new LinearLayout.LayoutParams(-1, dp(30));
        footerParams.topMargin = dp(3);
        column.addView(footer, footerParams);

        slider.setOnFocusChangeListener(new View.OnFocusChangeListener() {
            @Override public void onFocusChange(View view, boolean focused) {
                iconBubble.setBackgroundDrawable(new FocusSurfaceDrawable(
                        0xFF292C2E, focused ? 0xFFD71921 : 0xFF45494B,
                        0xFFD71921, 20f, focused));
                title.setTextColor(focused ? 0xFFF1F1EF : 0xFFAEB1B2);
            }
        });

        LinearLayout.LayoutParams columnParams = new LinearLayout.LayoutParams(0, -1, 1f);
        // Keep a visible 8dp inter-pill gap after both columns are laid out.
        columnParams.leftMargin = dp(4);
        columnParams.rightMargin = dp(4);
        row.addView(column, columnParams);
        slider.setId(View.generateViewId());
        return slider;
    }

    private void addNothingQuickGridAndSliders(LinearLayout panel, ThemeManager.Appearance a,
                                                String[] expandedKeys) {
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.HORIZONTAL);
        content.setGravity(Gravity.TOP);
        LinearLayout.LayoutParams contentParams = new LinearLayout.LayoutParams(-1, -2);
        contentParams.topMargin = dp(2);
        panel.addView(content, contentParams);

        LinearLayout tiles = new LinearLayout(this);
        tiles.setOrientation(LinearLayout.VERTICAL);
        content.addView(tiles, new LinearLayout.LayoutParams(0, -2, 1f));
        addQuickTileGrid(tiles, a, expandedKeys, 6);

        addNothingVerticalSliders(content, a);
        updateQuickStates();
    }

    private void addNothingVerticalSliders(LinearLayout parent, ThemeManager.Appearance a) {
        LinearLayout controls = new LinearLayout(this);
        controls.setOrientation(LinearLayout.HORIZONTAL);
        controls.setGravity(Gravity.CENTER_VERTICAL);
        controls.setPadding(0, 0, 0, 0);
        controls.setClipChildren(false);
        controls.setClipToPadding(false);
        controls.setBackgroundColor(0x00000000);

        int availableHeightDp = (int) (getResources().getDisplayMetrics().heightPixels /
                getResources().getDisplayMetrics().density);
        final int dockHeightDp = Math.max(156, Math.min(220, availableHeightDp - 125));

        AudioManager audio = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
        final int maxVolume = audio == null ? 15 :
                Math.max(1, audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC));
        final int currentVolume = audio == null ? 0 :
                audio.getStreamVolume(AudioManager.STREAM_MUSIC);

        NothingPillSlider brightnessSlider = addNothingVerticalSliderCard(
                controls, "BRIGHT", readBrightness(), 255, true);
        NothingPillSlider volumeSlider = addNothingVerticalSliderCard(
                controls, "VOLUME", currentVolume, maxVolume, false);

        brightnessSlider.setNextFocusRightId(volumeSlider.getId());
        volumeSlider.setNextFocusLeftId(brightnessSlider.getId());
        if (quickGridLastTile != null) {
            brightnessSlider.setNextFocusLeftId(quickGridLastTile.getId());
            quickGridLastTile.setNextFocusRightId(brightnessSlider.getId());
        }

        brightnessSlider.setOnNothingSliderChangeListener(new NothingSliderChangeListener() {
            @Override public void onProgressChanged(int progress, boolean fromUser) {
                if (fromUser) writeBrightness(Math.max(1, progress));
            }
            @Override public void onStartTrackingTouch() { }
            @Override public void onStopTrackingTouch() { }
        });
        volumeSlider.setOnNothingSliderChangeListener(new NothingSliderChangeListener() {
            @Override public void onProgressChanged(int progress, boolean fromUser) {
                if (fromUser) {
                    AudioManager manager = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
                    if (manager != null) quickSettingsController().setVolumePercent(Math.round(progress * 100f / Math.max(1, maxVolume)));
                }
            }
            @Override public void onStartTrackingTouch() { }
            @Override public void onStopTrackingTouch() { }
        });

        // Tiles and the paired vertical controls share the content width equally.
        // The two Nothing sliders therefore occupy approximately half the screen.
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, dp(dockHeightDp), 1f);
        params.leftMargin = dp(4);
        params.rightMargin = dp(2);
        params.topMargin = 0;
        params.bottomMargin = 0;
        parent.addView(controls, params);
    }

    private void addQuickMediaCard(LinearLayout panel, ThemeManager.Appearance a) {
        NotificationBridgeService.NotificationItem media = null;
        for (NotificationBridgeService.NotificationItem item : NotificationBridgeService.snapshot()) if (item.media) { media = item; break; }
        if (media == null) return;
        final NotificationBridgeService.NotificationItem item = media;
        LinearLayout card = new LinearLayout(this); card.setOrientation(LinearLayout.HORIZONTAL); card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(dp(10), dp(6), dp(8), dp(6));
        String mediaSize = getSharedPreferences(QUICK_PREFS, MODE_PRIVATE).getString("media_size", "2x1");
        card.setMinimumHeight(dp("2x2".equals(mediaSize) ? 108 : 62));
        if (ThemeManager.APPEARANCE_NOTHING.equals(a.id)) {
            styleSurface(card, 0xE61B1D1E, 0xC834383A, a.focus, 24f);
        } else {
            styleSurface(card, quickSurfaceColor(a, a.surface), a.border, a.focus, a.cardCornerDp);
        }
        if (item.artwork != null && !item.artwork.isRecycled()) {
            ImageView artwork = new ImageView(this);
            artwork.setImageBitmap(item.artwork);
            artwork.setScaleType(ImageView.ScaleType.CENTER_CROP);
            artwork.setBackgroundColor(0xFF303234);
            artwork.setContentDescription("Album artwork");
            LinearLayout.LayoutParams artParams = new LinearLayout.LayoutParams(dp(50), dp(50));
            artParams.rightMargin = dp(9);
            card.addView(artwork, artParams);
        }
        LinearLayout textBlock = new LinearLayout(this); textBlock.setOrientation(LinearLayout.VERTICAL);
        TextView title = new TextView(this); title.setText(item.title); title.setTextColor(a.text); title.setTextSize(12); title.setSingleLine(true); title.setEllipsize(android.text.TextUtils.TruncateAt.END); textBlock.addView(title);
        if (item.text != null && item.text.length() > 0) { TextView subtitle = new TextView(this); subtitle.setText(item.text); subtitle.setTextColor(a.muted); subtitle.setTextSize(9); subtitle.setSingleLine(true); subtitle.setEllipsize(android.text.TextUtils.TruncateAt.END); textBlock.addView(subtitle); }
        card.addView(textBlock, new LinearLayout.LayoutParams(0, -2, 1));
        boolean hasNotificationControls = false;
        if (item.actions != null && item.actionTitles != null) {
            for (int i = 0; i < item.actions.length; i++) {
                String label = item.actionTitles[i] == null ? "" : item.actionTitles[i];
                String normalized = label.toLowerCase(Locale.US);
                boolean transport = normalized.contains("play") || normalized.contains("pause") ||
                        normalized.contains("next") || normalized.contains("previous") || normalized.contains("skip") ||
                        normalized.contains("הפעל") || normalized.contains("השהה") || normalized.contains("הבא") || normalized.contains("הקודם");
                if (item.actions[i] == null || !transport) continue;
                hasNotificationControls = true;
                final int actionIndex = i;
                TextView action = new TextView(this);
                action.setText(label.length() > 0 ? label : (i == 0 ? "‹" : (i == 1 ? "Ⅱ / ▶" : "›")));
                action.setTextColor(a.accent); action.setTextSize(12); action.setGravity(Gravity.CENTER);
                action.setFocusable(true); action.setFocusableInTouchMode(false);
                styleSurface(action, 0x00000000, a.border, a.focus, 8f);
                card.addView(action, new LinearLayout.LayoutParams(dp(34), dp(36)));
                action.setOnClickListener(new View.OnClickListener() {
                    @Override public void onClick(View v) { NotificationBridgeService.sendAction(item, actionIndex); }
                });
            }
        }
        if (!hasNotificationControls) {
            final int[] mediaKeys = new int[] {KeyEvent.KEYCODE_MEDIA_PREVIOUS, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE, KeyEvent.KEYCODE_MEDIA_NEXT};
            final String[] mediaLabels = new String[] {"‹", "Ⅱ / ▶", "›"};
            for (int i = 0; i < mediaKeys.length; i++) {
                final int mediaKey = mediaKeys[i];
                TextView action = new TextView(this);
                action.setText(mediaLabels[i]); action.setTextColor(a.accent); action.setTextSize(15);
                action.setGravity(Gravity.CENTER); action.setFocusable(true); action.setFocusableInTouchMode(false);
                styleSurface(action, 0x00000000, a.border, a.focus, 8f);
                card.addView(action, new LinearLayout.LayoutParams(dp(34), dp(36)));
                action.setOnClickListener(new View.OnClickListener() {
                    @Override public void onClick(View v) { NotificationBridgeService.sendMediaKey(QinsLauncherActivity.this, mediaKey); }
                });
            }
        }
        card.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { try { Intent launch = getPackageManager().getLaunchIntentForPackage(item.packageName); if (launch != null) startActivity(launch); } catch (RuntimeException ignored) { } } });
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2); params.bottomMargin = dp(6); panel.addView(card, params);
    }

    private void addBrightnessSleepRow(LinearLayout panel, ThemeManager.Appearance a) {
        LinearLayout row = new LinearLayout(this); row.setOrientation(LinearLayout.HORIZONTAL); row.setGravity(Gravity.CENTER_VERTICAL);
        final LinearLayout brightness = new LinearLayout(this); brightness.setOrientation(LinearLayout.VERTICAL);
        brightness.setPadding(dp(10), dp(7), dp(10), dp(5));
        final int initialBrightness = readBrightness();
        updateBrightnessCard(brightness, a, initialBrightness, 255);
        TextView heading = new TextView(this); heading.setText(getString(R.string.launcher_brightness));
        heading.setTextColor(ThemeManager.APPEARANCE_GALAXY.equals(a.id) ? 0xFF111111 : a.text);
        if (ThemeManager.APPEARANCE_GALAXY.equals(a.id)) heading.setShadowLayer(dp(1), 0, 0, 0xFFFFFFFF);
        heading.setTextSize(13); brightness.addView(heading);
        SeekBar seek = new SeekBar(this); seek.setMax(255); seek.setProgress(Math.max(0, Math.min(255, initialBrightness)));
        seek.setFocusable(true); seek.setFocusableInTouchMode(false); seek.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        styleLevelSeekBar(seek, a);
        attachBrightnessFocus(brightness, seek);
        seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar bar, int value, boolean fromUser) {
                if (fromUser) writeBrightness(Math.max(1, value));
                updateBrightnessCard(brightness, a, value, 255);
            }
            @Override public void onStartTrackingTouch(SeekBar bar) { }
            @Override public void onStopTrackingTouch(SeekBar bar) { }
        });
        brightness.addView(seek, new LinearLayout.LayoutParams(-1, dp(34)));
        row.addView(brightness, new LinearLayout.LayoutParams(0, dp(66), 1));
        final TextView sleep = new TextView(this);
        sleep.setText(getString(R.string.launcher_sleep_mode) + (isSleepModeActive() ? "\nON" : "\nOFF"));
        sleep.setTextColor(a.text); sleep.setTextSize(12); sleep.setGravity(Gravity.CENTER); sleep.setFocusable(true); sleep.setFocusableInTouchMode(false);
        if (ThemeManager.APPEARANCE_GALAXY.equals(a.id)) {
            GradientDrawable sleepCircle = new GradientDrawable(); sleepCircle.setShape(GradientDrawable.OVAL);
            sleepCircle.setColor(isSleepModeActive() ? a.tileActive : a.tile); sleepCircle.setStroke(dp(1), a.border);
            sleep.setBackgroundDrawable(sleepCircle);
        } else styleSurface(sleep, quickSurfaceColor(a, isSleepModeActive() ? a.tileActive : a.tile), a.border, a.focus, a.tileCornerDp);
        LinearLayout.LayoutParams sleepParams = new LinearLayout.LayoutParams(dp(66), dp(66)); sleepParams.leftMargin = dp(7); row.addView(sleep, sleepParams);
        sleep.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { toggleSleepMode(); showQuickPanel(false); } });
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2); params.topMargin = dp(8); panel.addView(row, params);
    }

    /** Pixel-inspired vertical rail controls, sized for the physical-key display. */
    private final class PixelSliderGripDrawable extends Drawable {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final int color;
        PixelSliderGripDrawable(int color) { this.color = color; }
        @Override public void draw(Canvas canvas) {
            android.graphics.Rect b = getBounds();
            float cx = b.exactCenterX();
            float cy = b.exactCenterY();
            paint.setColor(color);
            paint.setStyle(Paint.Style.FILL);
            // Material 3 Expressive uses a slim upright grip that protrudes
            // equally above and below the horizontal rail.
            canvas.drawRoundRect(new android.graphics.RectF(
                    cx - dp(2), cy - dp(10), cx + dp(2), cy + dp(10)),
                    dp(2), dp(2), paint);
        }
        @Override public int getIntrinsicWidth() { return dp(10); }
        @Override public int getIntrinsicHeight() { return dp(24); }
        @Override public void setAlpha(int alpha) { paint.setAlpha(alpha); invalidateSelf(); }
        @Override public void setColorFilter(android.graphics.ColorFilter filter) {
            paint.setColorFilter(filter); invalidateSelf();
        }
        @Override public int getOpacity() { return android.graphics.PixelFormat.TRANSLUCENT; }
    }

    /** Pixel-inspired horizontal Material slider with a slim vertical grip. */
    private void addPixelVerticalSliderRow(LinearLayout panel, ThemeManager.Appearance a,
                                           final boolean brightnessMode) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(dp(12), dp(6), dp(12), dp(5));
        styleSurface(card, quickSurfaceColor(a, a.surfaceAlt), a.border, a.focus, a.sliderCornerDp);
        TextView title = new TextView(this);
        title.setText(brightnessMode ? getString(R.string.launcher_brightness) :
                getString(R.string.launcher_volume));
        title.setTextColor(a.text);
        title.setTextSize(11);
        card.addView(title, new LinearLayout.LayoutParams(-1, dp(18)));
        final AudioManager audio = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
        final int max = brightnessMode ? 255 : (audio == null ? 15 :
                Math.max(1, audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC)));
        final int current = brightnessMode ? readBrightness() :
                (audio == null ? 0 : audio.getStreamVolume(AudioManager.STREAM_MUSIC));
        final SeekBar seek = new SeekBar(this);
        seek.setMax(max);
        seek.setProgress(Math.max(0, Math.min(max, current)));
        seek.setFocusable(true);
        seek.setFocusableInTouchMode(false);
        seek.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        GradientDrawable track = new GradientDrawable();
        track.setColor(0x553C8060);
        track.setCornerRadius(dp(3));
        // Explicit intrinsic height prevents Android 4.4 SeekBar from
        // stretching the track to the full 34dp control height.
        track.setSize(dp(1), dp(6));
        GradientDrawable fill = new GradientDrawable();
        fill.setColor(a.accent);
        fill.setCornerRadius(dp(3));
        fill.setSize(dp(1), dp(6));
        LayerDrawable layers = new LayerDrawable(new Drawable[] {
                track, new ClipDrawable(fill, Gravity.LEFT, ClipDrawable.HORIZONTAL)
        });
        layers.setId(0, android.R.id.background);
        layers.setId(1, android.R.id.progress);
        seek.setProgressDrawable(layers);
        // The rail and fill are horizontal; only the grip is a narrow upright marker.
        seek.setThumb(new PixelSliderGripDrawable(a.accent));
        seek.setThumbOffset(dp(5));
        seek.setPadding(dp(3), 0, dp(3), 0);
        LinearLayout.LayoutParams seekParams = new LinearLayout.LayoutParams(-1, dp(34));
        seekParams.topMargin = dp(1);
        card.addView(seek, seekParams);
        seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar bar, int value, boolean fromUser) {
                if (!(fromUser || bar.hasFocus())) return;
                if (brightnessMode) writeBrightness(Math.max(1, value));
                else {
                    AudioManager manager = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
                    if (manager != null) quickSettingsController().setVolumePercent(Math.round(value * 100f / Math.max(1, max)));
                }
            }
            @Override public void onStartTrackingTouch(SeekBar bar) { }
            @Override public void onStopTrackingTouch(SeekBar bar) { }
        });
        row.addView(card, new LinearLayout.LayoutParams(0, dp(66), 1f));
        final TextView action = new TextView(this);
        boolean active = brightnessMode ? isSleepModeActive() :
                (audio != null && audio.getRingerMode() == AudioManager.RINGER_MODE_SILENT);
        action.setText(brightnessMode
                ? getString(R.string.launcher_sleep_mode) + (active ? "\nON" : "\nOFF")
                : getString(R.string.launcher_do_not_disturb) + (active ? "\nON" : "\nOFF"));
        action.setTextColor(a.text);
        action.setTextSize(10);
        action.setGravity(Gravity.CENTER);
        action.setFocusable(true);
        action.setFocusableInTouchMode(false);
        styleSurface(action, quickSurfaceColor(a, active ? a.tileActive : a.tile),
                a.border, a.focus, a.tileCornerDp);
        LinearLayout.LayoutParams actionParams = new LinearLayout.LayoutParams(dp(68), dp(66));
        actionParams.leftMargin = dp(7);
        row.addView(action, actionParams);
        action.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (brightnessMode) {
                    toggleSleepMode();
                    showQuickPanel(false);
                } else {
                    toggleDoNotDisturb();
                }
            }
        });
        LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(-1, dp(66));
        rowParams.topMargin = dp(7);
        panel.addView(row, rowParams);
    }

    private boolean isSleepModeActive() { return getSharedPreferences("qins_sleep", MODE_PRIVATE).getBoolean("enabled", false); }

    private void toggleSleepMode() {
        android.content.SharedPreferences prefs = getSharedPreferences("qins_sleep", MODE_PRIVATE);
        AudioManager audio = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
        if (!prefs.getBoolean("enabled", false)) {
            int brightness = readBrightness();
            int ringer = audio == null ? AudioManager.RINGER_MODE_NORMAL : audio.getRingerMode();
            boolean darkBefore = ThemeManager.isDarkMode(this);
            prefs.edit()
                    .putInt("brightness_before", brightness)
                    .putInt("ringer_before", ringer)
                    .putBoolean("dark_before", darkBefore)
                    .putBoolean("enabled", true)
                    .commit();
            int sleepBrightness = Math.max(12, brightness / 5);
            writeBrightness(sleepBrightness);
            applyWindowBrightness(Math.max(1, Math.round(sleepBrightness * 100f / 255f)));
            ThemeManager.setDarkMode(this, true);
            if (audio != null) audio.setRingerMode(AudioManager.RINGER_MODE_SILENT);
        } else {
            int prevBrightness = prefs.getInt("brightness_before", 128);
            writeBrightness(prevBrightness);
            applyWindowBrightness(Math.max(1, Math.round(prevBrightness * 100f / 255f)));
            ThemeManager.setDarkMode(this, prefs.getBoolean("dark_before", false));
            if (audio != null) audio.setRingerMode(prefs.getInt("ringer_before", AudioManager.RINGER_MODE_NORMAL));
            prefs.edit().putBoolean("enabled", false).commit();
        }
    }

    private void addSlider(LinearLayout panel, String symbol, String label, int value, int max,
                           SeekBar.OnSeekBarChangeListener listener, ThemeManager.Appearance a) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(14), dp(8), dp(14), dp(7));
        styleSurface(card, a.surface, a.border, a.focus, a.cardCornerDp);
        LinearLayout heading = new LinearLayout(this);
        heading.setOrientation(LinearLayout.HORIZONTAL);
        heading.setGravity(Gravity.CENTER_VERTICAL);
        TextView icon = new TextView(this);
        icon.setText(symbol);
        icon.setTextColor(a.accent);
        icon.setTextSize(18);
        heading.addView(icon, new LinearLayout.LayoutParams(dp(28), -2));
        TextView title = new TextView(this);
        title.setText(label);
        title.setTextColor(a.text);
        title.setTextSize(13);
        heading.addView(title);
        card.addView(heading);

        SeekBar seek = new SeekBar(this);
        seek.setMax(max);
        seek.setProgress(Math.max(0, Math.min(max, value)));
        seek.setFocusable(true);
        seek.setFocusableInTouchMode(false);
        // Android mirrors SeekBar progression in RTL layouts; keep lower values on the left.
        seek.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        seek.setOnSeekBarChangeListener(listener);
        LinearLayout.LayoutParams seekParams = new LinearLayout.LayoutParams(-1, dp(34));
        seekParams.topMargin = dp(2);
        card.addView(seek, seekParams);
        LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(-1, -2);
        cardParams.topMargin = dp(8);
        panel.addView(card, cardParams);
    }

    private void addStyleButton(LinearLayout parent, final String label, final String id,
                                ThemeManager.Appearance current) {
        final ThemeManager.Appearance style = ThemeManager.getAppearanceById(id);
        TextView button = new TextView(this);
        button.setText(label);
        button.setTextSize(9);
        button.setGravity(Gravity.CENTER);
        button.setTextColor(style.text);
        button.setFocusable(true);
        button.setFocusableInTouchMode(false);
        styleSurface(button, id.equals(current.id) ? style.tileActive : style.surface,
                style.border, style.focus, style.cornerDp);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, -1, 1);
        if (parent.getChildCount() > 0) params.leftMargin = dp(6);
        parent.addView(button, params);
        button.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                ThemeManager.applyAppearance(QinsLauncherActivity.this, id);
                showQuickPanel(true);
            }
        });
    }

    private View quickConnectivityTile(String key, ThemeManager.Appearance a) {
        LinearLayout tile = new LinearLayout(this);
        tile.setOrientation(LinearLayout.HORIZONTAL);
        tile.setGravity(Gravity.CENTER_VERTICAL);
        tile.setPadding(dp(9), dp(4), dp(8), dp(4));
        tile.setTag("quick-connectivity");
        FrameLayout iconWrap = new FrameLayout(this);
        GradientDrawable circle = new GradientDrawable();
        circle.setShape(GradientDrawable.OVAL);
        circle.setColor(a.tileActive);
        iconWrap.setBackgroundDrawable(circle);
        iconWrap.setTag("quick-icon-shape");
        QinsGlyphView icon = new QinsGlyphView(this, glyphForQuickKey(key), a.accent);
        icon.setVisualStyle(a.id);
        iconWrap.addView(icon, new FrameLayout.LayoutParams(dp(22), dp(22), Gravity.CENTER));
        tile.addView(iconWrap, new LinearLayout.LayoutParams(dp(36), dp(36)));
        LinearLayout labels = new LinearLayout(this);
        labels.setOrientation(LinearLayout.VERTICAL);
        labels.setPadding(dp(8), 0, 0, 0);
        TextView name = new TextView(this);
        name.setText(quickLabel(key));
        name.setTextColor(a.text);
        name.setTextSize(11);
        labels.addView(name);
        TextView state = new TextView(this);
        state.setTextColor(a.muted);
        state.setTextSize(9);
        labels.addView(state);
        tile.addView(labels, new LinearLayout.LayoutParams(0, -2, 1));
        tile.setFocusable(true);
        tile.setFocusableInTouchMode(false);
        tile.setClickable(true);
        styleSurface(tile, a.tile, a.border, a.focus, a.tileCornerDp);
        registerQuickTile(key, tile, state);
        return tile;
    }

    private void updateQuickTileVisual(String key, View tile, boolean active) {
        if (tile == null) return;
        ThemeManager.Appearance a = appearance();
        boolean galaxy = ThemeManager.APPEARANCE_GALAXY.equals(a.id);
        boolean pixel = ThemeManager.APPEARANCE_PIXEL.equals(a.id);
        boolean nothing = ThemeManager.APPEARANCE_NOTHING.equals(a.id);

        // Compact shortcuts match the active OEM Quick Settings palette (Light & Dark) when state/focus refreshes.
        if (isCompactQuickTileTag(tile.getTag())) {
            QinsuiQuickSettingsManager.OemPalette p =
                    QinsuiQuickSettingsManager.OemPalette.forContext(this, a.id);
            QinsGlyphView compactGlyph = findQuickGlyph(tile);
            TextView compactLabel = (TextView) tile.findViewWithTag("compact-label");
            View iconSurface = tile.findViewWithTag("quick-icon-shape");
            boolean focused = tile.hasFocus();
            boolean nothingMutedAccent = nothing && (("sound".equals(key) && !active) || ("dnd".equals(key) && active));
            if (iconSurface != null) {
                GradientDrawable shape = new GradientDrawable();
                if (pixel) {
                    // Android 17 / Material 3 Expressive: circular when inactive, rounded-square when active.
                    shape.setShape(GradientDrawable.RECTANGLE);
                    shape.setCornerRadius(dp(active ? 15 : 26));
                } else {
                    shape.setShape(GradientDrawable.OVAL);
                }
                int restFill = nothing ? 0xFF1F2024 : p.tileInactive;
                int activeFill = nothing ? 0xFFD71921 : p.tileActive;
                shape.setColor(active ? activeFill : restFill);
                if (focused) {
                    shape.setStroke(dp(3), p.focus);
                } else if (nothing && !active) {
                    shape.setStroke(dp(1), 0xFF31333A);
                } else if (!p.dark && !active) {
                    shape.setStroke(dp(1), p.border);
                }
                iconSurface.setBackgroundDrawable(shape);
            }
            if (focused) {
                GradientDrawable slotHalo = new GradientDrawable();
                slotHalo.setShape(GradientDrawable.RECTANGLE);
                slotHalo.setCornerRadius(dp(nothing ? 14 : 18));
                slotHalo.setColor((p.focus & 0x00FFFFFF) | 0x22000000);
                tile.setBackgroundDrawable(slotHalo);
            } else {
                tile.setBackgroundColor(0x00000000);
            }
            if (compactGlyph != null) {
                int activeTint = nothing ? 0xFFFFFFFF : p.textOnActive;
                compactGlyph.setTint(active ? activeTint : (nothingMutedAccent ? p.accent : p.text));
            }
            if (compactLabel != null) {
                compactLabel.setTextColor(focused ? p.focus : p.text);
            }
            updateCompactFocusReadout();
            return;
        }

        if (galaxy && "quick-connectivity".equals(tile.getTag())) {
            int fill = active ? a.tileActive : quickSurfaceColor(a, a.surface);
            tile.setBackgroundDrawable(new FocusSurfaceDrawable(fill, a.border, a.focus, 26f, tile.hasFocus()));
            View iconSurface = tile.findViewWithTag("quick-icon-shape");
            if (iconSurface != null) {
                GradientDrawable circle = new GradientDrawable();
                circle.setShape(GradientDrawable.OVAL);
                circle.setColor(active ? a.accent : a.tile);
                iconSurface.setBackgroundDrawable(circle);
            }
            QinsGlyphView glyph = findQuickGlyph(tile);
            if (glyph != null) glyph.setTint(active ? 0xFFFFFFFF : a.accent);
            return;
        }

        if (nothing) {
            int fill = active ? 0xFFECEDEA : 0xD8242729;
            int foreground = active ? 0xFF171819 : 0xFFF2F2EF;
            tile.setBackgroundDrawable(new FocusSurfaceDrawable(fill,
                    active ? 0xFFECEDEA : 0xB03A3D3F, a.accent, a.tileCornerDp, tile.hasFocus()));
            QinsGlyphView glyph = findQuickGlyph(tile);
            if (glyph != null) glyph.setTint(foreground);
            if (tile instanceof android.view.ViewGroup) {
                android.view.ViewGroup group = (android.view.ViewGroup) tile;
                for (int i = 0; i < group.getChildCount(); i++) {
                    View child = group.getChildAt(i);
                    if (!(child instanceof LinearLayout)) continue;
                    android.view.ViewGroup labels = (android.view.ViewGroup) child;
                    if (labels.getChildCount() > 0 && labels.getChildAt(0) instanceof TextView) {
                        ((TextView) labels.getChildAt(0)).setTextColor(foreground);
                    }
                    if (labels.getChildCount() > 1 && labels.getChildAt(1) instanceof TextView) {
                        ((TextView) labels.getChildAt(1)).setTextColor(active ? a.accent : 0xFF9B9E9F);
                    }
                }
            }
            return;
        }

        if (pixel) {
            int fill = active ? a.accent : a.tile;
            tile.setBackgroundDrawable(new FocusSurfaceDrawable(fill, active ? a.accent : a.border, a.focus,
                    active ? a.tileCornerDp : 36f, tile.hasFocus()));
            QinsGlyphView glyph = findQuickGlyph(tile);
            if (glyph != null) glyph.setTint(active ? 0xFFFFFFFF : a.accent);
            if (tile instanceof android.view.ViewGroup) {
                android.view.ViewGroup group = (android.view.ViewGroup) tile;
                for (int i = 0; i < group.getChildCount(); i++) {
                    View child = group.getChildAt(i);
                    if (child instanceof LinearLayout) {
                        android.view.ViewGroup labels = (android.view.ViewGroup) child;
                        for (int j = 0; j < labels.getChildCount(); j++) {
                            View label = labels.getChildAt(j);
                            if (label instanceof TextView) ((TextView) label).setTextColor(active ? 0xFFFFFFFF : a.text);
                        }
                    }
                }
            }
            return;
        }

        View shape = tile.findViewWithTag("quick-icon-shape");
        QinsGlyphView glyph = findQuickGlyph(tile);
        if (shape != null) {
            GradientDrawable bg = new GradientDrawable();
            bg.setShape(GradientDrawable.OVAL);
            bg.setColor(active ? a.accent : a.tile);
            shape.setBackgroundDrawable(bg);
        }
        if (galaxy) {
            tile.setBackgroundDrawable(new FocusSurfaceDrawable(
                    0x00000000, tile.hasFocus() ? a.accent : 0x00000000,
                    a.accent, a.tileCornerDp, tile.hasFocus()));
            if (glyph != null) glyph.setTint(active ? 0xFFFFFFFF : a.accent);
        } else {
            tile.setBackgroundDrawable(new FocusSurfaceDrawable(
                    active ? 0xFFECEDEA : a.tile, a.border, a.accent, a.tileCornerDp, tile.hasFocus()));
        }
    }

    private void applyNothingQuickTextColors(View view, int color) {
        if (view instanceof TextView) {
            ((TextView) view).setTextColor(color);
            return;
        }
        if (view instanceof android.view.ViewGroup) {
            android.view.ViewGroup group = (android.view.ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                applyNothingQuickTextColors(group.getChildAt(i), color);
            }
        }
    }

    private void applyPixelQuickTextColors(View view, int[] textIndex) {
        if (view instanceof TextView) {
            ((TextView) view).setTextColor(textIndex[0] == 0 ? appearance().text : appearance().muted);
            textIndex[0]++;
            return;
        }
        if (view instanceof android.view.ViewGroup) {
            android.view.ViewGroup group = (android.view.ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) applyPixelQuickTextColors(group.getChildAt(i), textIndex);
        }
    }

    private void setQuickState(String key, TextView state, View tile, String label, boolean active) {
        if (state != null) {
            state.setText(label);
            state.setTextColor(active ? appearance().accent : appearance().muted);
        }
        updateQuickTileVisual(key, tile, active);
    }

    private void updateQuickStates() {
        try {
            WifiManager wifi = (WifiManager) getApplicationContext().getSystemService(Context.WIFI_SERVICE);
            boolean on = wifi != null && wifi.isWifiEnabled();
            setQuickState("wifi", wifiState, wifiTile, on ? "ON" : "OFF", on);
        } catch (RuntimeException ignored) { setQuickState("wifi", wifiState, wifiTile, "N/A", false); }
        try {
            BluetoothAdapter adapter = BluetoothAdapter.getDefaultAdapter();
            boolean on = adapter != null && adapter.isEnabled();
            setQuickState("bluetooth", bluetoothState, bluetoothTile, on ? "ON" : "OFF", on);
        } catch (RuntimeException ignored) { setQuickState("bluetooth", bluetoothState, bluetoothTile, "N/A", false); }
        try {
            AudioManager audio = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
            int mode = audio == null ? AudioManager.RINGER_MODE_NORMAL : audio.getRingerMode();
            String modeLabel = mode == AudioManager.RINGER_MODE_SILENT ? "Silent" : (mode == AudioManager.RINGER_MODE_VIBRATE ? "Vibrate" : "Sound");
            setQuickState("sound", soundState, soundTile, modeLabel, mode == AudioManager.RINGER_MODE_NORMAL);
            updateSoundGlyph(soundTile, mode);
            setQuickState("flashlight", flashlightState, flashlightTile, flashlightEnabled ? "ON" : "OFF", flashlightEnabled);
            BluetoothAdapter bt = BluetoothAdapter.getDefaultAdapter();
            updateStatusIndicators(bt != null && bt.isEnabled(), mode);
        } catch (RuntimeException ignored) { setQuickState("sound", soundState, soundTile, "", false); }
    }

    private void addQuickTileGrid(LinearLayout panel, ThemeManager.Appearance a, String[] keys, int count) {
        quickGridFirstTile = null;
        quickGridLastTile = null;
        final boolean galaxy = ThemeManager.APPEARANCE_GALAXY.equals(a.id);
        final boolean pixel = ThemeManager.APPEARANCE_PIXEL.equals(a.id);
        final boolean nothing = ThemeManager.APPEARANCE_NOTHING.equals(a.id);
        int firstGridIndex = 0;

        // All Galaxy tiles are editable and use the same circular icon treatment.
        firstGridIndex = 0;

        final int columns = galaxy ? 3 : 2;
        final int baseHeight = galaxy ? 66 : (pixel ? 72 : 70);
        LinearLayout row = null;
        int used = 0;
        for (int i = firstGridIndex; i < count; i++) {
            final String key = keys[i];
            String size = getSharedPreferences(QUICK_PREFS, MODE_PRIVATE).getString("tile_size:" + key, "1x1");
            if (nothing && "2x1".equals(size)) size = "1x1";
            if (galaxy) size = "1x1";
            int[] span = parseTileSpan(size);
            int sx = Math.min(columns, span[0]);
            int sy = span[1];
            if (used + sx > columns) { row = null; used = 0; }
            if (row == null) {
                row = new LinearLayout(this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setGravity(Gravity.CENTER_VERTICAL);
                LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(-1, dp(baseHeight));
                if (panel.getChildCount() > 0) rowParams.topMargin = dp(galaxy ? 1 : (pixel ? 3 : 6));
                panel.addView(row, rowParams);
            }
            View tile = quickTile(glyphForQuickKey(key), quickLabel(key), a);
            if (quickGridFirstTile == null) quickGridFirstTile = tile;
            quickGridLastTile = tile;
            tile.setId(View.generateViewId());
            LinearLayout.LayoutParams tileParams = new LinearLayout.LayoutParams(0, dp(baseHeight * sy), sx);
            if (used > 0) tileParams.leftMargin = dp(galaxy ? 1 : (nothing ? 5 : 7));
            row.addView(tile, tileParams);
            if (sy > 1) {
                android.view.ViewGroup.LayoutParams rowLayout = row.getLayoutParams();
                rowLayout.height = dp(baseHeight * sy);
                row.setLayoutParams(rowLayout);
            }
            tile.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { performQuickAction(key); } });
            used += sx;
            if (used == columns) row = null;
        }
    }

    private int[] parseTileSpan(String size) {
        if ("2x2".equals(size)) return new int[] {2, 2};
        if ("2x1".equals(size)) return new int[] {2, 1};
        return new int[] {1, 1};
    }

    private void showQuickTileSizePicker() {
        String[] allKeys = getExpandedQuickTileKeys();
        final String[] keys = new String[allKeys.length];
        System.arraycopy(allKeys, 0, keys, 0, allKeys.length);
        final String[] labels = new String[keys.length + 1];
        labels[0] = "Media player";
        for (int i = 0; i < keys.length; i++) labels[i + 1] = quickLabel(keys[i]);
        new android.app.AlertDialog.Builder(this).setTitle("Choose a tile to resize").setItems(labels, new android.content.DialogInterface.OnClickListener() {
            @Override public void onClick(android.content.DialogInterface dialog, int which) {
                if (which == 0) { showMediaSizePicker(); return; }
                final String key = keys[which - 1]; final String[] sizes = new String[] {"1 × 1 · Small", "2 × 1 · Wide", "2 × 2 · Large"};
                String current = getSharedPreferences(QUICK_PREFS, MODE_PRIVATE).getString("tile_size:" + key,
                        ThemeManager.APPEARANCE_GALAXY.equals(appearance().id)
                                ? "1x1"
                                : (ThemeManager.APPEARANCE_PIXEL.equals(appearance().id) ? "1x1" : "2x1"));
                int selected = "1x1".equals(current) ? 0 : ("2x2".equals(current) ? 2 : 1);
                new android.app.AlertDialog.Builder(QinsLauncherActivity.this).setTitle("Tile size: " + quickLabel(key))
                        .setSingleChoiceItems(sizes, selected, new android.content.DialogInterface.OnClickListener() {
                            @Override public void onClick(android.content.DialogInterface d, int sizeIndex) {
                                String value = sizeIndex == 0 ? "1x1" : (sizeIndex == 2 ? "2x2" : "2x1");
                                getSharedPreferences(QUICK_PREFS, MODE_PRIVATE).edit().putString("tile_size:" + key, value).commit();
                                d.dismiss(); showQuickPanel(false);
                            }
                        }).setNegativeButton(android.R.string.cancel, null).show();
            }
        }).setNegativeButton(android.R.string.cancel, null).show();
    }

    private void showMediaSizePicker() {
        final String[] sizes = new String[] {"2 × 1 · Compact", "2 × 2 · Large"};
        String current = getSharedPreferences(QUICK_PREFS, MODE_PRIVATE).getString("media_size", "2x1");
        int selected = "2x2".equals(current) ? 1 : 0;
        new android.app.AlertDialog.Builder(this).setTitle("Media player size")
                .setSingleChoiceItems(sizes, selected, new android.content.DialogInterface.OnClickListener() {
                    @Override public void onClick(android.content.DialogInterface dialog, int which) {
                        getSharedPreferences(QUICK_PREFS, MODE_PRIVATE).edit().putString("media_size", which == 1 ? "2x2" : "2x1").commit();
                        dialog.dismiss(); showQuickPanel(false);
                    }
                }).setNegativeButton(android.R.string.cancel, null).show();
    }

    private void updateStatusIndicators(boolean bt, int mode) {
        ThemeManager.Appearance a = appearance(); String glyph = mode == AudioManager.RINGER_MODE_SILENT ? "sound-muted" : (mode == AudioManager.RINGER_MODE_VIBRATE ? "sound-vibrate" : "sound");
        if (homeBluetoothStatus != null) homeBluetoothStatus.setTint(bt ? a.accent : a.muted);
        if (wifiStatusIndicator != null) {
            WifiManager wifi = (WifiManager) getApplicationContext().getSystemService(Context.WIFI_SERVICE);
            boolean wifiOn = false;
            try { wifiOn = wifi != null && wifi.isWifiEnabled() && wifi.getConnectionInfo() != null &&
                    wifi.getConnectionInfo().getNetworkId() >= 0; } catch (RuntimeException ignored) { }
            wifiStatusIndicator.setVisualStyle(a.id);
            wifiStatusIndicator.setTint(wifiOn ? a.accent : a.muted);
            wifiStatusIndicator.setVisibility(wifiOn ? View.VISIBLE : View.GONE);
        }
        if (usbStatusIndicator != null) {
            usbStatusIndicator.setTextColor(usbConnected ? a.accent : a.muted);
            usbStatusIndicator.setVisibility(usbConnected ? View.VISIBLE : View.GONE);
        }
        if (bluetoothTransferIndicator != null) {
            boolean transferring = false;
            for (NotificationBridgeService.NotificationItem n : NotificationBridgeService.snapshot()) {
                String packageName = n.packageName == null ? "" : n.packageName.toLowerCase(Locale.US);
                String message = ((n.title == null ? "" : n.title) + " " + (n.text == null ? "" : n.text)).toLowerCase(Locale.US);
                if (packageName.contains("bluetooth") &&
                        (message.contains("send") || message.contains("receiv") || message.contains("transfer") ||
                         message.contains("שליח") || message.contains("קבל") || message.contains("מעביר"))) {
                    transferring = true; break;
                }
            }
            bluetoothTransferIndicator.setTextColor(transferring ? a.accent : a.muted);
            bluetoothTransferIndicator.setVisibility(transferring ? View.VISIBLE : View.GONE);
        }
        if (homeSoundStatus != null) { homeSoundStatus.setGlyph(glyph); homeSoundStatus.setTint(mode == AudioManager.RINGER_MODE_NORMAL ? a.accent : a.muted); }
        if (systemStatusExtras != null) {
            StringBuilder extras = new StringBuilder();
            try {
                Intent battery = registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
                if (battery != null && battery.getIntExtra("plugged", 0) != 0) extras.append("⚡ ");
            } catch (RuntimeException ignored) { }
            try {
                if (Settings.System.getInt(getContentResolver(), Settings.System.AIRPLANE_MODE_ON, 0) == 1)
                    extras.append("✈ ");
            } catch (RuntimeException ignored) { }
            try {
                if (Settings.Secure.getInt(getContentResolver(), Settings.Secure.LOCATION_MODE, 0) != 0)
                    extras.append("⌖ ");
            } catch (RuntimeException ignored) { }
            try {
                android.nfc.NfcAdapter nfc = android.nfc.NfcAdapter.getDefaultAdapter(this);
                if (nfc != null && nfc.isEnabled()) extras.append("NFC ");
            } catch (RuntimeException ignored) { }
            try {
                android.net.ConnectivityManager connectivity = (android.net.ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
                android.net.NetworkInfo vpn = connectivity == null ? null :
                        connectivity.getNetworkInfo(android.net.ConnectivityManager.TYPE_VPN);
                if (vpn != null && vpn.isConnected()) extras.append("VPN ");
            } catch (RuntimeException ignored) { }
            String extraText = extras.toString().trim();
            systemStatusExtras.setText(extraText);
            systemStatusExtras.setTextColor(a.accent);
            systemStatusExtras.setVisibility(extraText.length() == 0 ? View.GONE : View.VISIBLE);
        }
        QinsuiQuickSettingsManager.OemPalette qs =
                QinsuiQuickSettingsManager.OemPalette.forContext(this, a.id);
        int qsSoundColor = mode == AudioManager.RINGER_MODE_NORMAL ? qs.text
                : (qs.mono ? qs.accent : qs.muted);
        if (panelBluetoothStatus != null) panelBluetoothStatus.setTint(bt ? qs.accent : qs.muted);
        if (panelBluetoothLabel != null) {
            panelBluetoothLabel.setText(bt ? "Bluetooth on" : "Bluetooth off");
            panelBluetoothLabel.setTextColor(bt ? qs.text : qs.muted);
        }
        if (panelSoundStatus != null) {
            panelSoundStatus.setGlyph(glyph);
            panelSoundStatus.setTint(qsSoundColor);
        }
        if (panelSoundLabel != null) {
            panelSoundLabel.setText(mode == AudioManager.RINGER_MODE_SILENT ? "Silent"
                    : (mode == AudioManager.RINGER_MODE_VIBRATE ? "Vibrate" : "Sound"));
            panelSoundLabel.setTextColor(qsSoundColor);
        }
    }

    private void toggleFlashlight() {
        if (flashlightScreenOverlay != null) {
            closeScreenFlashlight();
            return;
        }
        try {
            android.view.Window window = getWindow();
            WindowManager.LayoutParams attrs = window.getAttributes();
            flashlightPreviousBrightness = attrs.screenBrightness;
            attrs.screenBrightness = 1.0f;
            window.setAttributes(attrs);
            getWindow().addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);
            FrameLayout overlay = new FrameLayout(this);
            overlay.setBackgroundColor(0xFFFFFFFF);
            overlay.setFocusableInTouchMode(true);
            overlay.setFocusable(true);
            overlay.setContentDescription("Screen flashlight. Press any physical key to exit.");
            FrameLayout decor = (FrameLayout) getWindow().getDecorView();
            decor.addView(overlay, new FrameLayout.LayoutParams(-1, -1));
            overlay.requestFocus();
            flashlightScreenOverlay = overlay;
            flashlightEnabled = true;
            updateQuickStates();
        } catch (RuntimeException error) {
            closeScreenFlashlight();
            android.widget.Toast.makeText(this, "Screen flashlight unavailable", android.widget.Toast.LENGTH_SHORT).show();
        }
    }

    private void closeScreenFlashlight() {
        if (flashlightScreenOverlay != null && flashlightScreenOverlay.getParent() instanceof android.view.ViewGroup) {
            ((android.view.ViewGroup) flashlightScreenOverlay.getParent()).removeView(flashlightScreenOverlay);
        }
        flashlightScreenOverlay = null;
        flashlightEnabled = false;
        try {
            WindowManager.LayoutParams attrs = getWindow().getAttributes();
            attrs.screenBrightness = flashlightPreviousBrightness;
            getWindow().setAttributes(attrs);
        } catch (RuntimeException ignored) { }
        if (quickPanelVisible) updateQuickStates();
    }

    private void openHotspotSettings() {
        try { startActivity(new Intent(Settings.ACTION_WIRELESS_SETTINGS)); }
        catch (RuntimeException error) { android.widget.Toast.makeText(this, "Hotspot settings unavailable", android.widget.Toast.LENGTH_SHORT).show(); }
    }

    private void toggleDoNotDisturb() {
        try { AudioManager audio = (AudioManager) getSystemService(Context.AUDIO_SERVICE); if (audio == null) return;
            audio.setRingerMode(audio.getRingerMode() == AudioManager.RINGER_MODE_SILENT ? AudioManager.RINGER_MODE_NORMAL : AudioManager.RINGER_MODE_SILENT);
            if (quickPanelVisible && quickPanelExpanded) showQuickPanel(false);
            else updateQuickStates();
        } catch (RuntimeException error) { android.widget.Toast.makeText(this, "Quiet mode unavailable", android.widget.Toast.LENGTH_SHORT).show(); }
    }

    private void addVolumeDndRow(LinearLayout panel, ThemeManager.Appearance a) {
        LinearLayout row = new LinearLayout(this); row.setOrientation(LinearLayout.HORIZONTAL); row.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout volume = new LinearLayout(this); volume.setOrientation(LinearLayout.VERTICAL); volume.setPadding(dp(10), dp(7), dp(10), dp(5)); styleSurface(volume, quickSurfaceColor(a, a.surfaceAlt), a.border, a.focus, a.sliderCornerDp);
        TextView heading = new TextView(this); heading.setText(getString(R.string.launcher_volume)); heading.setTextColor(a.text); heading.setTextSize(13); volume.addView(heading);
        AudioManager audio = (AudioManager) getSystemService(Context.AUDIO_SERVICE); final int max = audio == null ? 15 : Math.max(1, audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC)); final int current = audio == null ? 0 : audio.getStreamVolume(AudioManager.STREAM_MUSIC);
        SeekBar seek = new SeekBar(this); seek.setMax(max); seek.setProgress(current); seek.setFocusable(true); seek.setFocusableInTouchMode(false); seek.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        if (ThemeManager.APPEARANCE_GALAXY.equals(a.id)) {
            updateBrightnessCard(volume, a, current, max);
            styleLevelSeekBar(seek, a);
            attachBrightnessFocus(volume, seek);
            seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                @Override public void onProgressChanged(SeekBar bar, int value, boolean fromUser) {
                    if (fromUser) {
                        AudioManager manager = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
                        if (manager != null) quickSettingsController().setVolumePercent(Math.round(value * 100f / Math.max(1, max)));
                    }
                    updateBrightnessCard(volume, a, value, max);
                }
                @Override public void onStartTrackingTouch(SeekBar bar) { }
                @Override public void onStopTrackingTouch(SeekBar bar) { }
            });
            volume.addView(seek, new LinearLayout.LayoutParams(-1, dp(34)));
        } else {
        float sliderRadius = ThemeManager.APPEARANCE_NOTHING.equals(a.id) ? 1f : (ThemeManager.APPEARANCE_GALAXY.equals(a.id) ? 14f : 10f);
        GradientDrawable track = new GradientDrawable(); track.setColor(a.border); track.setCornerRadius(dp(sliderRadius));
        GradientDrawable progress = new GradientDrawable(); progress.setColor(a.accent); progress.setCornerRadius(dp(sliderRadius));
        int sliderThickness = 6;
        track.setSize(dp(1), dp(sliderThickness)); progress.setSize(dp(1), dp(sliderThickness));
        LayerDrawable layers = new LayerDrawable(new Drawable[] {track, new ClipDrawable(progress, Gravity.LEFT, ClipDrawable.HORIZONTAL)}); layers.setId(0, android.R.id.background); layers.setId(1, android.R.id.progress); seek.setProgressDrawable(layers);
        if (ThemeManager.APPEARANCE_PIXEL.equals(a.id)) {
            GradientDrawable thumb = new GradientDrawable();
            thumb.setShape(GradientDrawable.RECTANGLE);
            thumb.setCornerRadius(dp(6));
            thumb.setColor(a.accent);
            thumb.setSize(dp(20), dp(20));
            seek.setThumb(thumb);
        } else {
            GradientDrawable hiddenThumb = new GradientDrawable();
            hiddenThumb.setColor(0x00000000);
            hiddenThumb.setSize(dp(1), dp(1));
            seek.setThumb(hiddenThumb);
        }
        seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() { @Override public void onProgressChanged(SeekBar bar,int value,boolean fromUser){if(fromUser){AudioManager m=(AudioManager)getSystemService(Context.AUDIO_SERVICE);if(m!=null)quickSettingsController().setVolumePercent(Math.round(value * 100f / Math.max(1, max)));}} @Override public void onStartTrackingTouch(SeekBar bar){} @Override public void onStopTrackingTouch(SeekBar bar){} });
        volume.addView(seek, new LinearLayout.LayoutParams(-1, dp(34)));
        }
        row.addView(volume, new LinearLayout.LayoutParams(0, dp(66), 1));
        final TextView dnd = new TextView(this); boolean quiet = audio != null && audio.getRingerMode() == AudioManager.RINGER_MODE_SILENT;
        dnd.setText("⊖\\n" + getString(R.string.launcher_do_not_disturb) + (quiet ? "\\nON" : "\\nOFF")); dnd.setTextColor(a.text); dnd.setTextSize(10); dnd.setGravity(Gravity.CENTER); dnd.setFocusable(true); dnd.setFocusableInTouchMode(false);
        if (ThemeManager.APPEARANCE_GALAXY.equals(a.id)) {
            GradientDrawable dndCircle = new GradientDrawable(); dndCircle.setShape(GradientDrawable.OVAL);
            dndCircle.setColor(quiet ? a.tileActive : a.tile); dndCircle.setStroke(dp(1), a.border);
            dnd.setBackgroundDrawable(dndCircle);
        } else styleSurface(dnd, quickSurfaceColor(a, quiet ? a.tileActive : a.tile), a.border, a.focus, a.tileCornerDp);
        LinearLayout.LayoutParams dndParams = new LinearLayout.LayoutParams(dp(66), dp(66)); dndParams.leftMargin = dp(7); row.addView(dnd, dndParams);
        dnd.setOnClickListener(new View.OnClickListener(){@Override public void onClick(View v){toggleDoNotDisturb();}});
        LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(-1,-2); rp.topMargin=dp(8); panel.addView(row,rp);
    }

    private QuickSettingsController quickSettingsController() {
        return new QuickSettingsController(this, new QuickSettingsController.Listener() {
            @Override public void onSystemStateChanged() { updateQuickStates(); }
            @Override public void onOperationFailed(String operation) {
                android.widget.Toast.makeText(QinsLauncherActivity.this,
                        operation + " unavailable", android.widget.Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void toggleWifi() {
        quickSettingsController().toggleWifi();
        updateQuickStates();
    }

    private void toggleBluetooth() {
        quickSettingsController().toggleBluetooth();
        updateQuickStates();
    }

    private void toggleSound() {
        quickSettingsController().cycleRingerMode();
        updateQuickStates();
    }

    private int readBrightness() {
        try {
            return Settings.System.getInt(getContentResolver(), Settings.System.SCREEN_BRIGHTNESS);
        } catch (Settings.SettingNotFoundException ignored) { return 128; }
        catch (RuntimeException ignored) { return 128; }
    }

    private void writeBrightness(int value) {
        int percent = Math.max(1, Math.min(100, Math.round(Math.max(1, Math.min(255, value)) * 100f / 255f)));
        quickSettingsController().setBrightnessPercent(percent);
        applyWindowBrightness(percent);
    }

    private View findHomeWidgetFocusTarget() {
        if (homeWidgetArea == null) return null;
        View info = findViewByTagRecursive(homeWidgetArea, "home:widget-info");
        if (info != null && info.isFocusable()) return info;
        View play = findViewByTagRecursive(homeWidgetArea, "home:widget-btn:1");
        if (play != null && play.isFocusable()) return play;
        return null;
    }

    private View findHomeWidgetPlayButton() {
        if (homeWidgetArea == null) return null;
        View play = findViewByTagRecursive(homeWidgetArea, "home:widget-btn:1");
        if (play != null && play.isFocusable()) return play;
        return findViewByTagRecursive(homeWidgetArea, "home:widget-btn:0");
    }

    private boolean focusHomeDrawerTrigger() {
        if (homeDrawerTrigger != null && homeDrawerTrigger.isFocusable()
                && homeDrawerTrigger.getVisibility() == View.VISIBLE) {
            homeDrawerTrigger.requestFocus();
            return true;
        }
        return false;
    }

    private boolean focusFirstHomeApp() {
        if (appRow != null && appRow.getVisibility() == View.VISIBLE && appRow.getChildCount() > 0) {
            appRow.getChildAt(0).requestFocus();
            return true;
        }
        return false;
    }

    private void openStudio() {
        try { startActivity(new Intent(this, MainActivity.class)); }
        catch (RuntimeException error) {
            android.widget.Toast.makeText(this, "Studio unavailable", android.widget.Toast.LENGTH_SHORT).show();
        }
    }

    private void openDialer() { openDialer(""); }

    private void openDialer(String initialNumber) {
        try {
            Intent dial = new Intent(Intent.ACTION_DIAL);
            if (initialNumber != null && initialNumber.length() > 0) {
                dial.setData(Uri.fromParts("tel", initialNumber, null));
            }
            startActivity(dial);
        } catch (RuntimeException unavailable) {
            ResolveInfo phone = null;
            for (ResolveInfo info : installedApps) {
                String label = info.loadLabel(getPackageManager()).toString().toLowerCase(Locale.ROOT);
                String packageName = info.activityInfo.packageName.toLowerCase(Locale.ROOT);
                if (label.contains("phone") || label.contains("dialer") ||
                        label.contains("טלפון") || packageName.contains("dialer")) {
                    phone = info;
                    break;
                }
            }
            if (phone != null) launchApp(phone);
            else android.widget.Toast.makeText(this, R.string.launcher_settings_unavailable,
                    android.widget.Toast.LENGTH_SHORT).show();
        }
    }

    private boolean isSelectKey(int keyCode) {
        return keyCode == KeyEvent.KEYCODE_DPAD_CENTER || keyCode == KeyEvent.KEYCODE_ENTER ||
                keyCode == KeyEvent.KEYCODE_NUMPAD_ENTER || keyCode == KeyEvent.KEYCODE_BUTTON_A;
    }

    private boolean isWidgetLongPressKey(int keyCode) {
        return isSelectKey(keyCode) || keyCode == KeyEvent.KEYCODE_MENU || keyCode == KeyEvent.KEYCODE_F1;
    }

    private boolean isLongPressTargetTag(String tag) {
        return tag.startsWith("home:") || tag.startsWith("drawer:") ||
                tag.startsWith("page-dot:") || tag.startsWith("quick:") ||
                tag.startsWith("compact-quick:") ||
                "compact-quick-tile".equals(tag) ||
                "home:drawer-trigger".equals(tag) || "pages".equals(tag);
    }

    private boolean isWidgetCardDescendant(View view) {
        View current = view;
        while (current != null) {
            Object t = current.getTag();
            if (t instanceof String && ((String) t).startsWith("home:widget-")) return true;
            android.view.ViewParent parent = current.getParent();
            current = parent instanceof View ? (View) parent : null;
        }
        return false;
    }

    private boolean performLongPressAction(View target) {
        if (target == null) return false;
        if (isWidgetCardDescendant(target)) { showMusicWidgetActions(); return true; }
        if (!(target.getTag() instanceof String)) return false;
        String tag = (String) target.getTag();
        if (tag.startsWith("compact-quick:")) return openQuickSetting(tag.substring("compact-quick:".length()));
        if ("compact-quick-tile".equals(tag)) { showQuickSettingsEditor(true); return true; }
        if ("home:clock".equals(tag)) { showClockStylePicker(); return true; }
        if ("pages".equals(tag) || tag.startsWith("page-dot:")) { showAddPageDialog(); return true; }
        if (tag.startsWith("home:")) {
            try { enterEditMode(Integer.parseInt(tag.substring(5))); return true; }
            catch (NumberFormatException ignored) { return false; }
        }
        if (tag.startsWith("drawer:")) {
            ResolveInfo info = findApp(tag.substring(7));
            if (info != null) { pinApp(info, false); return true; }
        }
        if (tag.startsWith("quick:")) return openQuickSetting(tag.substring(6));
        return false;
    }

    @Override public boolean onKeyLongPress(int keyCode, KeyEvent event) {
        if (isWidgetLongPressKey(keyCode) && performLongPressAction(
                pendingSelectView != null ? pendingSelectView : getCurrentFocus())) {
            longPressPerformed = true;
            return true;
        }
        return super.onKeyLongPress(keyCode, event);
    }

    private boolean isBoundRightSoftKey(KeyEvent event) {
        SharedPreferences keys = getSharedPreferences(SOFTKEY_PREFS, MODE_PRIVATE);
        int boundCode = keys.getInt("right_key_code", Integer.MIN_VALUE);
        int boundScan = keys.getInt("right_key_scan", 0);
        // Prefer the learned hardware identity, but also accept the standard QINS
        // upper-right mappings. Several firmware builds report that key as BACK.
        boolean learnedCode = boundCode != Integer.MIN_VALUE && event.getKeyCode() == boundCode;
        boolean learnedScan = boundScan > 0 && event.getScanCode() > 0 &&
                event.getScanCode() == boundScan;
        boolean standardRight = event.getKeyCode() == KeyEvent.KEYCODE_SOFT_RIGHT ||
                event.getKeyCode() == KeyEvent.KEYCODE_BACK;
        return learnedCode || learnedScan || standardRight;
    }

    private boolean isLeftSoftKey(KeyEvent event) {
        int code = event.getKeyCode();
        return code == KeyEvent.KEYCODE_SOFT_LEFT || code == KeyEvent.KEYCODE_MENU ||
                code == KeyEvent.KEYCODE_F1;
    }

    private boolean handleExpandedQuickPanelSoftKey(KeyEvent event) {
        if (!quickPanelVisible) return false;
        SharedPreferences keys = getSharedPreferences(SOFTKEY_PREFS, MODE_PRIVATE);
        int boundCode = keys.getInt("right_key_code", Integer.MIN_VALUE);

        // Once either softkey has been recognized on DOWN, consume its matching UP
        // even if QINS firmware changes/omits the scan code or the panel just closed.
        if (rightSoftKeyGestureActive && event.getAction() == KeyEvent.ACTION_UP &&
                (event.getKeyCode() == boundCode || isBoundRightSoftKey(event))) {
            rightSoftKeyGestureActive = false;
            return true;
        }
        if (leftSoftKeyGestureActive && event.getAction() == KeyEvent.ACTION_UP &&
                isLeftSoftKey(event)) {
            leftSoftKeyGestureActive = false;
            return true;
        }

        boolean rightKey = isBoundRightSoftKey(event);
        boolean leftKey = !rightKey && isLeftSoftKey(event);
        if (!rightKey && !leftKey) return false;
        if (event.getAction() == KeyEvent.ACTION_DOWN && event.getRepeatCount() == 0) {
            if (!quickPanelExpanded) {
                if (rightKey) {
                    rightSoftKeyGestureActive = true;
                    closeQuickPanelAnimated(new Runnable() {
                        @Override public void run() { showHome(false); }
                    });
                } else {
                    leftSoftKeyGestureActive = true;
                    quickPanelPage = 1;
                    showQuickPanel(false);
                }
            } else if (rightKey) {
                rightSoftKeyGestureActive = true;
                // Controls -> Home; Notifications -> Controls.
                if (quickPanelPage == 0) {
                    closeQuickPanelAnimated(new Runnable() {
                        @Override public void run() { showHome(false); }
                    });
                } else switchQuickPanelPage(0);
            } else {
                leftSoftKeyGestureActive = true;
                // Controls -> Notifications; Notifications -> Home.
                if (quickPanelPage == 0) switchQuickPanelPage(1);
                else {
                    closeQuickPanelAnimated(new Runnable() {
                        @Override public void run() { showHome(false); }
                    });
                }
            }
        }
        // Consume DOWN and UP so MENU/BACK soft keys cannot fall through to Android.
        return true;
    }

    @Override public boolean dispatchKeyEvent(KeyEvent event) {
        if (screenSleepCurtain != null) {
            if (event.getAction() == KeyEvent.ACTION_DOWN && event.getKeyCode() != KeyEvent.KEYCODE_ENDCALL) {
                dismissScreenSleepCurtain();
            }
            return true;
        }
        if (flashlightScreenOverlay != null) {
            if (event.getAction() == KeyEvent.ACTION_DOWN) {
                closeScreenFlashlight();
                return true;
            }
            return true;
        }
        // On Qin 1s+, short-pressing the Red Hang-Up key (KEYCODE_ENDCALL) on the Home screen
        // turns off / dims the screen. Long-press is NEVER intercepted so the Power-Off menu works,
        // and calls are NEVER intercepted when TelephonyManager is not idle.
        if (event.getKeyCode() == KeyEvent.KEYCODE_ENDCALL && isPhoneIdle()) {
            if (event.getAction() == KeyEvent.ACTION_DOWN) {
                if (event.getRepeatCount() == 0) {
                    endCallDownPending = true;
                    return true;
                }
                endCallDownPending = false;
                return super.dispatchKeyEvent(event);
            }
            if (event.getAction() == KeyEvent.ACTION_UP && endCallDownPending) {
                endCallDownPending = false;
                boolean shortPress = !event.isCanceled()
                        && (event.getEventTime() - event.getDownTime()) < 650L;
                if (shortPress) {
                    if (isCurrentlyCleanHome()) {
                        sleepScreenFromHome();
                    } else {
                        if (edgePanelOverlay != null) closeEdgePanel();
                        if (folderOverlay != null) closeHomeFolder();
                        editMode = false;
                        selectedHomeIndex = -1;
                        quickPanelVisible = false;
                        quickPanelExpanded = false;
                        drawerVisible = false;
                        showHome(false);
                    }
                    return true;
                }
            }
        }
        // Explicit deterministic D-pad navigation for Compact Quick Settings so focus
        // never leaks onto Home views behind the overlay and DOWN reliably expands it.
        if (edgePanelOverlay == null && quickPanelVisible && !quickPanelExpanded &&
                compactPanelView != null && !compactQuickTiles.isEmpty()) {
            int code = event.getKeyCode();
            if (code == KeyEvent.KEYCODE_DPAD_LEFT || code == KeyEvent.KEYCODE_DPAD_RIGHT) {
                if (event.getAction() == KeyEvent.ACTION_DOWN) {
                    int delta = (code == KeyEvent.KEYCODE_DPAD_RIGHT) ? 1 : -1;
                    compactFocusIndex = clamp(compactFocusIndex + delta, 0, compactQuickTiles.size() - 1);
                    compactQuickTiles.get(compactFocusIndex).requestFocus();
                    updateCompactFocusReadout();
                }
                return true;
            }
            if (code == KeyEvent.KEYCODE_DPAD_DOWN) {
                if (event.getAction() == KeyEvent.ACTION_DOWN && event.getRepeatCount() == 0) {
                    showQuickPanel(true);
                }
                return true;
            }
            if (code == KeyEvent.KEYCODE_DPAD_UP) {
                if (event.getAction() == KeyEvent.ACTION_DOWN && event.getRepeatCount() == 0) {
                    closeQuickPanelAnimated(new Runnable() {
                        @Override public void run() { showHome(false); }
                    });
                }
                return true;
            }
        }
        if (quickPanelVisible && quickPanelExpanded && quickPanelScrollView != null &&
                ThemeManager.APPEARANCE_NOTHING.equals(appearance().id) &&
                event.getAction() == KeyEvent.ACTION_DOWN &&
                (event.getKeyCode() == KeyEvent.KEYCODE_DPAD_DOWN || event.getKeyCode() == KeyEvent.KEYCODE_DPAD_UP)) {
            View focused = getCurrentFocus();
            int direction = event.getKeyCode() == KeyEvent.KEYCODE_DPAD_DOWN ? View.FOCUS_DOWN : View.FOCUS_UP;
            // The Nothing vertical sliders own Up/Down for level changes. The rest
            // of the panel keeps normal D-pad scrolling behavior.
            if (!(focused instanceof NothingPillSlider) &&
                    !QinsuiQuickSettingsManager.isVerticalSlider(focused)) {
                View nextFocus = focused == null ? null : focused.focusSearch(direction);
                if (nextFocus == null || !isDescendantOf(nextFocus, quickPanelScrollView)) {
                    quickPanelScrollView.smoothScrollBy(0, direction == View.FOCUS_DOWN ? dp(76) : -dp(76));
                    return true;
                }
            }
        }
        if (drawerTriggerKeyActive && event.getAction() == KeyEvent.ACTION_UP) {
            drawerTriggerKeyActive = false;
            return true;
        }
        if (rightSoftKeyGestureActive && event.getAction() == KeyEvent.ACTION_UP) {
            // Consume the matching release even if the firmware changes its key code on UP.
            rightSoftKeyGestureActive = false;
            return true;
        }
        if (leftSoftKeyGestureActive && event.getAction() == KeyEvent.ACTION_UP) {
            leftSoftKeyGestureActive = false;
            return true;
        }
        View focusedForCenter = getCurrentFocus();
        Object centerTag = focusedForCenter == null ? null : focusedForCenter.getTag();
        if (!quickPanelVisible && !drawerVisible && "home:drawer-trigger".equals(centerTag) &&
                (isSelectKey(event.getKeyCode()) || event.getKeyCode() == KeyEvent.KEYCODE_MENU ||
                 event.getKeyCode() == KeyEvent.KEYCODE_F1)) {
            if (event.getAction() == KeyEvent.ACTION_DOWN && event.getRepeatCount() == 0) {
                drawerTriggerKeyActive = true;
                drawerSearchQuery = "";
                drawerPage = 0;
                showDrawer(false);
            }
            return true;
        }
        if (event.getAction() == KeyEvent.ACTION_DOWN && event.getRepeatCount() == 0 &&
                awaitingRightKeyBind) {
            int keyCode = event.getKeyCode();
            if (keyCode != KeyEvent.KEYCODE_VOLUME_UP && keyCode != KeyEvent.KEYCODE_VOLUME_DOWN) {
                getSharedPreferences(SOFTKEY_PREFS, MODE_PRIVATE).edit()
                        .putInt("right_key_code", keyCode)
                        .putInt("right_key_scan", event.getScanCode()).commit();
                awaitingRightKeyBind = false;
                android.widget.Toast.makeText(this, R.string.launcher_upper_right_key_saved, android.widget.Toast.LENGTH_SHORT).show();
                quickPanelPage = 0;
                showQuickPanel(true);
                return true;
            }
        }
        SharedPreferences edgePrefs = getSharedPreferences("qins_edge_panel", MODE_PRIVATE);
        if (edgePanelOverlay != null) {
            if (isBoundRightSoftKey(event) && event.getAction() == KeyEvent.ACTION_DOWN &&
                    event.getRepeatCount() == 0) {
                rightSoftKeyGestureActive = true;
                closeEdgePanel();
                return true;
            }
            if (event.getKeyCode() == KeyEvent.KEYCODE_BACK) {
                if (event.getAction() == KeyEvent.ACTION_DOWN && event.getRepeatCount() == 0) closeEdgePanel();
                return true;
            }
            if (event.getAction() == KeyEvent.ACTION_DOWN &&
                    (event.getKeyCode() == KeyEvent.KEYCODE_DPAD_DOWN ||
                     event.getKeyCode() == KeyEvent.KEYCODE_DPAD_UP)) {
                int direction = event.getKeyCode() == KeyEvent.KEYCODE_DPAD_DOWN ? 1 : -1;
                if (event.getRepeatCount() == 0) {
                    moveEdgePanelFocus(direction);
                } else if (edgePanelScrollView != null) {
                    edgePanelScrollView.smoothScrollBy(0, direction * dp(88));
                }
                return true;
            }
            if (event.getKeyCode() == KeyEvent.KEYCODE_DPAD_LEFT ||
                    event.getKeyCode() == KeyEvent.KEYCODE_DPAD_RIGHT ||
                    event.getKeyCode() == KeyEvent.KEYCODE_DPAD_DOWN ||
                    event.getKeyCode() == KeyEvent.KEYCODE_DPAD_UP) return true;
        }
        if (ThemeManager.isModernUiEnabled(this) &&
                !quickPanelVisible && !drawerVisible && !editMode && folderOverlay == null &&
                edgePrefs.getBoolean("enabled", true) && isBoundRightSoftKey(event)) {
            if (event.getAction() == KeyEvent.ACTION_DOWN && event.getRepeatCount() == 0) {
                rightSoftKeyGestureActive = true;
                showEdgePanel();
            }
            return true;
        }
        if (handleExpandedQuickPanelSoftKey(event)) return true;
        return super.dispatchKeyEvent(event);
    }

    @Override public boolean onKeyDown(int keyCode, KeyEvent event) {
        View currentFocus = getCurrentFocus();
        Object currentTag = currentFocus == null ? null : currentFocus.getTag();
        // The centre hardware key on QINS devices may be reported as MENU/F1,
        // not DPAD_CENTER. Treat it as the app-drawer action while the spacer is focused.
        if (!quickPanelVisible && !drawerVisible && "home:drawer-trigger".equals(currentTag) &&
                (keyCode == KeyEvent.KEYCODE_MENU || keyCode == KeyEvent.KEYCODE_F1)) {
            if (event.getRepeatCount() == 0) {
                drawerTriggerKeyActive = true;
                showDrawer(false);
            }
            return true;
        }
        if (drawerVisible && !quickPanelVisible) {
            int digit = digitFromKeyCode(keyCode);
            if (digit >= 0) {
                drawerSearchQuery += String.valueOf(digit);
                drawerPage = 0;
                showDrawer(pinSelectionMode);
                return true;
            }
            if (keyCode == KeyEvent.KEYCODE_DEL || keyCode == KeyEvent.KEYCODE_FORWARD_DEL) {
                if (drawerSearchQuery.length() > 0) {
                    drawerSearchQuery = drawerSearchQuery.substring(0, drawerSearchQuery.length() - 1);
                    drawerPage = 0;
                    showDrawer(pinSelectionMode);
                } else showDrawer(pinSelectionMode);
                return true;
            }
        }
        if (!drawerVisible && !quickPanelVisible && !editMode && folderOverlay == null &&
                event.getRepeatCount() == 0) {
            int dialDigit = digitFromKeyCode(keyCode);
            if (dialDigit >= 0) {
                openDialer(String.valueOf(dialDigit));
                return true;
            }
            if (keyCode == KeyEvent.KEYCODE_STAR) {
                openDialer("*");
                return true;
            }
            if (keyCode == KeyEvent.KEYCODE_POUND) {
                openDialer("#");
                return true;
            }
        }
        if (isSelectKey(keyCode) || (isWidgetCardDescendant(getCurrentFocus()) &&
                (keyCode == KeyEvent.KEYCODE_MENU || keyCode == KeyEvent.KEYCODE_F1))) {
            View focused = getCurrentFocus();
            if (focused != null && "home:drawer-trigger".equals(focused.getTag())) {
                if (event.getRepeatCount() == 0) {
                    pendingSelectView = focused;
                    longPressPerformed = false;
                    event.startTracking();
                    return true;
                }
            }
            if (focused != null && (isWidgetCardDescendant(focused) ||
                    (focused.getTag() instanceof String && isLongPressTargetTag((String) focused.getTag())))) {
                if (event.getRepeatCount() == 0) {
                    pendingSelectView = focused;
                    longPressPerformed = false;
                    event.startTracking();
                    return true;
                }
                if (!longPressPerformed && (event.isLongPress() || event.getRepeatCount() >= 1)) {
                    longPressPerformed = performLongPressAction(pendingSelectView);
                }
                return true;
            }
        }
        if (keyCode == KeyEvent.KEYCODE_SOFT_LEFT && event.getRepeatCount() == 0) {
            openDialer();
            return true;
        }
        if (keyCode == KeyEvent.KEYCODE_SOFT_RIGHT && event.getRepeatCount() == 0) {
            drawerSearchQuery = "";
            drawerPage = 0;
            showDrawer(false);
            return true;
        }
        if (keyCode == KeyEvent.KEYCODE_CALL && event.getRepeatCount() == 0) {
            openDialer();
            return true;
        }
        if (keyCode == KeyEvent.KEYCODE_MENU && event.getRepeatCount() == 0) {
            // QINS firmware reports the left upper hardware key as MENU.
            // Never launch the developer Studio from a physical soft key.
            drawerSearchQuery = "";
            drawerPage = 0;
            showDrawer(false);
            return true;
        }
        // Keep Home vertical focus predictable:
        // topBar <-> clock <-> widget-info <-> widget-btns <-> [drawer-trigger gap] <-> apps -> Quick Settings.
        if (keyCode == KeyEvent.KEYCODE_DPAD_UP && event.getRepeatCount() == 0 &&
                !quickPanelVisible && !drawerVisible && !editMode && folderOverlay == null) {
            boolean onAppOrDot = currentTag instanceof String &&
                    ((((String) currentTag).startsWith("home:") &&
                      !"home:clock".equals(currentTag) &&
                      !"home:drawer-trigger".equals(currentTag) &&
                      !((String) currentTag).startsWith("home:widget-")) ||
                     ((String) currentTag).startsWith("page-dot:"));
            if (onAppOrDot) {
                if (focusHomeDrawerTrigger()) return true;
                View playBtn = findHomeWidgetPlayButton();
                if (playBtn != null) { playBtn.requestFocus(); return true; }
                View widget = findHomeWidgetFocusTarget();
                if (widget != null) { widget.requestFocus(); return true; }
                if (clockView != null && clockView.isFocusable()) { clockView.requestFocus(); return true; }
            } else if ("home:drawer-trigger".equals(currentTag)) {
                View playBtn = findHomeWidgetPlayButton();
                if (playBtn != null) { playBtn.requestFocus(); return true; }
                View widget = findHomeWidgetFocusTarget();
                if (widget != null) { widget.requestFocus(); return true; }
                if (clockView != null && clockView.isFocusable()) { clockView.requestFocus(); return true; }
            } else if (currentTag instanceof String && ((String) currentTag).startsWith("home:widget-btn:")) {
                View info = findHomeWidgetFocusTarget();
                if (info != null) { info.requestFocus(); return true; }
                if (clockView != null && clockView.isFocusable()) { clockView.requestFocus(); return true; }
            } else if (isWidgetCardDescendant(currentFocus)) {
                if (clockView != null && clockView.isFocusable()) { clockView.requestFocus(); return true; }
            } else if ("home:clock".equals(currentTag)) {
                if (themeButton != null && themeButton.isFocusable()) { themeButton.requestFocus(); return true; }
            }
        }
        if (keyCode == KeyEvent.KEYCODE_DPAD_DOWN && event.getRepeatCount() == 0 &&
                !drawerVisible && !editMode && folderOverlay == null) {
            if (!quickPanelVisible) {
                boolean onTopBar = currentFocus == themeButton ||
                        currentFocus == wallpaperButton ||
                        currentFocus == settingsButton ||
                        currentFocus == appsNavButton;
                if (onTopBar) {
                    if (clockView != null && clockView.isFocusable()) { clockView.requestFocus(); return true; }
                    View widget = findHomeWidgetFocusTarget();
                    if (widget != null) { widget.requestFocus(); return true; }
                    if (focusHomeDrawerTrigger()) return true;
                    if (focusFirstHomeApp()) return true;
                }
                if ("home:clock".equals(currentTag)) {
                    View widget = findHomeWidgetFocusTarget();
                    if (widget != null) { widget.requestFocus(); return true; }
                    if (focusHomeDrawerTrigger()) return true;
                    if (focusFirstHomeApp()) return true;
                }
                if ("home:widget-info".equals(currentTag)) {
                    View playBtn = findHomeWidgetPlayButton();
                    if (playBtn != null) { playBtn.requestFocus(); return true; }
                    if (focusHomeDrawerTrigger()) return true;
                    if (focusFirstHomeApp()) return true;
                }
                if (isWidgetCardDescendant(currentFocus)) {
                    if (focusHomeDrawerTrigger()) return true;
                    if (focusFirstHomeApp()) return true;
                }
                if ("home:drawer-trigger".equals(currentTag)) {
                    if (focusFirstHomeApp()) return true;
                    showCompactQuickPanel(true);
                    return true;
                }
                showCompactQuickPanel(true);
                return true;
            }
            if (!quickPanelExpanded) {
                showQuickPanel(true);
                return true;
            }
        }
        if (keyCode == KeyEvent.KEYCODE_BACK) {
            if (folderOverlay != null) {
                closeHomeFolder();
                return true;
            }
            if (drawerVisible && drawerSearchQuery.length() > 0) {
                drawerSearchQuery = drawerSearchQuery.substring(0, drawerSearchQuery.length() - 1);
                drawerPage = 0;
                showDrawer(pinSelectionMode);
                return true;
            }
            if (editMode) {
                editMode = false;
                selectedHomeIndex = -1;
                showHome(false);
                return true;
            }
            if (quickPanelVisible && quickPanelExpanded) {
                if (quickPanelPage == 1) switchQuickPanelPage(0);
                else closeQuickPanelAnimated(new Runnable() {
                    @Override public void run() { showCompactQuickPanel(true); }
                });
                return true;
            }
            if (quickPanelVisible) {
                closeQuickPanelAnimated(new Runnable() {
                    @Override public void run() { showHome(false); }
                });
                return true;
            }
            if (drawerVisible) {
                showHome(false);
                return true;
            }
        }
        if (!quickPanelVisible && !drawerVisible && (keyCode == KeyEvent.KEYCODE_DPAD_LEFT ||
                keyCode == KeyEvent.KEYCODE_DPAD_RIGHT)) {
            View focused = getCurrentFocus();
            Object tag = focused == null ? null : focused.getTag();
            boolean rtl = isRtlLayout();
            if ("home:drawer-trigger".equals(tag) &&
                    (keyCode == KeyEvent.KEYCODE_DPAD_LEFT || keyCode == KeyEvent.KEYCODE_DPAD_RIGHT) &&
                    appRow != null && appRow.getVisibility() == View.VISIBLE && appRow.getChildCount() > 0) {
                boolean physicalLeft = keyCode == KeyEvent.KEYCODE_DPAD_LEFT;
                int edge = 0;
                for (int i = 1; i < appRow.getChildCount(); i++) {
                    View candidate = appRow.getChildAt(i);
                    View current = appRow.getChildAt(edge);
                    if (physicalLeft ? candidate.getLeft() < current.getLeft() :
                            candidate.getRight() > current.getRight()) {
                        edge = i;
                    }
                }
                appRow.getChildAt(edge).requestFocus();
                return true;
            }
            if (tag instanceof String && ((String) tag).startsWith("page-dot:")) {
                int delta = keyCode == KeyEvent.KEYCODE_DPAD_LEFT ? (rtl ? 1 : -1) : (rtl ? -1 : 1);
                int target = page + delta;
                if (target >= 0 && target < pageCount()) {
                    page = target;
                    editMode = false;
                    showHome(false);
                    focusPageDot(target);
                }
                return true;
            }
            if (tag instanceof String && ((String) tag).startsWith("home:widget-btn:")) {
                try {
                    int idx = Integer.parseInt(((String) tag).substring("home:widget-btn:".length()));
                    int nextIdx = keyCode == KeyEvent.KEYCODE_DPAD_LEFT ? Math.max(0, idx - 1) : Math.min(2, idx + 1);
                    View nextBtn = findViewByTagRecursive(homeWidgetArea, "home:widget-btn:" + nextIdx);
                    if (nextBtn != null && nextBtn.isFocusable()) nextBtn.requestFocus();
                    return true;
                } catch (NumberFormatException ignored) { return true; }
            }
            if ("home:widget-info".equals(tag)) {
                List<NotificationBridgeService.NotificationItem> all = NotificationBridgeService.snapshot();
                int count = 0;
                for (NotificationBridgeService.NotificationItem x : all) if (x.missedCall || x.media) count++;
                if (keyCode == KeyEvent.KEYCODE_DPAD_RIGHT && count > 1) {
                    homeWidgetIndex = (homeWidgetIndex + 1) % count;
                    refreshHomeWidget();
                }
                return true;
            }
            if (tag instanceof String && ((String) tag).startsWith("home:")) {
                try {
                    int index = Integer.parseInt(((String) tag).substring(5));
                    if (editMode) {
                        int logicalDelta = keyCode == KeyEvent.KEYCODE_DPAD_LEFT ? (rtl ? 1 : -1) :
                                (rtl ? -1 : 1);
                        moveSelectedApp(logicalDelta);
                        return true;
                    }
                    if (appRow != null && appRow.getChildCount() > 0) {
                        int leftmost = 0;
                        int rightmost = 0;
                        for (int i = 1; i < appRow.getChildCount(); i++) {
                            if (appRow.getChildAt(i).getLeft() < appRow.getChildAt(leftmost).getLeft()) leftmost = i;
                            if (appRow.getChildAt(i).getRight() > appRow.getChildAt(rightmost).getRight()) rightmost = i;
                        }
                        int slot = index % APPS_PER_PAGE;
                        if (keyCode == KeyEvent.KEYCODE_DPAD_LEFT && slot == leftmost) {
                            int delta = rtl ? 1 : -1;
                            if (page + delta >= 0 && page + delta < pageCount()) {
                                changePage(delta, rtl ? 0 : APPS_PER_PAGE - 1);
                            }
                            return true;
                        }
                        if (keyCode == KeyEvent.KEYCODE_DPAD_RIGHT && slot == rightmost) {
                            int delta = rtl ? -1 : 1;
                            if (page + delta >= 0 && page + delta < pageCount()) {
                                changePage(delta, rtl ? APPS_PER_PAGE - 1 : 0);
                            }
                            return true;
                        }
                    }
                } catch (NumberFormatException ignored) { }
            }
        }
        return super.onKeyDown(keyCode, event);
    }

    @Override public boolean onKeyUp(int keyCode, KeyEvent event) {
        if ((isSelectKey(keyCode) || isWidgetLongPressKey(keyCode)) && pendingSelectView != null) {
            View target = pendingSelectView;
            pendingSelectView = null;
            if (!longPressPerformed) target.performClick();
            longPressPerformed = false;
            return true;
        }
        return super.onKeyUp(keyCode, event);
    }

    @Override public void onBackPressed() {
        if (flashlightScreenOverlay != null) {
            closeScreenFlashlight();
        } else if (folderOverlay != null) {
            closeHomeFolder();
        } else if (editMode) {
            editMode = false;
            selectedHomeIndex = -1;
            showHome(false);
        } else if (quickPanelVisible && quickPanelExpanded) {
            if (quickPanelPage == 1) switchQuickPanelPage(0);
            else closeQuickPanelAnimated(new Runnable() {
                @Override public void run() { showCompactQuickPanel(true); }
            });
        } else if (quickPanelVisible) {
            closeQuickPanelAnimated(new Runnable() {
                @Override public void run() { showHome(false); }
            });
        } else if (drawerVisible) {
            showHome(false);
        }
    }
}