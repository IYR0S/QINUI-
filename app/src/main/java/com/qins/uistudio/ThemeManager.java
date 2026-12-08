package com.qins.uistudio;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Color;

/** Shared color palette and launcher appearance presets; API 19 compatible. */
public final class ThemeManager {
    private static final String PREFS = "qins_theme";
    private static final String KEY = "selected_theme";
    private static final String APPEARANCE_PREFS = "qins_interface";
    private static final String APPEARANCE_KEY = "appearance";
    private static final String DARK_MODE_KEY = "dark_mode";
    private static final String SMART_PROFILE_KEY = "smart_profile";
    public static final String APPEARANCE_GALAXY = "galaxy";
    public static final String APPEARANCE_PIXEL = "pixel";
    public static final String APPEARANCE_NOTHING = "nothing";

    private ThemeManager() {}

    public static final class Palette {
        public final String id;
        public final String title;
        public final int background;
        public final int surface;
        public final int primary;
        public final int accent;
        public final int text;
        public final int muted;

        Palette(String id, String title, int background, int surface, int primary, int accent, int text, int muted) {
            this.id = id; this.title = title; this.background = background; this.surface = surface;
            this.primary = primary; this.accent = accent; this.text = text; this.muted = muted;
        }
    }

    /** Visual tokens for the actual QINS home screen and quick panel. */
    public static final class Appearance {
        public final String id;
        public final String title;
        public final int background;
        public final int backgroundAlt;
        public final int surface;
        public final int surfaceAlt;
        public final int tile;
        public final int tileActive;
        public final int accent;
        public final int text;
        public final int muted;
        public final int border;
        public final int focus;
        /** Legacy/base radius retained for compatibility with existing editor views. */
        public final float cornerDp;
        /** Component-specific shape tokens, in dp. These are QINS tuning values, not OEM specs. */
        public final float cardCornerDp;
        public final float tileCornerDp;
        public final float iconWellCornerDp;
        public final float sliderCornerDp;
        public final boolean monochrome;
        public final boolean useMonoType;

        Appearance(String id, String title, int background, int backgroundAlt,
                   int surface, int surfaceAlt, int tile, int tileActive,
                   int accent, int text, int muted, int border, int focus,
                   float cornerDp, boolean monochrome, boolean useMonoType) {
            this.id=id; this.title=title; this.background=background; this.backgroundAlt=backgroundAlt;
            this.surface=surface; this.surfaceAlt=surfaceAlt; this.tile=tile; this.tileActive=tileActive;
            this.accent=accent; this.text=text; this.muted=muted; this.border=border; this.focus=focus;
            this.cornerDp=cornerDp; this.monochrome=monochrome; this.useMonoType=useMonoType;
            if (APPEARANCE_GALAXY.equals(id)) {
                cardCornerDp=28f; tileCornerDp=24f; iconWellCornerDp=14f; sliderCornerDp=26f;
            } else if (APPEARANCE_PIXEL.equals(id)) {
                // Pixel Material 3 Expressive: tighter, more geometric surfaces
                // while retaining enough rounding for the active/inactive morph.
                cardCornerDp=22f; tileCornerDp=20f; iconWellCornerDp=12f; sliderCornerDp=16f;
            } else {
                // Nothing-inspired QS uses soft capsule and rounded-square geometry,
                // not the tight 10–16dp corners used by the earlier prototype.
                cardCornerDp=28f; tileCornerDp=24f; iconWellCornerDp=14f; sliderCornerDp=22f;
            }
        }
    }

    private static final Palette[] PALETTES = new Palette[] {
        new Palette("ocean", "Ocean", 0xFFF3F5F8, 0xFFFFFFFF, 0xFF263B63, 0xFF4C78C2, 0xFF172033, 0xFF586579),
        new Palette("midnight", "Midnight", 0xFF151B27, 0xFF222B3B, 0xFF8EADEB, 0xFF75A7FF, 0xFFF2F5FC, 0xFFB2BED0),
        new Palette("forest", "Forest", 0xFFF0F5F1, 0xFFFFFFFF, 0xFF245B45, 0xFF398565, 0xFF183328, 0xFF587267)
    };

