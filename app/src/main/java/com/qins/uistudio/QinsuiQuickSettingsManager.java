package com.qins.uistudio;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.media.AudioManager;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewParent;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.List;
import java.util.Locale;

/**
 * Three OEM-inspired Quick Settings layouts for the 240x320 QINS display.
 * Pure framework widgets and Java; safe for Android 4.4 / API 19.
 * All system state is read from QuickSettingsController, never guessed.
 */
public final class QinsuiQuickSettingsManager {
    public enum ThemeType { ANDROID_17, ONE_UI_8, NOTHING_OS_5 }

    public interface Listener {
        void onAction(String action);
        void onLongAction(String action);
        void onSwitchTilePage(int nextPage);
        void onOpenNotifications();
    }

    private final Context context;
    private final QuickSettingsController controller;
    private final Listener listener;
    private final AudioManager audio;
    private String visualStyle = "galaxy";
    private boolean flashlightOn;
    private int tilePage = 0;
    private float vScale = 1f;
    private OemPalette pal;

    // Android 17 / Pixel Dark palette (forest dark base, soft mint active, dark olive inactive)
    private static final int FOREST = Color.rgb(14, 20, 17);
    private static final int FOREST_CARD = Color.rgb(24, 33, 27);
    private static final int MINT = Color.rgb(191, 239, 208);
    private static final int MINT_FOCUS = Color.rgb(225, 250, 235);
    private static final int FOREST_INACTIVE = Color.rgb(36, 46, 39);
    private static final int FOREST_LIGHT_TEXT = Color.rgb(220, 232, 223);
    private static final int FOREST_MUTED = Color.rgb(154, 176, 161);
    private static final int FOREST_BORDER = Color.rgb(51, 67, 56);
    private static final int FOREST_RAIL = Color.rgb(96, 120, 104);

    // Android 17 / Pixel Light palette (soft sage canvas, rich emerald-sage active, tonal sage inactive)
    private static final int PIXEL_LIGHT_BG = Color.rgb(239, 244, 238);
    private static final int PIXEL_LIGHT_CARD = Color.rgb(255, 255, 255);
    private static final int PIXEL_LIGHT_INACTIVE = Color.rgb(220, 231, 220);
    private static final int PIXEL_LIGHT_ACTIVE = Color.rgb(46, 125, 91);
    private static final int PIXEL_LIGHT_FOCUS = Color.rgb(27, 94, 66);
    private static final int PIXEL_LIGHT_TEXT = Color.rgb(22, 35, 28);
    private static final int PIXEL_LIGHT_MUTED = Color.rgb(85, 107, 94);
    private static final int PIXEL_LIGHT_BORDER = Color.rgb(199, 214, 200);
    private static final int PIXEL_LIGHT_RAIL = Color.rgb(150, 178, 156);

    // One UI 8 / Samsung Dark palette (pure OLED black base, neutral dark charcoal cards, Samsung Blue active)
    private static final int ONE_UI_DARK_BG = Color.BLACK;
    private static final int ONE_UI_DARK_CARD = Color.rgb(23, 24, 27);
    private static final int ONE_UI_DARK_PILL_INACTIVE = Color.rgb(30, 31, 35);
    private static final int ONE_UI_DARK_TILE_INACTIVE = Color.rgb(44, 46, 52);
    private static final int ONE_UI_DARK_TRACK = Color.rgb(38, 40, 46);
    private static final int ONE_UI_ACTIVE = Color.rgb(59, 130, 246);
    private static final int BLUE = Color.rgb(96, 165, 250);
    private static final int ONE_UI_BLUE_BADGE = Color.rgb(37, 99, 235);
    private static final int ONE_UI_MUTED = Color.rgb(160, 164, 172);
    private static final int ONE_UI_BORDER = Color.rgb(46, 48, 54);
    private static final int WHITE = Color.rgb(248, 250, 252);

    // One UI 8 / Samsung Light palette (cool ice-gray canvas, white 4x2 card, signature One UI blue active)
    private static final int ONE_UI_LIGHT_BG = Color.rgb(239, 243, 249);
    private static final int ONE_UI_LIGHT_CARD = Color.rgb(255, 255, 255);
    private static final int ONE_UI_LIGHT_PILL_INACTIVE = Color.rgb(255, 255, 255);
    private static final int ONE_UI_LIGHT_TILE_INACTIVE = Color.rgb(227, 233, 243);
    private static final int ONE_UI_LIGHT_ACTIVE = Color.rgb(47, 111, 228);
    private static final int ONE_UI_LIGHT_FOCUS = Color.rgb(29, 92, 209);
    private static final int ONE_UI_LIGHT_TEXT = Color.rgb(20, 27, 41);
    private static final int ONE_UI_LIGHT_MUTED = Color.rgb(94, 109, 133);
    private static final int ONE_UI_LIGHT_BORDER = Color.rgb(209, 219, 233);
    private static final int ONE_UI_LIGHT_TRACK = Color.rgb(216, 226, 240);

    // Nothing OS 5 palette (strictly OLED Dark Mode only: pure black, charcoal cards, crisp white active, red accent)
    private static final int NOTHING_BLACK = Color.BLACK;
    private static final int NOTHING_CARD = Color.rgb(24, 24, 27);
    private static final int NOTHING_TILE_INACTIVE = Color.rgb(30, 30, 34);
    private static final int NOTHING_ACTIVE = Color.rgb(240, 240, 237);
    private static final int NOTHING_MUTED = Color.rgb(158, 158, 164);
    private static final int NOTHING_BORDER = Color.rgb(50, 50, 56);
    private static final int RED = Color.rgb(215, 25, 33);

    private static final int PIXEL_SLIDER_DP = 40;
    private static final int ONE_UI_SLIDER_DP = 46;
    private static final int NOTHING_MIDDLE_MIN_HEIGHT_DP = 176;

    /** Shared OEM Quick Settings palette used by expanded shade, compact shade, notifications, editor preview and edge bar. */
    public static final class OemPalette {
        public final ThemeType theme;
        public final boolean dark;
        public final int bg;
        public final int scrimBg;
        public final int card;
        public final int tileInactive;
        public final int tileActive;
        public final int pillInactive;
        public final int sliderTrack;
        public final int sliderRail;
        public final int badgeBg;
        public final int trackDot;
        public final int fillDot;
        public final int accent;
        public final int focus;
        public final int text;
        public final int textOnActive;
        public final int muted;
        public final int border;
        public final boolean mono;
        public final boolean hasCustomAccent;

        OemPalette(ThemeType theme, boolean dark, int bg, int scrimBg, int card,
                   int tileInactive, int tileActive, int pillInactive,
                   int sliderTrack, int sliderRail, int badgeBg, int trackDot, int fillDot,
                   int accent, int focus, int text, int textOnActive, int muted, int border,
                   boolean mono, boolean hasCustomAccent) {
            this.theme = theme;
            this.dark = dark;
            this.bg = bg;
            this.scrimBg = scrimBg;
            this.card = card;
            this.tileInactive = tileInactive;
            this.tileActive = tileActive;
            this.pillInactive = pillInactive;
            this.sliderTrack = sliderTrack;
            this.sliderRail = sliderRail;
            this.badgeBg = badgeBg;
            this.trackDot = trackDot;
            this.fillDot = fillDot;
            this.accent = accent;
            this.focus = focus;
            this.text = text;
            this.textOnActive = textOnActive;
            this.muted = muted;
            this.border = border;
            this.mono = mono;
            this.hasCustomAccent = hasCustomAccent;
        }

        public static ThemeType themeForAppearanceId(String appearanceId) {
            if (ThemeManager.APPEARANCE_NOTHING.equals(appearanceId)) return ThemeType.NOTHING_OS_5;
            if (ThemeManager.APPEARANCE_GALAXY.equals(appearanceId)) return ThemeType.ONE_UI_8;
            return ThemeType.ANDROID_17;
        }

        public static OemPalette forContext(Context context, String appearanceId) {
            OemPalette base = forTheme(themeForAppearanceId(appearanceId),
                    ThemeManager.isEffectiveDarkMode(context, appearanceId));
            if (context == null || appearanceId == null || !ThemeManager.isModernUiEnabled(context)) {
                return base;
            }
            boolean hasFocus = ThemeManager.hasCustomColor(context, appearanceId, "focus");
            boolean hasAccent = ThemeManager.hasCustomColor(context, appearanceId, "accent");
            boolean hasSurface = ThemeManager.hasCustomColor(context, appearanceId, "surface");
            boolean hasBg = ThemeManager.hasCustomColor(context, appearanceId, "background");
            boolean hasText = ThemeManager.hasCustomColor(context, appearanceId, "text");
            if (!hasFocus && !hasAccent && !hasSurface && !hasBg && !hasText) return base;

            int focus = hasFocus ? ThemeManager.getCustomColor(context, appearanceId, "focus", base.focus) : base.focus;
            int accent = hasAccent ? ThemeManager.getCustomColor(context, appearanceId, "accent", base.accent) : base.accent;
            int tileActive = hasAccent ? accent : base.tileActive;
            int textOnActive = hasAccent
                    ? (ThemeManager.isColorLight(tileActive) ? Color.rgb(18, 20, 24) : WHITE)
                    : base.textOnActive;
            int card = hasSurface ? ThemeManager.getCustomColor(context, appearanceId, "surface", base.card) : base.card;
            int bg = hasBg ? ThemeManager.getCustomColor(context, appearanceId, "background", base.bg) : base.bg;
            int scrimBg = hasBg ? ((bg & 0x00FFFFFF) | 0xF5000000) : base.scrimBg;
            int text = hasText ? ThemeManager.getCustomColor(context, appearanceId, "text", base.text) : base.text;
            int tileInactive = hasSurface ? shiftColor(card, base.dark ? 14 : -12) : base.tileInactive;
            int border = hasSurface ? shiftColor(card, base.dark ? 28 : -24) : base.border;

            return new OemPalette(base.theme, base.dark, bg, scrimBg, card,
                    tileInactive, tileActive, hasSurface ? tileInactive : base.pillInactive,
                    base.sliderTrack, base.sliderRail, base.badgeBg, base.trackDot, base.fillDot,
                    accent, focus, text, textOnActive, base.muted, border, base.mono, hasAccent);
        }