    private static final Appearance[] APPEARANCES = new Appearance[] {
        // One UI-inspired: soft blue accent, generous rounded surfaces and a calm neutral canvas.
        new Appearance(APPEARANCE_GALAXY, "Galaxy / One UI",
            0xFFF1F3F8, 0xFFE8ECF4, 0xFFFCFCFE, 0xFFE9EDF5,
            0xFFE6EAF2, 0xFFDCE7FB, 0xFF356FE5, 0xFF171A22, 0xFF697386,
            0xFFD7DDE8, 0xFF9DBAF4, 26f, false, false),
        // Pixel-inspired Material 3 Expressive: soft sage/green tonal surfaces and a restrained green accent.
        new Appearance(APPEARANCE_PIXEL, "Pixel / Material",
            0xFFEEF3EC, 0xFFDCE7DD, 0xFFF8FBF6, 0xFFE5EEE4,
            0xFFE0EAE0, 0xFFDDE8DE, 0xFF3C8060, 0xFF17231D, 0xFF617267,
            0xFFD3DED4, 0xFF9BC8A8, 28f, false, false),
        // Nothing-inspired: monochrome, high contrast and tight geometry with restrained red detail.
        new Appearance(APPEARANCE_NOTHING, "Nothing",
            0xFF101112, 0xFF191B1D, 0xFF202224, 0xFF292C2E,
            0xFF242729, 0xFF383B3D, 0xFFD71921, 0xFFF4F4F2, 0xFFA4A7A8,
            0xFF3C4042, 0xFF777B7D, 22f, true, false)
    };

    public static Palette[] getPalettes() { return PALETTES.clone(); }

    public static Palette getPalette(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        String selected = prefs.getString(KEY, "ocean");
        for (Palette palette : PALETTES) if (palette.id.equals(selected)) return palette;
        return PALETTES[0];
    }

    public static boolean apply(Context context, String id) {
        for (Palette palette : PALETTES) {
            if (palette.id.equals(id)) {
                return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                    .edit().putString(KEY, id).commit();
            }
        }
        return false;
    }

    public static Appearance[] getAppearances() { return APPEARANCES.clone(); }

    public static Appearance getAppearanceById(String id) {
        for (Appearance appearance : APPEARANCES) if (appearance.id.equals(id)) return appearance;
        return APPEARANCES[0];
    }

    public static int smartAccent(Bitmap bitmap, int fallback) {
        if(bitmap==null||bitmap.isRecycled())return fallback;
        int best=fallback;float bestScore=0f;float[] hsv=new float[3];int sx=Math.max(1,bitmap.getWidth()/32),sy=Math.max(1,bitmap.getHeight()/32);
        for(int y=0;y<bitmap.getHeight();y+=sy)for(int x=0;x<bitmap.getWidth();x+=sx){Color.colorToHSV(bitmap.getPixel(x,y),hsv);if(hsv[1]<0.28f||hsv[2]<0.24f||hsv[2]>0.92f)continue;float score=hsv[1]*(1f-Math.abs(hsv[2]-0.58f));if(score>bestScore){bestScore=score;best=Color.HSVToColor(new float[]{hsv[0],Math.min(0.82f,hsv[1]),0.78f});}}
        return best;
    }

    public static boolean setCustomColor(Context context, String appearanceId, String role, int color) {
        boolean known = false;
        for (Appearance appearance : APPEARANCES) if (appearance.id.equals(appearanceId)) known = true;
        if (!known || !("accent".equals(role) || "focus".equals(role) || "background".equals(role) ||
                "surface".equals(role) || "text".equals(role))) return false;
        String key = "custom_" + appearanceId + "_" + role;
        SharedPreferences.Editor editor = context.getSharedPreferences(APPEARANCE_PREFS, Context.MODE_PRIVATE).edit();
        if (color == 0) editor.remove(key); else editor.putInt(key, color);
        return editor.commit();
    }

    public static boolean hasCustomColor(Context context, String appearanceId, String role) {
        if (context == null || appearanceId == null || role == null) return false;
        return context.getSharedPreferences(APPEARANCE_PREFS, Context.MODE_PRIVATE)
                .contains("custom_" + appearanceId + "_" + role);
    }

    public static int getCustomColor(Context context, String appearanceId, String role, int fallback) {
        if (context == null || appearanceId == null || role == null) return fallback;
        return context.getSharedPreferences(APPEARANCE_PREFS, Context.MODE_PRIVATE)
                .getInt("custom_" + appearanceId + "_" + role, fallback);
    }