        private static int shiftColor(int c, int delta) {
            int r = Math.max(0, Math.min(255, Color.red(c) + delta));
            int g = Math.max(0, Math.min(255, Color.green(c) + delta));
            int b = Math.max(0, Math.min(255, Color.blue(c) + delta));
            return Color.argb(Color.alpha(c), r, g, b);
        }

        public static OemPalette forAppearanceId(String appearanceId) {
            return forTheme(themeForAppearanceId(appearanceId), true);
        }

        public static OemPalette forAppearanceId(String appearanceId, boolean dark) {
            return forTheme(themeForAppearanceId(appearanceId), dark);
        }

        public static OemPalette forTheme(ThemeType theme) {
            return forTheme(theme, true);
        }

        public static OemPalette forTheme(ThemeType theme, boolean dark) {
            if (theme == ThemeType.NOTHING_OS_5) {
                // Nothing OS 3 stays strictly OLED Dark Mode (no light/white mode).
                return new OemPalette(theme, true, NOTHING_BLACK, 0xF5000000, NOTHING_CARD,
                        NOTHING_TILE_INACTIVE, NOTHING_ACTIVE, NOTHING_CARD,
                        Color.rgb(26, 26, 30), Color.rgb(60, 60, 66), NOTHING_CARD,
                        Color.rgb(60, 60, 66), Color.rgb(38, 38, 42),
                        RED, RED, WHITE, Color.rgb(16, 17, 19), NOTHING_MUTED, NOTHING_BORDER, true, false);
            }
            if (theme == ThemeType.ONE_UI_8) {
                if (dark) {
                    return new OemPalette(theme, true, ONE_UI_DARK_BG, 0xF5000000, ONE_UI_DARK_CARD,
                            ONE_UI_DARK_TILE_INACTIVE, ONE_UI_ACTIVE, ONE_UI_DARK_PILL_INACTIVE,
                            Color.rgb(34, 36, 42), Color.rgb(58, 60, 68), ONE_UI_BLUE_BADGE,
                            0, 0, BLUE, BLUE, WHITE, WHITE, ONE_UI_MUTED, ONE_UI_BORDER, false, false);
                }
                return new OemPalette(theme, false, ONE_UI_LIGHT_BG, 0xF6EFF3F9, ONE_UI_LIGHT_CARD,
                        ONE_UI_LIGHT_TILE_INACTIVE, ONE_UI_LIGHT_ACTIVE, ONE_UI_LIGHT_PILL_INACTIVE,
                        ONE_UI_LIGHT_TRACK, ONE_UI_LIGHT_BORDER, ONE_UI_LIGHT_FOCUS,
                        0, 0, ONE_UI_LIGHT_ACTIVE, ONE_UI_LIGHT_FOCUS,
                        ONE_UI_LIGHT_TEXT, WHITE, ONE_UI_LIGHT_MUTED, ONE_UI_LIGHT_BORDER, false, false);
            }
            if (dark) {
                return new OemPalette(theme, true, FOREST, 0xF20E1411, FOREST_CARD,
                        FOREST_INACTIVE, MINT, FOREST_INACTIVE,
                        FOREST_INACTIVE, FOREST_RAIL, Color.rgb(52, 34, 38),
                        0, 0, MINT, MINT_FOCUS, FOREST_LIGHT_TEXT, FOREST, FOREST_MUTED, FOREST_BORDER, false, false);
            }
            return new OemPalette(theme, false, PIXEL_LIGHT_BG, 0xF5EFF4EE, PIXEL_LIGHT_CARD,
                    PIXEL_LIGHT_INACTIVE, PIXEL_LIGHT_ACTIVE, PIXEL_LIGHT_INACTIVE,
                    PIXEL_LIGHT_INACTIVE, PIXEL_LIGHT_RAIL, PIXEL_LIGHT_INACTIVE,
                    0, 0, PIXEL_LIGHT_ACTIVE, PIXEL_LIGHT_FOCUS,
                    PIXEL_LIGHT_TEXT, WHITE, PIXEL_LIGHT_MUTED, PIXEL_LIGHT_BORDER, false, false);
        }
    }

    public static int tilesPerPage(ThemeType theme) {
        return theme == ThemeType.NOTHING_OS_5 ? 4 : 8;
    }

    public static String[] defaultExpandedKeys(ThemeType theme) {
        if (theme == ThemeType.NOTHING_OS_5) {
            return new String[] {
                    // Page 1 (4 tiles)
                    "wifi", "bluetooth", "settings", "sound",
                    // Page 2 (4 tiles)
                    "flashlight", "hotspot", "dnd", "apps"
            };
        }
        if (theme == ThemeType.ONE_UI_8) {
            return new String[] {
                    // Page 1 (8 tiles)
                    "wifi", "clock", "notifications", "brightness",
                    "home", "sound", "apps", "settings",
                    // Page 2 (8 tiles)
                    "flashlight", "bluetooth", "hotspot", "dnd",
                    "location", "airplane", "media", "theme"
            };
        }
        return new String[] {
                // Page 1 (8 tiles)
                "wifi", "bluetooth", "clock", "location",
                "airplane", "brightness", "settings", "media",
                // Page 2 (8 tiles)
                "flashlight", "sound", "hotspot", "dnd",
                "notifications", "home", "apps", "theme"
        };
    }

    public QinsuiQuickSettingsManager(Context context, QuickSettingsController controller,
                                      Listener listener) {
        this.context = context;
        this.controller = controller;
        this.listener = listener;
        this.audio = (AudioManager) context.getSystemService(Context.AUDIO_SERVICE);
        float screenHDp = context.getResources().getDisplayMetrics().heightPixels /
                Math.max(0.5f, context.getResources().getDisplayMetrics().density);
        this.vScale = Math.max(0.75f, Math.min(1.0f, screenHDp / 420f));
    }

    public void setFlashlightActive(boolean active) {
        this.flashlightOn = active;
    }

    public void setTilePage(int page) {
        this.tilePage = Math.max(0, Math.min(1, page));
    }

    /** Returns true when the focused view owns DPAD_UP/DOWN for vertical level control. */
    public static boolean isVerticalSlider(View view) {
        return view instanceof DotSlider;
    }

    /** Returns true when the focused view owns DPAD_LEFT/RIGHT for horizontal level control. */
    public static boolean isHorizontalSlider(View view) {
        return view instanceof OemHorizontalSlider;
    }

    public View build(ThemeType theme) {
        return build(theme, null);
    }

    public View build(ThemeType theme, String[] customTileKeys) {
        LinearLayout root = new LinearLayout(context);
        root.setOrientation(LinearLayout.VERTICAL);
        // Full-height portrait composition: generous outer breathing room matching references.
        root.setPadding(dp(8), dp(sc(8)), dp(8), dp(sc(8)));
        root.setClipChildren(false);
        root.setClipToPadding(false);
        visualStyle = theme == ThemeType.NOTHING_OS_5 ? "nothing" :
                (theme == ThemeType.ANDROID_17 ? "pixel" : "galaxy");
        pal = OemPalette.forContext(context, visualStyle);
        String[] resolvedKeys = resolveTileKeys(theme, customTileKeys);
        try {
            if (theme == ThemeType.ANDROID_17) {
                root.setBackgroundColor(Color.TRANSPARENT);
                buildAndroid17(root, resolvedKeys);
            } else if (theme == ThemeType.ONE_UI_8) {
                root.setBackgroundColor(Color.TRANSPARENT);
                buildOneUI8(root, resolvedKeys);
            } else {
                root.setBackgroundColor(Color.TRANSPARENT);
                buildNothing(root, resolvedKeys);
            }
        } catch (RuntimeException layoutFailure) {
            root.removeAllViews();
            buildSafeFallback(root);
        }
        return root;
    }

    private int sc(int dpValue) {
        return Math.max(2, Math.round(dpValue * vScale));
    }

    private String[] resolveTileKeys(ThemeType theme, String[] customTileKeys) {
        String[] defaults = defaultExpandedKeys(theme);
        if (customTileKeys == null || customTileKeys.length == 0) return defaults;
        String[] out = new String[defaults.length];
        for (int i = 0; i < defaults.length; i++) {
            out[i] = (i < customTileKeys.length && customTileKeys[i] != null && customTileKeys[i].length() > 0)
                    ? customTileKeys[i] : defaults[i];
        }
        return out;
    }

    private boolean isActionActive(String action) {
        if ("wifi".equals(action)) return controller.isWifiEnabled();
        if ("bluetooth".equals(action)) return controller.isBluetoothEnabled();
        if ("sound".equals(action)) return controller.getRingerMode() == AudioManager.RINGER_MODE_NORMAL;
        if ("dnd".equals(action)) return controller.getRingerMode() == AudioManager.RINGER_MODE_SILENT;
        if ("flashlight".equals(action)) return flashlightOn;
        if ("dark_mode".equals(action)) return ThemeManager.isDarkMode(context);
        return false;
    }

    private boolean isHebrewLocale() {
        String lang = Locale.getDefault().getLanguage();
        return "iw".equals(lang) || "he".equals(lang);
    }

    private void applyBrightness(int value) {
        controller.setBrightnessPercent(value);
        if (listener != null) listener.onAction("brightness_applied:" + value);
    }