    public static boolean clearCustomColors(Context context, String appearanceId) {
        if (context == null || appearanceId == null) return false;
        SharedPreferences.Editor e = context.getSharedPreferences(APPEARANCE_PREFS, Context.MODE_PRIVATE).edit();
        e.remove("custom_" + appearanceId + "_accent");
        e.remove("custom_" + appearanceId + "_focus");
        e.remove("custom_" + appearanceId + "_background");
        e.remove("custom_" + appearanceId + "_surface");
        e.remove("custom_" + appearanceId + "_text");
        e.remove("active_custom_preset_id");
        return e.commit();
    }

    public static boolean isColorLight(int color) {
        int r = (color >> 16) & 0xFF;
        int g = (color >> 8) & 0xFF;
        int b = color & 0xFF;
        return (r * 299 + g * 587 + b * 114) / 1000 > 155;
    }

    /** Saved custom theme profile (colors including cursor/focus ring, tied to an OEM base). */
    public static final class CustomThemePreset {
        public final String id;
        public final String name;
        public final String baseAppearanceId;
        public final int focus;
        public final int accent;
        public final int surface;
        public final int background;
        public final int text;

        public CustomThemePreset(String id, String name, String baseAppearanceId,
                                 int focus, int accent, int surface, int background, int text) {
            this.id = id;
            this.name = name;
            this.baseAppearanceId = baseAppearanceId;
            this.focus = focus;
            this.accent = accent;
            this.surface = surface;
            this.background = background;
            this.text = text;
        }
    }

    private static final String CUSTOM_PRESETS_PREFS = "qins_custom_themes";
    private static final String CUSTOM_PRESETS_INDEX = "preset_ids";

    public static java.util.List<CustomThemePreset> getCustomThemePresets(Context context) {
        java.util.ArrayList<CustomThemePreset> list = new java.util.ArrayList<CustomThemePreset>();
        if (context == null) return list;
        SharedPreferences p = context.getSharedPreferences(CUSTOM_PRESETS_PREFS, Context.MODE_PRIVATE);
        String raw = p.getString(CUSTOM_PRESETS_INDEX, "");
        if (raw == null || raw.length() == 0) return list;
        String[] ids = raw.split(",");
        for (String id : ids) {
            if (id == null || id.length() == 0) continue;
            String name = p.getString("p_" + id + "_name", "");
            if (name == null || name.length() == 0) continue;
            String base = p.getString("p_" + id + "_base", APPEARANCE_GALAXY);
            int focus = p.getInt("p_" + id + "_focus", 0);
            int accent = p.getInt("p_" + id + "_accent", 0);
            int surface = p.getInt("p_" + id + "_surface", 0);
            int background = p.getInt("p_" + id + "_background", 0);
            int text = p.getInt("p_" + id + "_text", 0);
            list.add(new CustomThemePreset(id, name, base, focus, accent, surface, background, text));
        }
        return list;
    }

    public static CustomThemePreset saveCustomThemePreset(Context context, String name, String baseAppearanceId,
                                                          int focus, int accent, int surface,
                                                          int background, int text) {
        if (context == null) return null;
        String safeName = (name == null || name.trim().length() == 0) ? "ערכה מותאמת" : name.trim();
        String id = "ct_" + System.currentTimeMillis();
        SharedPreferences p = context.getSharedPreferences(CUSTOM_PRESETS_PREFS, Context.MODE_PRIVATE);
        String existing = p.getString(CUSTOM_PRESETS_INDEX, "");
        String updated = (existing == null || existing.length() == 0) ? id : (existing + "," + id);
        p.edit()
                .putString(CUSTOM_PRESETS_INDEX, updated)
                .putString("p_" + id + "_name", safeName)
                .putString("p_" + id + "_base", baseAppearanceId)
                .putInt("p_" + id + "_focus", focus)
                .putInt("p_" + id + "_accent", accent)
                .putInt("p_" + id + "_surface", surface)
                .putInt("p_" + id + "_background", background)
                .putInt("p_" + id + "_text", text)
                .commit();
        return new CustomThemePreset(id, safeName, baseAppearanceId, focus, accent, surface, background, text);
    }

    public static boolean applyCustomThemePreset(Context context, CustomThemePreset preset) {
        if (context == null || preset == null) return false;
        setModernUiEnabled(context, true);
        applyAppearance(context, preset.baseAppearanceId);
        setCustomColor(context, preset.baseAppearanceId, "focus", preset.focus);
        setCustomColor(context, preset.baseAppearanceId, "accent", preset.accent);
        setCustomColor(context, preset.baseAppearanceId, "surface", preset.surface);
        setCustomColor(context, preset.baseAppearanceId, "background", preset.background);
        setCustomColor(context, preset.baseAppearanceId, "text", preset.text);
        return context.getSharedPreferences(APPEARANCE_PREFS, Context.MODE_PRIVATE)
                .edit().putString("active_custom_preset_id", preset.id).commit();
    }

    public static boolean deleteCustomThemePreset(Context context, String presetId) {
        if (context == null || presetId == null || presetId.length() == 0) return false;
        SharedPreferences p = context.getSharedPreferences(CUSTOM_PRESETS_PREFS, Context.MODE_PRIVATE);
        String existing = p.getString(CUSTOM_PRESETS_INDEX, "");
        StringBuilder sb = new StringBuilder();
        if (existing != null && existing.length() > 0) {
            for (String id : existing.split(",")) {
                if (id.length() > 0 && !id.equals(presetId)) {
                    if (sb.length() > 0) sb.append(',');
                    sb.append(id);
                }
            }
        }
        SharedPreferences.Editor e = p.edit().putString(CUSTOM_PRESETS_INDEX, sb.toString());
        e.remove("p_" + presetId + "_name");
        e.remove("p_" + presetId + "_base");
        e.remove("p_" + presetId + "_focus");
        e.remove("p_" + presetId + "_accent");
        e.remove("p_" + presetId + "_surface");
        e.remove("p_" + presetId + "_background");
        e.remove("p_" + presetId + "_text");
        boolean ok = e.commit();
        SharedPreferences ap = context.getSharedPreferences(APPEARANCE_PREFS, Context.MODE_PRIVATE);
        if (presetId.equals(ap.getString("active_custom_preset_id", ""))) {
            ap.edit().remove("active_custom_preset_id").commit();
        }
        return ok;
    }

    public static String getActiveCustomPresetId(Context context) {
        if (context == null) return "";
        return context.getSharedPreferences(APPEARANCE_PREFS, Context.MODE_PRIVATE)
                .getString("active_custom_preset_id", "");
    }

    private static int lightenBackground(int color) {
        int alpha = color & 0xFF000000;
        int red = Math.min(255, (int) (((color >> 16) & 0xFF) * 1.08f));
        int green = Math.min(255, (int) (((color >> 8) & 0xFF) * 1.08f));
        int blue = Math.min(255, (int) ((color & 0xFF) * 1.08f));
        return alpha | (red << 16) | (green << 8) | blue;
    }

    private static Appearance withCustomColors(Context context, Appearance a) {
        SharedPreferences prefs = context.getSharedPreferences(APPEARANCE_PREFS, Context.MODE_PRIVATE);
        int accent = prefs.getInt("custom_" + a.id + "_accent", a.accent);
        int focus = prefs.getInt("custom_" + a.id + "_focus", a.focus);
        int background = prefs.getInt("custom_" + a.id + "_background", a.background);
        int surface = prefs.getInt("custom_" + a.id + "_surface", a.surface);
        int text = prefs.getInt("custom_" + a.id + "_text", a.text);
        int backgroundAlt = prefs.contains("custom_" + a.id + "_background")
                ? lightenBackground(background) : a.backgroundAlt;
        int tileActive = prefs.contains("custom_" + a.id + "_accent") ? accent : a.tileActive;
        return new Appearance(a.id, a.title, background, backgroundAlt, surface, a.surfaceAlt,
                a.tile, tileActive, accent, text, a.muted, a.border, focus,
                a.cornerDp, a.monochrome, a.useMonoType);
    }

    public static boolean isDarkMode(Context context) {
        return context.getSharedPreferences(APPEARANCE_PREFS, Context.MODE_PRIVATE)
                .getBoolean(DARK_MODE_KEY, false);
    }

    public static boolean isEffectiveDarkMode(Context context, String appearanceId) {
        if (APPEARANCE_NOTHING.equals(appearanceId)) return true;
        return isDarkMode(context);
    }