    private void addPagerDots(LinearLayout root, final int activeColor, final int inactiveColor,
                              int topMargin, int bottomMargin) {
        final LinearLayout dots = row();
        dots.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        dots.setGravity(Gravity.CENTER);
        dots.setPadding(dp(10), dp(2), dp(10), dp(2));
        dots.setTag("qs:pager-dots");
        dots.setFocusable(true);
        dots.setFocusableInTouchMode(false);
        dots.setClickable(true);
        dots.setContentDescription(isHebrewLocale()
                ? ("עמוד אריחים " + (tilePage + 1) + " מתוך 2")
                : ("Tile page " + (tilePage + 1) + " of 2"));

        TextView leftChev = new TextView(context);
        leftChev.setText("‹");
        leftChev.setTextSize(10);
        leftChev.setTextColor(tilePage > 0 ? activeColor : inactiveColor);
        leftChev.setIncludeFontPadding(false);
        LinearLayout.LayoutParams lcp = new LinearLayout.LayoutParams(-2, -2);
        lcp.rightMargin = dp(6);
        dots.addView(leftChev, lcp);

        for (int i = 0; i < 2; i++) {
            View dot = new View(context);
            boolean active = (i == tilePage);
            dot.setBackground(round(active ? activeColor : inactiveColor, 4, 0));
            LinearLayout.LayoutParams dpParams = new LinearLayout.LayoutParams(dp(active ? 14 : 6), dp(5));
            if (i > 0) dpParams.leftMargin = dp(5);
            dots.addView(dot, dpParams);
        }

        TextView rightChev = new TextView(context);
        rightChev.setText("›");
        rightChev.setTextSize(10);
        rightChev.setTextColor(tilePage < 1 ? activeColor : inactiveColor);
        rightChev.setIncludeFontPadding(false);
        LinearLayout.LayoutParams rcp = new LinearLayout.LayoutParams(-2, -2);
        rcp.leftMargin = dp(6);
        dots.addView(rightChev, rcp);

        dots.setOnFocusChangeListener(new View.OnFocusChangeListener() {
            @Override public void onFocusChange(View v, boolean focused) {
                v.setBackground(focused ? round(pal.card, 10, pal.focus) : null);
            }
        });
        dots.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (listener != null) listener.onSwitchTilePage(tilePage == 0 ? 1 : 0);
            }
        });
        dots.setOnKeyListener(new View.OnKeyListener() {
            @Override public boolean onKey(View v, int keyCode, KeyEvent event) {
                if (event.getAction() == KeyEvent.ACTION_DOWN) {
                    if (keyCode == KeyEvent.KEYCODE_DPAD_RIGHT && tilePage == 0) {
                        if (listener != null) listener.onSwitchTilePage(1);
                        return true;
                    }
                    if (keyCode == KeyEvent.KEYCODE_DPAD_LEFT && tilePage == 1) {
                        if (listener != null) listener.onSwitchTilePage(0);
                        return true;
                    }
                }
                return false;
            }
        });

        LinearLayout wrap = row();
        wrap.setGravity(Gravity.CENTER);
        wrap.addView(dots, new LinearLayout.LayoutParams(-2, dp(16)));
        add(root, wrap, -1, 16, 0, 0, topMargin, 0, bottomMargin);
    }

    private String shortLabel(String action) {
        boolean he = isHebrewLocale();
        if ("wifi".equals(action)) return "Wi-Fi";
        if ("bluetooth".equals(action)) return he ? "בלוטות'" : "BT";
        if ("sound".equals(action)) return he ? "קול" : "Sound";
        if ("flashlight".equals(action)) return he ? "פנס" : "Torch";
        if ("settings".equals(action)) return he ? "הגדרות" : "Settings";
        if ("clock".equals(action)) return he ? "שעון" : "Clock";
        if ("location".equals(action)) return he ? "מיקום" : "Location";
        if ("airplane".equals(action)) return he ? "טיסה" : "Flight";
        if ("brightness".equals(action)) return he ? "בהירות" : "Bright";
        if ("volume".equals(action)) return he ? "עוצמה" : "Volume";
        if ("media".equals(action)) return he ? "מוזיקה" : "Music";
        if ("notifications".equals(action)) return he ? "התראות" : "Alerts";
        if ("home".equals(action)) return he ? "בית" : "Home";
        if ("apps".equals(action)) return he ? "יישומים" : "Apps";
        if ("theme".equals(action)) return he ? "נושא" : "Theme";
        if ("hotspot".equals(action)) return he ? "נקודה" : "Hotspot";
        if ("dnd".equals(action)) return he ? "שקט" : "DND";
        if ("dark_mode".equals(action)) return he ? "כהה" : "Dark";
        return action;
    }

    private void animatePixelPress(final View target, final Runnable after) {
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

    private LinearLayout labeledCircleSlot(final String action, int slotIndex, int circleBg, int iconFg,
                                           int circleSizeDp, int focusStroke, boolean monoLabel,
                                           final boolean pixelBounce) {
        LinearLayout slot = new LinearLayout(context);
        slot.setOrientation(LinearLayout.VERTICAL);
        slot.setGravity(Gravity.CENTER_HORIZONTAL);
        View tile = circle(action, circleBg, iconFg, circleSizeDp, focusStroke);
        tile.setTag("quick:" + action + "#grid" + slotIndex);
        tile.setContentDescription(shortLabel(action));
        tile.setClickable(true);
        tile.setLongClickable(true);
        tile.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (pixelBounce) {
                    animatePixelPress(v, new Runnable() {
                        @Override public void run() { dispatch(action); }
                    });
                } else {
                    dispatch(action);
                }
            }
        });
        tile.setOnLongClickListener(new View.OnLongClickListener() {
            @Override public boolean onLongClick(View v) {
                if (listener != null) listener.onLongAction(action);
                return true;
            }
        });
        slot.addView(tile, new LinearLayout.LayoutParams(dp(circleSizeDp), dp(circleSizeDp)));

        TextView lbl = new TextView(context);
        String text = shortLabel(action);
        lbl.setText(monoLabel ? text.toUpperCase(Locale.US) : text);
        lbl.setTextColor(pal.muted);
        lbl.setTextSize(8);
        lbl.setGravity(Gravity.CENTER);
        lbl.setSingleLine(true);
        lbl.setIncludeFontPadding(false);
        lbl.setEllipsize(android.text.TextUtils.TruncateAt.END);
        if (monoLabel) lbl.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = dp(2);
        slot.addView(lbl, lp);
        return slot;
    }

    private void buildAndroid17(LinearLayout root, String[] tileKeys) {
        int sliderH = sc(PIXEL_SLIDER_DP);
        OemHorizontalSlider brightness = new OemHorizontalSlider(
                context, OemHorizontalSlider.STYLE_PIXEL, true, controller.getBrightnessPercent(), sliderH, pal);
        brightness.setTag("quick:brightness#slider");
        brightness.setContentDescription("Brightness");
        brightness.setLongClickable(true);
        brightness.setOnLongClickListener(new View.OnLongClickListener() {
            @Override public boolean onLongClick(View v) {
                if (listener != null) listener.onLongAction("brightness");
                return true;
            }
        });
        brightness.setListener(new OemHorizontalSlider.Listener() {
            @Override public void onValueChanged(int value) {
                applyBrightness(value);
            }
        });
        add(root, brightness, -1, sliderH, 0, 0, 0, 0, sc(9));

        boolean he = isHebrewLocale();
        int pillH = sc(56);
        LinearLayout pills = row();
        pills.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        add(pills, dualPill("wifi", "Internet", controller.isWifiEnabled(),
                he ? "מחובר" : "Connected", he ? "כבוי" : "Off",
                pal.tileActive, pal.tileInactive,
                new Runnable() { @Override public void run() { toggleWifi(); } }),
                0, pillH, 1f, 0, 0, 5, 0);
        add(pills, dualPill("bluetooth", "Bluetooth", controller.isBluetoothEnabled(),
                he ? "פועל" : "On", he ? "כבוי" : "Off",
                pal.tileActive, pal.tileInactive,
                new Runnable() { @Override public void run() { toggleBluetooth(); } }),
                0, pillH, 1f, 5, 0, 0, 0);
        add(root, pills, -1, pillH, 0, 0, 0, 0, sc(5));

        addPagerDots(root, pal.accent, pal.border, 0, sc(5));

        int offset = tilePage * 8;
        int tileSize = sc(45);
        int rowHeight = tileSize + sc(16);
        LinearLayout gridBlock = new LinearLayout(context);
        gridBlock.setOrientation(LinearLayout.VERTICAL);
        gridBlock.setGravity(Gravity.CENTER_VERTICAL);
        for (int r = 0; r < 2; r++) {
            LinearLayout grid = row();
            grid.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
            grid.setGravity(Gravity.CENTER);
            for (int c = 0; c < 4; c++) {
                int idx = offset + r * 4 + c;
                final String action = tileKeys[idx % tileKeys.length];
                final boolean active = isActionActive(action);
                LinearLayout slot = labeledCircleSlot(action, idx,
                        active ? pal.tileActive : pal.tileInactive,
                        active ? pal.textOnActive : pal.text,
                        tileSize, pal.focus, false, true);
                grid.addView(slot, new LinearLayout.LayoutParams(0, dp(rowHeight), 1f));
            }
            add(gridBlock, grid, -1, rowHeight, 0, 0, r > 0 ? sc(7) : 0, 0, 0);
        }
        add(root, gridBlock, -1, 0, 1f, 0, 0, 0, sc(6));

        addMediaBar(root, pal.dark ? pal.tileInactive : pal.card, pal.accent, sc(44));
    }

    private void buildOneUI8(LinearLayout root, String[] tileKeys) {
        int topPillH = sc(48);
        LinearLayout top = row();
        top.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        add(top, topPill("Wi-Fi", controller.isWifiEnabled(), true,
                new Runnable() { @Override public void run() { toggleWifi(); } }),
                0, topPillH, 1f, 0, 0, 5, 0);
        add(top, topPill("Bluetooth", controller.isBluetoothEnabled(), false,
                new Runnable() { @Override public void run() { toggleBluetooth(); } }),
                0, topPillH, 1f, 5, 0, 0, 0);
        add(root, top, -1, topPillH, 0, 0, 0, 0, sc(8));

        int offset = tilePage * 8;
        int circleSize = sc(44);
        int rowHeight = circleSize + sc(14);
        LinearLayout card = new LinearLayout(context);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setGravity(Gravity.CENTER);
        card.setPadding(dp(8), dp(sc(9)), dp(8), dp(sc(9)));
        card.setBackground(round(pal.card, 26, pal.dark ? Color.rgb(34, 36, 42) : pal.border));
        for (int r = 0; r < 2; r++) {
            LinearLayout grid = row();
            grid.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
            grid.setGravity(Gravity.CENTER);
            for (int c = 0; c < 4; c++) {
                int idx = offset + r * 4 + c;
                final String action = tileKeys[idx % tileKeys.length];
                boolean active = isActionActive(action);
                LinearLayout slot = labeledCircleSlot(action, idx,
                        active ? pal.tileActive : pal.tileInactive,
                        active ? pal.textOnActive : pal.text,
                        circleSize, pal.focus, false, false);
                grid.addView(slot, new LinearLayout.LayoutParams(0, dp(rowHeight), 1f));
            }
            LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(-1, dp(rowHeight));
            if (r > 0) rp.topMargin = dp(sc(6));
            card.addView(grid, rp);
        }
        add(root, card, -1, 0, 1f, 0, 0, 0, sc(4));

        addPagerDots(root, pal.dark ? WHITE : pal.accent, pal.border, 0, sc(6));

        addSplitSlider(root, true, "dark-mode", "Brightness");
        addSplitSlider(root, false, "sound", "Volume");
    }

    private void buildNothing(LinearLayout root, String[] tileKeys) {
        int offset = tilePage * 4;
        int topCircle = sc(46);
        int topRowH = topCircle + sc(14);
        LinearLayout top = row();
        top.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        for (int i = 0; i < 4; i++) {
            int idx = offset + i;
            final String action = tileKeys[idx % tileKeys.length];
            final boolean active = isActionActive(action);
            final boolean signatureRed = (i == 3) || ("sound".equals(action) && !active) || ("dnd".equals(action) && active);
            int tileBg = active
                    ? (signatureRed ? RED : pal.tileActive)
                    : Color.rgb(24, 24, 28);
            int iconFg = active
                    ? (signatureRed ? WHITE : pal.textOnActive)
                    : (signatureRed ? RED : pal.text);
            LinearLayout slot = labeledCircleSlot(action, idx,
                    tileBg, iconFg, topCircle, pal.focus, true, false);
            top.addView(slot, new LinearLayout.LayoutParams(0, dp(topRowH), 1f));
        }
        add(root, top, -1, topRowH, 0, 0, 0, 0, sc(3));

        // Interactive 2-page dots switcher in Nothing OS 3 too!
        addPagerDots(root, pal.accent, pal.border, 0, sc(5));

        // Keep asymmetric Nothing OS 3 layout in LTR so the media card stays on the left,
        // tall slender sliders stay on the right, and controls have comfortable room.
        int minMidDp = sc(NOTHING_MIDDLE_MIN_HEIGHT_DP - 14);
        LinearLayout middle = row();
        middle.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        middle.setGravity(Gravity.FILL_VERTICAL);
        middle.setMinimumHeight(dp(minMidDp));

        LinearLayout media = new LinearLayout(context);
        media.setOrientation(LinearLayout.VERTICAL);
        media.setGravity(Gravity.CENTER);
        media.setPadding(dp(4), dp(8), dp(4), dp(6));
        media.setBackground(round(pal.card, 20, 0));
        media.setMinimumHeight(dp(minMidDp));
        NothingMusicArtView art = new NothingMusicArtView(context, audio);
        media.addView(art, new LinearLayout.LayoutParams(-1, 0, 1f));
        LinearLayout controls = row();
        controls.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        controls.setGravity(Gravity.CENTER);
        boolean playingNow = false;
        try { playingNow = (audio != null && audio.isMusicActive()) || NotificationBridgeService.isBroadcastPlaying(); }
        catch (RuntimeException ignored) { }
        addMediaControl(controls, "‹", KeyEvent.KEYCODE_MEDIA_PREVIOUS, false);
        addMediaControl(controls, playingNow ? "Ⅱ" : "▶", KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE, true);
        addMediaControl(controls, "›", KeyEvent.KEYCODE_MEDIA_NEXT, false);
        LinearLayout.LayoutParams ctrlP = new LinearLayout.LayoutParams(-1, dp(sc(30)));
        ctrlP.topMargin = dp(5);
        media.addView(controls, ctrlP);

        LinearLayout.LayoutParams mediaParams = new LinearLayout.LayoutParams(0, -1, 1.12f);
        mediaParams.rightMargin = dp(8);
        middle.addView(media, mediaParams);

        LinearLayout sliders = row();
        sliders.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        sliders.setGravity(Gravity.FILL_VERTICAL);
        sliders.setMinimumHeight(dp(minMidDp));
        DotSlider volume = new DotSlider(context, controller.getVolumePercent(), false, minMidDp, pal);
        volume.setTag("quick:volume#slider");
        volume.setContentDescription("Volume");
        DotSlider bright = new DotSlider(context, controller.getBrightnessPercent(), true, minMidDp, pal);
        bright.setTag("quick:brightness#slider");
        bright.setContentDescription("Brightness");
        volume.setListener(new DotSlider.Listener() {
            @Override public void onValueChanged(int value) { controller.setVolumePercent(value); }
        });
        bright.setListener(new DotSlider.Listener() {
            @Override public void onValueChanged(int value) { applyBrightness(value); }
        });
        LinearLayout.LayoutParams v = new LinearLayout.LayoutParams(0, -1, 1f);
        v.rightMargin = dp(6);
        sliders.addView(volume, v);
        LinearLayout.LayoutParams b = new LinearLayout.LayoutParams(0, -1, 1f);
        b.leftMargin = dp(6);
        sliders.addView(bright, b);
        middle.addView(sliders, new LinearLayout.LayoutParams(0, -1, 0.88f));
        add(root, middle, -1, 0, 1f, 0, 0, 0, sc(8));

        addNotificationDock(root);
    }

    private void addSplitSlider(LinearLayout root, final boolean isBrightness,
                                String sideGlyph, String label) {
        int sliderH = sc(ONE_UI_SLIDER_DP);
        LinearLayout row = row();
        row.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        final int value = isBrightness ? controller.getBrightnessPercent() : controller.getVolumePercent();
        OemHorizontalSlider slider = new OemHorizontalSlider(
                context, OemHorizontalSlider.STYLE_ONE_UI, isBrightness, value, sliderH, pal);
        slider.setTag(isBrightness ? "quick:brightness#slider" : "quick:volume#slider");
        slider.setContentDescription(label);
        slider.setLongClickable(true);
        slider.setOnLongClickListener(new View.OnLongClickListener() {
            @Override public boolean onLongClick(View v) {
                if (listener != null) listener.onLongAction(isBrightness ? "brightness" : "volume");
                return true;
            }
        });
        slider.setListener(new OemHorizontalSlider.Listener() {
            @Override public void onValueChanged(int next) {
                if (isBrightness) applyBrightness(next);
                else controller.setVolumePercent(next);
            }
        });
        add(row, slider, 0, sliderH, 1f, 0, 0, 8, 0);
        final String sideAction = isBrightness ? "sleep" : "sound";
        View side = circle(sideGlyph, pal.dark ? pal.pillInactive : pal.tileInactive,
                pal.text, sliderH, pal.focus);
        side.setTag("quick:" + sideAction + "#side");
        side.setContentDescription(isBrightness ? "Sleep mode" : "Mute");
        side.setLongClickable(true);
        side.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { dispatch(sideAction); }
        });
        side.setOnLongClickListener(new View.OnLongClickListener() {
            @Override public boolean onLongClick(View v) {
                if (listener != null) listener.onLongAction(isBrightness ? "brightness" : "sound");
                return true;
            }
        });
        add(row, side, sliderH, sliderH, 0, 0, 0, 0, 0);
        add(root, row, -1, sliderH, 0, 0, 0, 0, isBrightness ? sc(8) : 0);
    }

    private void addNotificationDock(LinearLayout root) {
        final int cardBg = pal.card;
        final int restingBorder = Color.rgb(38, 38, 44);
        final int focusBorder = pal.focus;
        final LinearLayout card = new LinearLayout(context);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(10), dp(sc(8)), dp(10), dp(sc(8)));
        card.setBackground(round(cardBg, 20, restingBorder));
        card.setOnFocusChangeListener(new View.OnFocusChangeListener() {
            @Override public void onFocusChange(View v, boolean focused) {
                v.setBackground(round(cardBg, 20, focused ? focusBorder : restingBorder));
            }
        });

        List<NotificationBridgeService.NotificationItem> items = NotificationBridgeService.snapshot();
        LinearLayout headerRow = row();
        headerRow.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        headerRow.setGravity(Gravity.CENTER_VERTICAL);
        TextView title = new TextView(context);
        title.setText(items.isEmpty() ? "NOTIFICATIONS" : ("NOTIFICATIONS · " + items.size()));
        title.setTextColor(pal.text);
        title.setTextSize(10);
        title.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        headerRow.addView(title, new LinearLayout.LayoutParams(0, -2, 1f));

        View statusDot = new View(context);
        statusDot.setBackground(round(items.isEmpty() ? Color.rgb(66, 68, 74) : RED, 4, 0));
        headerRow.addView(statusDot, new LinearLayout.LayoutParams(dp(6), dp(6)));
        card.addView(headerRow, new LinearLayout.LayoutParams(-1, dp(sc(15))));

        LinearLayout icons = row();
        icons.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        icons.setGravity(Gravity.CENTER);
        int count = Math.min(5, items.size());
        int slotH = sc(38);
        int badgeDim = sc(34);
        int glyphDim = Math.max(18, Math.round(badgeDim * 0.56f));
        String[] fallbackGlyphs = new String[] {"notifications", "sound", "media", "location", "settings"};
        for (int i = 0; i < 5; i++) {
            FrameLayout slot = new FrameLayout(context);
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, dp(slotH), 1f);
            p.setMargins(dp(2), 0, dp(2), 0);
            icons.addView(slot, p);

            final boolean hasItem = i < count;
            final boolean redBadge = hasItem ? (i < 2) : (i < 2);
            int circleBg = hasItem
                    ? (i < 2 ? RED : Color.rgb(42, 43, 48))
                    : (i < 2 ? Color.argb(120, 215, 25, 33) : Color.rgb(34, 35, 40));
            FrameLayout badge = new FrameLayout(context);
            badge.setBackground(round(circleBg, badgeDim / 2, 0));

            if (hasItem) {
                final NotificationBridgeService.NotificationItem item = items.get(i);
                ImageView appIcon = new ImageView(context);
                try {
                    appIcon.setImageDrawable(context.getPackageManager().getApplicationIcon(item.packageName));
                } catch (Exception ignored) {
                    appIcon.setImageResource(android.R.drawable.sym_def_app_icon);
                }
                appIcon.setScaleType(ImageView.ScaleType.FIT_CENTER);
                int appImgDim = Math.max(20, Math.round(badgeDim * 0.64f));
                badge.addView(appIcon, new FrameLayout.LayoutParams(dp(appImgDim), dp(appImgDim), Gravity.CENTER));
                slot.setContentDescription(item.title);
                slot.setFocusable(true);
                slot.setFocusableInTouchMode(false);
                slot.setOnFocusChangeListener(new View.OnFocusChangeListener() {
                    @Override public void onFocusChange(View v, boolean focused) {
                        v.setBackground(focused ? round(0x00000000, 18, pal.focus) : null);
                    }
                });
                slot.setOnClickListener(new View.OnClickListener() {
                    @Override public void onClick(View v) { if (listener != null) listener.onOpenNotifications(); }
                });
            } else {
                QinsGlyphView ph = new QinsGlyphView(context, fallbackGlyphs[i],
                        redBadge ? Color.argb(200, 255, 255, 255) : Color.argb(135, 220, 222, 228));
                ph.setVisualStyle("nothing");
                badge.addView(ph, new FrameLayout.LayoutParams(dp(glyphDim), dp(glyphDim), Gravity.CENTER));
            }
            slot.addView(badge, new FrameLayout.LayoutParams(dp(badgeDim), dp(badgeDim), Gravity.CENTER));
        }
        LinearLayout.LayoutParams iconsP = new LinearLayout.LayoutParams(-1, dp(slotH + 2));
        iconsP.topMargin = dp(sc(4));
        card.addView(icons, iconsP);
        card.setFocusable(true);
        card.setFocusableInTouchMode(false);
        card.setTag("quick:notifications#dock");
        card.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { if (listener != null) listener.onOpenNotifications(); }
        });
        card.setOnLongClickListener(new View.OnLongClickListener() {
            @Override public boolean onLongClick(View v) {
                if (listener != null) listener.onLongAction("notifications");
                return true;
            }
        });
        add(root, card, -1, sc(74), 0, 0, 0, 0, 0);
    }

    private void addMediaBar(LinearLayout root, final int background, int accent, int height) {
        final int restBorder = pal.dark ? Color.rgb(48, 60, 52) : pal.border;
        final int focusBorder = pal.focus;
        LinearLayout bar = row();
        bar.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(dp(9), dp(5), dp(8), dp(5));
        bar.setBackground(round(background, 18, restBorder));

        // Resolve live playing track if available
        String trackLabel = isHebrewLocale() ? "נגן מוזיקה" : "Music";
        boolean playingNow = false;
        try {
            playingNow = (audio != null && audio.isMusicActive()) || NotificationBridgeService.isBroadcastPlaying();
        } catch (RuntimeException ignored) { }
        try {
            NotificationBridgeService.BroadcastTrack bt = NotificationBridgeService.getBroadcastTrack();
            if (bt != null && bt.title != null && bt.title.length() > 0) {
                trackLabel = bt.title;
            } else {
                List<NotificationBridgeService.NotificationItem> items = NotificationBridgeService.snapshot();
                for (int i = 0; i < items.size(); i++) {
                    NotificationBridgeService.NotificationItem it = items.get(i);
                    if (it.media && it.title != null && it.title.length() > 0) {
                        trackLabel = it.title;
                        break;
                    }
                }
            }
        } catch (RuntimeException ignored) { }

        FrameLayout artBadge = new FrameLayout(context);
        artBadge.setBackground(round(pal.dark ? Color.rgb(66, 36, 44) : pal.badgeBg, 10, 0));
        QinsGlyphView note = new QinsGlyphView(context, "media", pal.dark ? Color.rgb(245, 194, 200) : accent);
        note.setVisualStyle("pixel");
        artBadge.addView(note, new FrameLayout.LayoutParams(dp(19), dp(19), Gravity.CENTER));
        int badgeDim = Math.max(28, height - 12);
        LinearLayout.LayoutParams badgeP = new LinearLayout.LayoutParams(dp(badgeDim), dp(badgeDim));
        badgeP.rightMargin = dp(9);
        bar.addView(artBadge, badgeP);

        TextView title = new TextView(context);
        title.setText(trackLabel);
        title.setTextColor(pal.text);
        title.setTextSize(11);
        title.setSingleLine(true);
        title.setEllipsize(android.text.TextUtils.TruncateAt.END);
        title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        bar.addView(title, new LinearLayout.LayoutParams(0, -2, 1f));

        // Compact Prev + Play/Pause transport controls matching the leftmost phone in the reference image
        TextView prevBtn = new TextView(context);
        prevBtn.setText("⏮");
        prevBtn.setTextColor(pal.muted);
        prevBtn.setTextSize(13);
        prevBtn.setGravity(Gravity.CENTER);
        prevBtn.setFocusable(true);
        prevBtn.setFocusableInTouchMode(false);
        prevBtn.setTag("quick:media#prev");
        prevBtn.setBackground(round(0x00000000, 12, 0));
        prevBtn.setOnFocusChangeListener(new View.OnFocusChangeListener() {
            @Override public void onFocusChange(View v, boolean focused) {
                v.setBackground(round(focused ? pal.card : 0x00000000, 12, focused ? focusBorder : 0));
            }
        });
        prevBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                NotificationBridgeService.sendMediaKey(context, KeyEvent.KEYCODE_MEDIA_PREVIOUS);
                if (listener != null) listener.onAction("refresh");
            }
        });
        bar.addView(prevBtn, new LinearLayout.LayoutParams(dp(26), dp(28)));

        TextView play = new TextView(context);
        play.setText(playingNow ? "Ⅱ" : "▶");
        play.setTextColor(accent);
        play.setTextSize(playingNow ? 14 : 16);
        play.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        play.setGravity(Gravity.CENTER);
        play.setFocusable(true);
        play.setFocusableInTouchMode(false);
        play.setTag("quick:media#bar");
        play.setLongClickable(true);
        play.setBackground(round(0x00000000, 12, 0));
        play.setOnFocusChangeListener(new View.OnFocusChangeListener() {
            @Override public void onFocusChange(View v, boolean focused) {
                v.setBackground(round(focused ? pal.card : 0x00000000, 12, focused ? focusBorder : 0));
            }
        });
        play.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { dispatch("media"); }
        });
        play.setOnLongClickListener(new View.OnLongClickListener() {
            @Override public boolean onLongClick(View v) {
                if (listener != null) listener.onLongAction("media");
                return true;
            }
        });
        LinearLayout.LayoutParams playLp = new LinearLayout.LayoutParams(dp(28), dp(28));
        playLp.leftMargin = dp(2);
        bar.addView(play, playLp);

        bar.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { dispatch("media"); }
        });
        bar.setOnLongClickListener(new View.OnLongClickListener() {
            @Override public boolean onLongClick(View v) {
                if (listener != null) listener.onLongAction("media");
                return true;
            }
        });
        add(root, bar, -1, height, 0, 0, 0, 0, 0);
    }

    private void addMediaControl(LinearLayout row, String glyph, final int key, final boolean primary) {
        final int restBg = primary ? pal.accent : Color.rgb(34, 34, 38);
        final int restBorder = primary ? 0 : pal.border;
        final int textCol = primary ? WHITE : pal.text;
        TextView button = new TextView(context);
        button.setText(glyph);
        button.setTextColor(textCol);
        button.setTextSize(primary ? 12 : 14);
        button.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        button.setIncludeFontPadding(false);
        button.setGravity(Gravity.CENTER);
        button.setFocusable(true);
        button.setFocusableInTouchMode(false);
        button.setTag("qs:media-" + key);
        button.setBackground(round(restBg, 14, restBorder));
        button.setOnFocusChangeListener(new View.OnFocusChangeListener() {
            @Override public void onFocusChange(View v, boolean focused) {
                v.setBackground(round(restBg, 14, focused ? pal.focus : restBorder));
            }
        });
        button.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                NotificationBridgeService.sendMediaKey(context, key);
                if (listener != null) listener.onAction("refresh");
            }
        });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(sc(26)), primary ? 1.15f : 1f);
        lp.leftMargin = dp(2);
        lp.rightMargin = dp(2);
        row.addView(button, lp);
    }

    private View dualPill(final String glyphKey, String title, boolean active, String on, String off,
                          int activeColor, int inactiveColor, final Runnable action) {
        final int fillColor = active ? activeColor : inactiveColor;
        final int restBorder = (!active && !pal.dark) ? pal.border : 0;
        final int focusBorder = pal.focus;
        LinearLayout pill = new LinearLayout(context);
        pill.setOrientation(LinearLayout.HORIZONTAL);
        pill.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        pill.setGravity(Gravity.CENTER_VERTICAL);
        pill.setPadding(dp(10), dp(6), dp(9), dp(6));
        pill.setBackground(round(fillColor, 26, restBorder));

        QinsGlyphView glyph = new QinsGlyphView(context, glyphKey, active ? pal.textOnActive : pal.text);
        glyph.setVisualStyle("pixel");
        LinearLayout.LayoutParams gp = new LinearLayout.LayoutParams(dp(24), dp(24));
        gp.rightMargin = dp(7);
        pill.addView(glyph, gp);

        LinearLayout textCol = new LinearLayout(context);
        textCol.setOrientation(LinearLayout.VERTICAL);
        textCol.setGravity(Gravity.CENTER_VERTICAL);
        TextView heading = new TextView(context);
        heading.setText(title);
        heading.setTextSize(11);
        heading.setSingleLine(true);
        heading.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        heading.setTextColor(active ? pal.textOnActive : pal.text);
        TextView state = new TextView(context);
        state.setText(active ? on : off);
        state.setTextSize(9);
        state.setSingleLine(true);
        state.setTextColor(active ? pal.textOnActive : pal.muted);
        textCol.addView(heading);
        textCol.addView(state);
        pill.addView(textCol, new LinearLayout.LayoutParams(0, -2, 1f));

        if ("wifi".equals(glyphKey)) {
            TextView chevron = new TextView(context);
            chevron.setText("›");
            chevron.setTextSize(14);
            chevron.setTextColor(active ? pal.textOnActive : pal.muted);
            chevron.setPadding(dp(3), 0, 0, 0);
            pill.addView(chevron, new LinearLayout.LayoutParams(-2, -2));
        }

        pill.setFocusable(true);
        pill.setFocusableInTouchMode(false);
        pill.setLongClickable(true);
        pill.setTag("quick:" + glyphKey + "#top");
        pill.setOnFocusChangeListener(new View.OnFocusChangeListener() {
            @Override public void onFocusChange(View v, boolean focused) {
                v.setBackground(round(fillColor, 26, focused ? focusBorder : restBorder));
            }
        });
        pill.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { animatePixelPress(v, action); }
        });
        pill.setOnLongClickListener(new View.OnLongClickListener() {
            @Override public boolean onLongClick(View v) {
                if (listener != null) listener.onLongAction(glyphKey);
                return true;
            }
        });
        return pill;
    }

    private View topPill(String label, final boolean active, final boolean wifi, final Runnable action) {
        final String actionKey = wifi ? "wifi" : "bluetooth";
        // Authentic One UI 8/9 active pill contrast (bright ice-white pill with dark navy text & blue badge in dark mode).
        final boolean crispOneUiActive = active && pal.dark && !pal.hasCustomAccent;
        final int pillBg = active ? (crispOneUiActive ? Color.rgb(218, 234, 255) : pal.tileActive) : pal.pillInactive;
        final int defaultBorder = pal.dark
                ? (active ? Color.rgb(225, 238, 255) : Color.rgb(46, 50, 58))
                : (active ? pal.tileActive : pal.border);
        final int focusBorder = pal.focus;
        int iconCircle = sc(34);
        LinearLayout pill = new LinearLayout(context);
        pill.setOrientation(LinearLayout.HORIZONTAL);
        pill.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        pill.setGravity(Gravity.CENTER_VERTICAL);
        pill.setPadding(dp(6), dp(4), dp(8), dp(4));
        pill.setBackground(round(pillBg, 26, defaultBorder));
        int badgeCircleBg = active ? pal.badgeBg : pal.tileInactive;
        int badgeIconTint = active ? WHITE : pal.text;
        View icon = circle(actionKey, badgeCircleBg, badgeIconTint, iconCircle, pal.focus);
        icon.setFocusable(false);
        pill.addView(icon, new LinearLayout.LayoutParams(dp(iconCircle), dp(iconCircle)));
        TextView text = new TextView(context);
        text.setText(label);
        text.setTextColor(active ? (crispOneUiActive ? Color.rgb(16, 30, 54) : pal.textOnActive) : pal.text);
        text.setTextSize(11);
        text.setSingleLine(true);
        text.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        LinearLayout.LayoutParams t = new LinearLayout.LayoutParams(0, -2, 1f);
        t.leftMargin = dp(7);
        pill.addView(text, t);
        pill.setFocusable(true);
        pill.setFocusableInTouchMode(false);
        pill.setLongClickable(true);
        pill.setTag("quick:" + actionKey + "#top");
        pill.setOnFocusChangeListener(new View.OnFocusChangeListener() {
            @Override public void onFocusChange(View v, boolean focused) {
                v.setBackground(round(pillBg, 26, focused ? focusBorder : defaultBorder));
            }
        });
        pill.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { action.run(); }
        });
        pill.setOnLongClickListener(new View.OnLongClickListener() {
            @Override public boolean onLongClick(View v) {
                if (listener != null) listener.onLongAction(actionKey);
                return true;
            }
        });
        return pill;
    }

    private View circle(String glyphOrKey, final int background, int foreground, final int size,
                        final int focusStrokeColor) {
        FrameLayout tile = new FrameLayout(context);
        tile.setFocusable(true);
        tile.setFocusableInTouchMode(false);
        tile.setBackground(round(background, size / 2, 0));
        tile.setContentDescription(glyphOrKey);
        QinsGlyphView icon = new QinsGlyphView(context, glyphName(glyphOrKey), foreground);
        icon.setVisualStyle(visualStyle);
        // Generous ~58% glyph-to-circle proportion matching the uploaded Android 17 / One UI / Nothing reference.
        int iconDim = Math.max(20, Math.min(32, Math.round(size * 0.58f)));
        FrameLayout.LayoutParams iconParams = new FrameLayout.LayoutParams(
                dp(iconDim), dp(iconDim), Gravity.CENTER);
        tile.addView(icon, iconParams);
        tile.setOnFocusChangeListener(new View.OnFocusChangeListener() {
            @Override public void onFocusChange(View v, boolean focused) {
                v.setBackground(round(background, size / 2, focused ? focusStrokeColor : 0));
            }
        });
        return tile;
    }

    public static String glyphForActionKey(String key) {
        if ("wifi".equals(key) || "◉".equals(key)) return "wifi";
        if ("bluetooth".equals(key) || "ᛒ".equals(key)) return "bluetooth";
        if ("clock".equals(key) || "◷".equals(key)) return "clock";
        if ("location".equals(key) || "⌖".equals(key)) return "location";
        if ("airplane".equals(key) || "✈".equals(key)) return "airplane";
        if ("brightness".equals(key) || "☼".equals(key)) return "brightness";
        if ("dark_mode".equals(key) || "dark-mode".equals(key) || "☾".equals(key)) return "dark-mode";
        if ("settings".equals(key) || "⚙".equals(key)) return "settings";
        if ("media".equals(key) || "▶".equals(key)) return "media";
        if ("notifications".equals(key) || "✉".equals(key)) return "notifications";
        if ("home".equals(key) || "⌂".equals(key)) return "home";
        if ("sound".equals(key) || "volume".equals(key) || "♧".equals(key) || "◖".equals(key)) return "sound";
        if ("apps".equals(key) || "▦".equals(key) || "···".equals(key)) return "apps";
        if ("flashlight".equals(key)) return "flashlight";
        if ("hotspot".equals(key)) return "hotspot";
        if ("dnd".equals(key)) return "dnd";
        if ("theme".equals(key) || "palette".equals(key)) return "palette";
        if ("+".equals(key)) return "add";
        return "settings";
    }

    private String glyphName(String glyph) {
        if ("sound".equals(glyph)) {
            int mode = controller.getRingerMode();
            if (mode == AudioManager.RINGER_MODE_SILENT) return "sound-muted";
            if (mode == AudioManager.RINGER_MODE_VIBRATE) return "sound-vibrate";
            return "sound";
        }
        return glyphForActionKey(glyph);
    }

    private void buildSafeFallback(LinearLayout root) {
        root.setPadding(dp(8), dp(8), dp(8), dp(8));
        String[] labels = {"Wi-Fi", "Bluetooth", "Sound", "Settings", "Brightness", "Apps"};
        String[] actions = {"wifi", "bluetooth", "sound", "settings", "brightness", "apps"};
        for (int i = 0; i < labels.length; i++) {
            final String action = actions[i];
            LinearLayout item = row();
            View icon = circle(action, NOTHING_CARD, WHITE, 36, BLUE);
            icon.setFocusable(false);
            add(item, icon, 36, 36, 0, 0, 0, 8, 0);
            TextView label = new TextView(context);
            label.setText(labels[i]);
            label.setTextColor(WHITE);
            label.setTextSize(12);
            add(item, label, 0, 36, 1, 0, 0, 0, 0);
            item.setFocusable(true);
            item.setFocusableInTouchMode(false);
            item.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { dispatch(action); }
            });
            add(root, item, -1, 42, 0, 0, 2, 0, 2);
        }
    }

    private LinearLayout row() {
        LinearLayout row = new LinearLayout(context);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        return row;
    }

    private void add(LinearLayout parent, View child, int width, int height,
                     float weight, int left, int top, int right, int bottom) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(
                width == 0 ? 0 : (width < 0 ? width : dp(width)),
                height == 0 ? 0 : (height < 0 ? height : dp(height)),
                weight);
        p.setMargins(dp(left), dp(top), dp(right), dp(bottom));
        parent.addView(child, p);
    }

    private GradientDrawable round(int color, int radius, int stroke) {
        GradientDrawable shape = new GradientDrawable();
        shape.setShape(GradientDrawable.RECTANGLE);
        shape.setColor(color);
        shape.setCornerRadius(dp(radius));
        if (stroke != 0) shape.setStroke(dp(2), stroke);
        return shape;
    }

    private void toggleWifi() {
        controller.toggleWifi();
        if (listener != null) listener.onAction("refresh");
    }

    private void toggleBluetooth() {
        controller.toggleBluetooth();
        if (listener != null) listener.onAction("refresh");
    }

    private void dispatch(String action) {
        if ("wifi".equals(action)) toggleWifi();
        else if ("bluetooth".equals(action)) toggleBluetooth();
        else if ("notifications".equals(action)) {
            if (listener != null) listener.onOpenNotifications();
        } else if (listener != null) listener.onAction(action);
    }

    private int dp(float value) {
        return (int) (value * context.getResources().getDisplayMetrics().density + 0.5f);
    }

    /**
     * Pure-Canvas API-19 horizontal slider for Android 17 (Pixel) and One UI 8 (Samsung).
     * Avoids Android 4.4 SeekBar drawable scaling bugs, avoids API-29 setMaxHeight(),
     * and enforces consistent LTR progression so Hebrew RTL never reverses brightness.
     */
    private static final class OemHorizontalSlider extends View {
        static final int STYLE_PIXEL = 0;
        static final int STYLE_ONE_UI = 1;

        interface Listener { void onValueChanged(int value); }

        private final int style;
        private final boolean isBrightness;
        private final int desiredHeightDp;
        private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint railPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint gripPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint iconPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint focusPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final int iconOnFillColor;
        private final int iconOnTrackColor;
        private final int pctOnFillColor;
        private final int pctOnTrackColor;
        private int value;
        private Listener listener;

        OemHorizontalSlider(Context context, int style, boolean isBrightness, int value, int desiredHeightDp,
                            OemPalette pal) {
            super(context);
            this.style = style;
            this.isBrightness = isBrightness;
            this.desiredHeightDp = desiredHeightDp;
            this.value = Math.max(0, Math.min(100, value));
            setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
            setFocusable(true);
            setFocusableInTouchMode(false);
            setClickable(true);
            trackPaint.setColor(pal.sliderTrack);
            railPaint.setColor(pal.sliderRail);
            if (style == STYLE_ONE_UI) {
                // Authentic One UI 9: thick rounded charcoal/slate track with crisp bright white fill in dark mode
                // (or custom accent if customized / vivid One UI blue in light mode).
                int oneUiFill = pal.hasCustomAccent
                        ? pal.tileActive
                        : (pal.dark ? Color.rgb(245, 247, 252) : pal.tileActive);
                fillPaint.setColor(oneUiFill);
                boolean lightFill = ThemeManager.isColorLight(oneUiFill);
                this.iconOnFillColor = lightFill ? Color.rgb(22, 24, 30) : WHITE;
                this.iconOnTrackColor = pal.dark ? Color.rgb(210, 214, 224) : Color.rgb(65, 76, 94);
                this.pctOnFillColor = lightFill ? Color.argb(180, 22, 24, 30) : Color.argb(210, 255, 255, 255);
                this.pctOnTrackColor = pal.muted;
                gripPaint.setColor(lightFill ? Color.argb(40, 20, 24, 32) : Color.argb(75, 255, 255, 255));
            } else {
                // Authentic Android 16 Material 3 Expressive: expressive accent fill + tall contrasting vertical handle.
                fillPaint.setColor(pal.tileActive);
                this.iconOnFillColor = pal.textOnActive;
                this.iconOnTrackColor = pal.text;
                this.pctOnFillColor = pal.textOnActive;
                this.pctOnTrackColor = pal.muted;
                gripPaint.setColor(pal.dark ? pal.accent : pal.tileActive);
            }
            iconPaint.setColor(iconOnFillColor);
            iconPaint.setStrokeCap(Paint.Cap.ROUND);
            iconPaint.setStrokeJoin(Paint.Join.ROUND);
            textPaint.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
            textPaint.setTextAlign(Paint.Align.RIGHT);
            textPaint.setTextSize(dp(context, 10));
            focusPaint.setColor(pal.focus);
            focusPaint.setStyle(Paint.Style.STROKE);
            focusPaint.setStrokeWidth(dp(context, 2.2f));
        }

        void setListener(Listener listener) { this.listener = listener; }

        @Override protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
            int desiredHeight = dp(getContext(), desiredHeightDp);
            int width = resolveSize(dp(getContext(), 200), widthMeasureSpec);
            int height = resolveSize(desiredHeight, heightMeasureSpec);
            setMeasuredDimension(width, height);
        }

        @Override public boolean onKeyDown(int keyCode, KeyEvent event) {
            // Physical RIGHT always increases and LEFT always decreases, matching
            // the left-to-right visual bar even under Hebrew RTL locale.
            if (keyCode == KeyEvent.KEYCODE_DPAD_RIGHT) {
                setValue(value + 5);
                return true;
            }
            if (keyCode == KeyEvent.KEYCODE_DPAD_LEFT) {
                setValue(value - 5);
                return true;
            }
            return super.onKeyDown(keyCode, event);
        }

        @Override public boolean onTouchEvent(MotionEvent event) {
            int action = event.getActionMasked();
            if (action == MotionEvent.ACTION_DOWN || action == MotionEvent.ACTION_MOVE) {
                ViewParent parent = getParent();
                if (parent != null) parent.requestDisallowInterceptTouchEvent(true);
                float pad = dp(getContext(), 6);
                float usable = Math.max(1f, getWidth() - pad * 2f);
                float pct = (event.getX() - pad) / usable;
                setValue(Math.round(pct * 100f));
                return true;
            }
            return action == MotionEvent.ACTION_UP || super.onTouchEvent(event);
        }

        private void setValue(int next) {
            int minValue = isBrightness ? 1 : 0;
            int clamped = Math.max(minValue, Math.min(100, next));
            if (clamped == value) return;
            value = clamped;
            if (listener != null) listener.onValueChanged(value);
            invalidate();
        }

        @Override protected void onDraw(Canvas canvas) {
            float w = getWidth();
            float h = getHeight();
            if (w <= 0 || h <= 0) return;
            float inset = dp(getContext(), 2.5f);
            float left = inset;
            float right = w - inset;
            float usableWidth = Math.max(1f, right - left);
            float fraction = value / 100f;

            if (style == STYLE_PIXEL) {
                // Exact Android 17 (Pixel) slider from the reference image:
                // Full dark/tonal outer pill container + thin horizontal right rail line +
                // full-height bright mint/sage active pill with the sun icon inside its right tip.
                float barTop = inset;
                float barBottom = h - inset;
                float barHeight = Math.max(dp(getContext(), 28), barBottom - barTop);
                float cy = (barTop + barBottom) / 2f;
                barTop = cy - barHeight / 2f;
                barBottom = cy + barHeight / 2f;
                float pillRadius = barHeight / 2f;

                RectF outerRect = new RectF(left, barTop, right, barBottom);
                canvas.drawRoundRect(outerRect, pillRadius, pillRadius, trackPaint);

                float minFill = Math.min(usableWidth, barHeight);
                float fillRight = left + minFill + (usableWidth - minFill) * fraction;

                // Crisp thin centered track line running from the active pill's right edge to the right end.
                float lineStart = Math.max(left + pillRadius, fillRight - dp(getContext(), 2));
                float lineEnd = right - dp(getContext(), 10);
                if (lineEnd > lineStart + dp(getContext(), 2)) {
                    float lineH = dp(getContext(), 3.2f);
                    RectF lineRect = new RectF(lineStart, cy - lineH / 2f, lineEnd, cy + lineH / 2f);
                    canvas.drawRoundRect(lineRect, lineH / 2f, lineH / 2f, railPaint);
                }

                // Active full-height rounded pill (mint/sage green in dark mode, accent pill in light mode).
                RectF fillRect = new RectF(left, barTop, fillRight, barBottom);
                canvas.drawRoundRect(fillRect, pillRadius, pillRadius, fillPaint);

                // Sun or speaker icon tucked cleanly inside the right tip of the active pill.
                float iconR = Math.min(barHeight * 0.25f, dp(getContext(), 8.5f));
                float iconCx = fillRight - pillRadius;
                iconPaint.setColor(iconOnFillColor);
                if (isBrightness) {
                    drawSunIcon(canvas, iconCx, cy, iconR, iconPaint, getContext());
                } else {
                    drawSpeakerIcon(canvas, iconCx, cy, iconR, iconPaint, getContext());
                }

                // Integral focus ring directly hugging the pill perimeter (no detached outer oval).
                if (isFocused()) {
                    focusPaint.setStrokeWidth(dp(getContext(), 2.4f));
                    canvas.drawRoundRect(outerRect, pillRadius, pillRadius, focusPaint);
                }
            } else {
                // Authentic Samsung One UI 9 slider:
                // Thick, borderless rounded full-capsule track + crisp smooth active capsule fill,
                // embedded icon tucked cleanly on the left, subtle end cap highlight, and tabular % readout.
                float barTop = inset;
                float barBottom = h - inset;
                float barHeight = Math.max(dp(getContext(), 26), barBottom - barTop);
                float cy = (barTop + barBottom) / 2f;
                float pillRadius = barHeight / 2f;

                RectF trackRect = new RectF(left, barTop, right, barBottom);
                canvas.drawRoundRect(trackRect, pillRadius, pillRadius, trackPaint);

                float minFill = Math.min(usableWidth, barHeight * 0.96f);
                float fillRight = left + minFill + (usableWidth - minFill) * fraction;
                canvas.save();
                Path clipPath = new Path();
                clipPath.addRoundRect(trackRect, pillRadius, pillRadius, Path.Direction.CW);
                canvas.clipPath(clipPath);
                RectF fillRect = new RectF(left, barTop, fillRight, barBottom);
                canvas.drawRoundRect(fillRect, pillRadius, pillRadius, fillPaint);

                // Subtle soft rounded inner thumb sheen at active tip (clean One UI 9 polish)
                float capR = Math.max(dp(getContext(), 4), barHeight * 0.14f);
                float capCx = fillRight - pillRadius * 0.55f;
                if (capCx > left + barHeight * 0.85f) {
                    canvas.drawCircle(capCx, cy, capR, gripPaint);
                }
                canvas.restore();

                // Embedded sun/speaker icon on the left side of the thick pill
                float iconCx = left + barHeight * 0.48f;
                float iconR = Math.min(barHeight * 0.24f, dp(getContext(), 8.5f));
                iconPaint.setColor(fillRight >= iconCx + iconR * 0.5f ? iconOnFillColor : iconOnTrackColor);
                if (isBrightness) {
                    drawSunIcon(canvas, iconCx, cy, iconR, iconPaint, getContext());
                } else {
                    drawSpeakerIcon(canvas, iconCx, cy, iconR, iconPaint, getContext());
                }

                // Clean subtle percentage readout at the right end of the One UI 9 capsule
                String pctText = value + "%";
                float pctX = right - dp(getContext(), 12);
                boolean pctOverFill = fillRight > pctX - dp(getContext(), 14);
                textPaint.setColor(pctOverFill ? pctOnFillColor : pctOnTrackColor);
                Paint.FontMetrics fm = textPaint.getFontMetrics();
                float textY = cy - (fm.ascent + fm.descent) / 2f;
                canvas.drawText(pctText, pctX, textY, textPaint);

                if (isFocused()) {
                    canvas.drawRoundRect(trackRect, pillRadius, pillRadius, focusPaint);
                }
            }
        }

        private static int dp(Context context, float value) {
            return (int) (value * context.getResources().getDisplayMetrics().density + 0.5f);
        }
    }

    /**
     * Lightweight Canvas red dot-matrix music artwork for Nothing OS 3 media card.
     * Gently animates its red dot-matrix pulse/equalizer when music is actively playing.
     */
    private static final class NothingMusicArtView extends View {
        private final Paint dimDot = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint litDot = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint pulseDot = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint brightDot = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final AudioManager audioManager;
        private int animTick = 0;
        private boolean tickerRunning = false;

        // 7x7 dot-matrix musical note pattern
        private static final int[] NOTE_MASK = new int[] {
                0b0011111,
                0b0010001,
                0b0010001,
                0b0010001,
                0b0110011,
                0b1110111,
                0b0100010
        };

        private final Runnable ticker = new Runnable() {
            @Override public void run() {
                if (!tickerRunning) return;
                if (isMusicPlaying()) {
                    animTick = (animTick + 1) % 12;
                    invalidate();
                    postDelayed(this, 200);
                } else {
                    // Check occasionally in case playback starts while the shade stays open.
                    postDelayed(this, 1000);
                }
            }
        };

        NothingMusicArtView(Context context, AudioManager audioManager) {
            super(context);
            this.audioManager = audioManager;
            dimDot.setColor(Color.rgb(66, 20, 24));
            litDot.setColor(RED);
            pulseDot.setColor(Color.rgb(255, 68, 76));
            brightDot.setColor(WHITE);
        }

        private boolean isMusicPlaying() {
            try {
                if (audioManager != null && audioManager.isMusicActive()) return true;
            } catch (RuntimeException ignored) { }
            try {
                if (NotificationBridgeService.isBroadcastPlaying()) return true;
            } catch (RuntimeException ignored) { }
            try {
                List<NotificationBridgeService.NotificationItem> items = NotificationBridgeService.snapshot();
                for (int i = 0; i < items.size(); i++) {
                    if (items.get(i).media) return true;
                }
            } catch (RuntimeException ignored) { }
            return false;
        }

        @Override protected void onAttachedToWindow() {
            super.onAttachedToWindow();
            tickerRunning = true;
            removeCallbacks(ticker);
            postDelayed(ticker, 200);
        }

        @Override protected void onDetachedFromWindow() {
            tickerRunning = false;
            removeCallbacks(ticker);
            super.onDetachedFromWindow();
        }

        @Override protected void onWindowVisibilityChanged(int visibility) {
            super.onWindowVisibilityChanged(visibility);
            if (visibility == VISIBLE) {
                tickerRunning = true;
                removeCallbacks(ticker);
                postDelayed(ticker, 200);
            } else {
                tickerRunning = false;
                removeCallbacks(ticker);
            }
        }

        @Override protected void onDraw(Canvas canvas) {
            float w = getWidth();
            float h = getHeight();
            if (w <= 0 || h <= 0) return;
            int cols = 11;
            int rows = 11;
            float cell = Math.min(w / cols, h / rows);
            float baseRadius = Math.max(1.3f, cell * 0.31f);
            float startX = (w - cell * cols) / 2f + cell / 2f;
            float startY = (h - cell * rows) / 2f + cell / 2f;
            float centerC = (cols - 1) / 2f;
            float centerR = (rows - 1) / 2f;
            boolean playing = isMusicPlaying();
            for (int r = 0; r < rows; r++) {
                for (int c = 0; c < cols; c++) {
                    boolean inNote = r >= 2 && r <= 8 && c >= 2 && c <= 8 &&
                            ((NOTE_MASK[r - 2] >> (6 - (c - 2))) & 1) == 1;
                    float cx = startX + c * cell;
                    float cy = startY + r * cell;
                    if (inNote) {
                        float nr = playing && ((animTick + c) % 4 == 0) ? baseRadius * 1.14f : baseRadius * 1.05f;
                        canvas.drawCircle(cx, cy, nr, brightDot);
                    } else if (playing) {
                        int barHeight = 3 + ((animTick * 2 + c * 3) % 7);
                        int rowFromBottom = (rows - 1) - r;
                        boolean activeWave = rowFromBottom < barHeight;
                        Paint p = activeWave ? (((r + c + animTick) % 3 == 0) ? pulseDot : litDot) : dimDot;
                        float rr = activeWave ? baseRadius * 1.04f : baseRadius * 0.80f;
                        canvas.drawCircle(cx, cy, rr, p);
                    } else {
                        // Radial Nothing red vignette glow radiating from behind the musical note.
                        float dist = (float) Math.hypot(c - centerC, r - centerR);
                        Paint p = dist < 3.4f ? pulseDot : (dist < 5.0f ? litDot : dimDot);
                        float rr = dist < 3.6f ? baseRadius * 1.02f : (dist < 5.2f ? baseRadius * 0.90f : baseRadius * 0.74f);
                        canvas.drawCircle(cx, cy, rr, p);
                    }
                }
            }
        }
    }

    /** D-pad friendly vertical Nothing OS 3 slider with clean solid pill fill, hairline outline, top % and adaptive bottom icon. */
    private static final class DotSlider extends View {
        interface Listener { void onValueChanged(int value); }
        private final Paint track = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint hairline = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint focus = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint iconPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint pctPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final int iconOnFillColor;
        private final int iconOnTrackColor;
        private final boolean brightness;
        private final int minHeightDp;
        private int value;
        private Listener listener;

        DotSlider(Context context, int value, boolean brightness, int minHeightDp, OemPalette pal) {
            super(context);
            this.value = Math.max(brightness ? 1 : 0, Math.min(100, value));
            this.brightness = brightness;
            this.minHeightDp = minHeightDp;
            this.iconOnFillColor = pal.textOnActive;
            this.iconOnTrackColor = pal.text;
            setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
            setFocusable(true);
            setFocusableInTouchMode(false);
            setClickable(true);
            setLayerType(View.LAYER_TYPE_SOFTWARE, null);
            track.setColor(pal.sliderTrack);
            fill.setColor(pal.tileActive);
            hairline.setColor(pal.border);
            hairline.setStyle(Paint.Style.STROKE);
            hairline.setStrokeWidth(dp(context, 1));
            focus.setColor(pal.focus);
            focus.setStyle(Paint.Style.STROKE);
            focus.setStrokeWidth(dp(context, 2.2f));
            iconPaint.setStrokeCap(Paint.Cap.ROUND);
            iconPaint.setStrokeJoin(Paint.Join.ROUND);
            pctPaint.setTypeface(Typeface.create(Typeface.MONOSPACE, Typeface.BOLD));
            pctPaint.setTextAlign(Paint.Align.CENTER);
            pctPaint.setTextSize(dp(context, 8.5f));
        }

        void setListener(Listener listener) { this.listener = listener; }

        @Override protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
            int minHeight = dp(getContext(), minHeightDp);
            int width = resolveSize(dp(getContext(), 54), widthMeasureSpec);
            int heightMode = MeasureSpec.getMode(heightMeasureSpec);
            int heightSize = MeasureSpec.getSize(heightMeasureSpec);
            int height;
            if (heightMode == MeasureSpec.EXACTLY) {
                height = Math.max(minHeight, heightSize);
            } else if (heightMode == MeasureSpec.AT_MOST) {
                height = Math.min(minHeight, heightSize);
            } else {
                height = minHeight;
            }
            setMeasuredDimension(width, height);
        }

        @Override public boolean onKeyDown(int keyCode, KeyEvent event) {
            if (keyCode == KeyEvent.KEYCODE_DPAD_UP) {
                setValue(value + 5);
                return true;
            }
            if (keyCode == KeyEvent.KEYCODE_DPAD_DOWN) {
                setValue(value - 5);
                return true;
            }
            return super.onKeyDown(keyCode, event);
        }

        @Override public boolean onTouchEvent(MotionEvent event) {
            int action = event.getActionMasked();
            if (action == MotionEvent.ACTION_DOWN || action == MotionEvent.ACTION_MOVE) {
                ViewParent parent = getParent();
                if (parent != null) parent.requestDisallowInterceptTouchEvent(true);
                float pct = 1f - (event.getY() / Math.max(1f, getHeight()));
                setValue(Math.round(pct * 100f));
                return true;
            }
            return action == MotionEvent.ACTION_UP || super.onTouchEvent(event);
        }

        private void setValue(int next) {
            int minValue = brightness ? 1 : 0;
            int clamped = Math.max(minValue, Math.min(100, next));
            if (clamped == value) return;
            value = clamped;
            if (listener != null) listener.onValueChanged(value);
            invalidate();
        }

        @Override protected void onDraw(Canvas canvas) {
            float w = getWidth();
            float h = getHeight();
            if (w <= 0 || h <= 0) return;
            float inset = dp(getContext(), 2);
            RectF all = new RectF(inset, inset, w - inset, h - inset);
            float radius = (w - inset * 2f) / 2f;

            // Clean matte dark capsule track (Nothing OS 3 aesthetic)
            canvas.drawRoundRect(all, radius, radius, track);

            // Clean solid active fill rising from bottom (clipped to rounded capsule)
            float fillTop = inset + (h - inset * 2f) * (1f - value / 100f);
            canvas.save();
            Path clipPath = new Path();
            clipPath.addRoundRect(all, radius, radius, Path.Direction.CW);
            canvas.clipPath(clipPath);
            canvas.clipRect(0, fillTop, w, h);
            canvas.drawRoundRect(all, radius, radius, fill);
            canvas.restore();

            // Crisp hairline border when unfocused, signature Nothing Red / custom focus outline when focused
            canvas.drawRoundRect(all, radius, radius, isFocused() ? focus : hairline);

            // Minimalist monospace percentage readout near top of capsule
            float pctY = inset + dp(getContext(), 16);
            pctPaint.setColor(pctY >= fillTop + dp(getContext(), 2) ? iconOnFillColor : Color.rgb(160, 160, 166));
            canvas.drawText(String.valueOf(value), w / 2f, pctY, pctPaint);

            // Bold icon near bottom of pill with adaptive contrast over fill vs track
            float iconCy = h - dp(getContext(), 17);
            float iconR = Math.min(w * 0.25f, dp(getContext(), 8.5f));
            iconPaint.setColor(iconCy >= fillTop ? iconOnFillColor : iconOnTrackColor);
            if (brightness) {
                drawSunIcon(canvas, w / 2f, iconCy, iconR, iconPaint, getContext());
            } else {
                drawSpeakerIcon(canvas, w / 2f, iconCy, iconR, iconPaint, getContext());
            }
        }

        private static int dp(Context context, float value) {
            return (int) (value * context.getResources().getDisplayMetrics().density + 0.5f);
        }
    }

    private static void drawSunIcon(Canvas canvas, float cx, float cy, float radius,
                                    Paint paint, Context context) {
        float stroke = Math.max(1.2f, context.getResources().getDisplayMetrics().density * 1.4f);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(stroke);
        canvas.drawCircle(cx, cy, radius * 0.45f, paint);
        for (int i = 0; i < 8; i++) {
            double angle = Math.PI * i / 4.0;
            float x1 = cx + (float) Math.cos(angle) * (radius * 0.72f);
            float y1 = cy + (float) Math.sin(angle) * (radius * 0.72f);
            float x2 = cx + (float) Math.cos(angle) * (radius * 1.05f);
            float y2 = cy + (float) Math.sin(angle) * (radius * 1.05f);
            canvas.drawLine(x1, y1, x2, y2, paint);
        }
    }

    private static void drawSpeakerIcon(Canvas canvas, float cx, float cy, float radius,
                                        Paint paint, Context context) {
        float stroke = Math.max(1.2f, context.getResources().getDisplayMetrics().density * 1.4f);
        paint.setStyle(Paint.Style.FILL);
        Path body = new Path();
        body.moveTo(cx - radius * 0.85f, cy - radius * 0.35f);
        body.lineTo(cx - radius * 0.35f, cy - radius * 0.35f);
        body.lineTo(cx + radius * 0.15f, cy - radius * 0.85f);
        body.lineTo(cx + radius * 0.15f, cy + radius * 0.85f);
        body.lineTo(cx - radius * 0.35f, cy + radius * 0.35f);
        body.lineTo(cx - radius * 0.85f, cy + radius * 0.35f);
        body.close();
        canvas.drawPath(body, paint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(stroke);
        canvas.drawArc(new RectF(cx - radius * 0.15f, cy - radius * 0.55f,
                cx + radius * 0.75f, cy + radius * 0.55f), -50, 100, false, paint);
        canvas.drawArc(new RectF(cx - radius * 0.10f, cy - radius * 0.90f,
                cx + radius * 1.05f, cy + radius * 0.90f), -50, 100, false, paint);
    }
}