    public static boolean setDarkMode(Context context, boolean dark) {
        return context.getSharedPreferences(APPEARANCE_PREFS, Context.MODE_PRIVATE)
                .edit().putBoolean(SMART_PROFILE_KEY, false)
                .putBoolean(DARK_MODE_KEY, dark).commit();
    }

    public static boolean toggleDarkMode(Context context) {
        return setDarkMode(context, !isDarkMode(context));
    }

    private static final String MODERN_UI_KEY = "modern_ui_enabled";

    public static boolean isModernUiEnabled(Context context) {
        return context.getSharedPreferences(APPEARANCE_PREFS, Context.MODE_PRIVATE)
                .getBoolean(MODERN_UI_KEY, true);
    }

    public static boolean setModernUiEnabled(Context context, boolean enabled) {
        boolean saved = context.getSharedPreferences(APPEARANCE_PREFS, Context.MODE_PRIVATE)
                .edit().putBoolean(MODERN_UI_KEY, enabled).commit();
        QinsHomeWatchService.sync(context);
        return saved;
    }

    /** Classic stock QINS launcher palette used when the modern UI update is switched off. */
    public static Appearance getClassicAppearance() {
        return new Appearance("classic", "QINS Classic",
                0xFF000000, 0xFF101012, 0xFF1A1A1D, 0xFF242428,
                0xFF222226, 0xFF2F6FE4, 0xFF3B82F6, 0xFFFFFFFF, 0xFFA3A7B0,
                0xFF33353A, 0xFF60A5FA, 8f, false, false);
    }

    private static Appearance lightAppearance(Appearance a) {
        // Nothing OS 5 is strictly OLED Dark Mode only (Light/White mode disabled).
        if (APPEARANCE_NOTHING.equals(a.id)) return darkAppearance(a);
        return a;
    }

    private static Appearance darkAppearance(Appearance a) {
        if (APPEARANCE_NOTHING.equals(a.id)) return new Appearance(a.id, a.title, 0xFF000000, 0xFF121214,
                0xFF18181B, 0xFF222226, 0xFF1E1E22, 0xFFF0F0ED, a.accent, 0xFFF4F4F2, 0xFF9E9EA4,
                0xFF323238, 0xFFD71921, 18f, true, false);
        if (APPEARANCE_PIXEL.equals(a.id)) {
            return new Appearance(a.id, a.title, 0xFF0E1411, 0xFF16201A, 0xFF18211B, 0xFF242E27,
                    0xFF242E27, 0xFF344B3D, a.accent, 0xFFF1F6F0, 0xFFAAB9AC,
                    0xFF334338, 0xFF8CC9A0, a.cornerDp, false, a.useMonoType);
        }
        // Samsung One UI 8 Dark Mode: pure OLED black canvas + neutral dark charcoal cards + One UI blue.
        return new Appearance(a.id, a.title, 0xFF000000, 0xFF0E0F12, 0xFF17181B, 0xFF222428,
                0xFF2A2C32, 0xFF3B82F6, 0xFF5294FF, 0xFFF5F7FA, 0xFFA0A4AC,
                0xFF2E3036, 0xFF60A5FA, a.cornerDp, false, a.useMonoType);
    }

    public static Appearance getAppearance(Context context) {
        if (!isModernUiEnabled(context)) return getClassicAppearance();
        String selected = context.getSharedPreferences(APPEARANCE_PREFS, Context.MODE_PRIVATE)
                .getString(APPEARANCE_KEY, APPEARANCE_GALAXY);
        Appearance chosen = APPEARANCES[0];
        for (Appearance appearance : APPEARANCES) {
            if (appearance.id.equals(selected)) { chosen = appearance; break; }
        }
        Appearance modeBase = isEffectiveDarkMode(context, chosen.id) ? darkAppearance(chosen) : lightAppearance(chosen);
        return withCustomColors(context, modeBase);
    }

    public static boolean applyAppearance(Context context, String id) {
        for (Appearance appearance : APPEARANCES) {
            if (appearance.id.equals(id)) {
                return context.getSharedPreferences(APPEARANCE_PREFS, Context.MODE_PRIVATE)
                    .edit().putString(APPEARANCE_KEY, id).commit();
            }
        }
        return false;
    }
}
