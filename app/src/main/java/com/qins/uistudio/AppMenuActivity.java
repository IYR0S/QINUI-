package com.qins.uistudio;

import android.content.Intent;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** Physical-key navigable in-app menu, fully themed to the active OEM palette. */
public class AppMenuActivity extends StudioActivity {
    private TextView homeStatus;

    private int dp(float value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        buildMenu();
    }

    @Override protected void onResume() {
        super.onResume();
        buildMenu();
    }

    private void updateHomeStatus() {
        if (homeStatus == null) return;
        boolean bridgeMode = HomeModeManager.isBridgeModeEnabled(this);
        if (bridgeMode) {
            boolean active = HomeModeManager.isSingleLauncherActive(this) && ThemeManager.isModernUiEnabled(this);
            String stockPkg = HomeModeManager.getStockLauncherSummary(this);
            if (active) {
                homeStatus.setText("✓ פעיל אוטומטית במצב לאונצ'ר יחיד — ללא צורך בנגישות, ללא ADB וללא בחירת לאונצ'ר.\n"
                        + "לאונצ'ר מקורי זוהה: " + stockPkg);
            } else {
                homeStatus.setText("○ מצב לאונצ'ר יחיד מוכן (ללא נגישות וללא 2 לאונצ'רים). לחץ להפעלה מיידית.\n"
                        + "לאונצ'ר מקורי זוהה: " + stockPkg);
            }
        } else {
            boolean def = HomeModeManager.isQinsDefaultHome(this);
            homeStatus.setText(def
                    ? "✓ מצב לאונצ'ר נפרד: מוגדר כברירת מחדל. ניתן לעבור למצב לאונצ'ר יחיד למטה."
                    : "⚠ מצב לאונצ'ר נפרד: בחר QINS Home → תמיד (Always), או עבור למצב לאונצ'ר יחיד למטה.");
        }
    }

    private void buildMenu() {
        HomeModeManager.applyHomeAliasState(this);
        QinsHomeWatchService.sync(this);
        final ThemeManager.Appearance a = ThemeManager.getAppearance(this);
        final boolean modernUi = ThemeManager.isModernUiEnabled(this);
        final boolean bridgeMode = HomeModeManager.isBridgeModeEnabled(this);
        final boolean singleActive = HomeModeManager.isSingleLauncherActive(this);
        final QinsuiQuickSettingsManager.OemPalette pal =
                QinsuiQuickSettingsManager.OemPalette.forContext(this, a.id);
        final int bgCol = modernUi ? pal.bg : a.background;
        final int cardCol = modernUi ? pal.card : a.surface;
        final int borderCol = modernUi ? pal.border : a.border;
        final int textCol = modernUi ? pal.text : a.text;
        final int mutedCol = modernUi ? pal.muted : a.muted;
        final int accentCol = modernUi ? pal.accent : a.accent;

        ScrollView scroll = new ScrollView(this);
        scroll.setFocusable(false);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(bgCol);

        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(14), dp(16), dp(14), dp(20));
        page.setBackgroundColor(bgCol);
        scroll.addView(page, new ScrollView.LayoutParams(-1, -2));

        TextView title = new TextView(this);
        title.setText(modernUi && pal.mono ? "QINS MENU" : getString(R.string.app_menu_title));
        title.setTextSize(22);
        title.setTypeface(modernUi && pal.mono ? Typeface.MONOSPACE : Typeface.SANS_SERIF, Typeface.BOLD);
        title.setTextColor(textCol);
        page.addView(title);

        TextView hint = new TextView(this);
        hint.setText(R.string.app_menu_hint);
        hint.setTextSize(12);
        hint.setTextColor(mutedCol);
        LinearLayout.LayoutParams hp = new LinearLayout.LayoutParams(-1, -2);
        hp.topMargin = dp(2);
        hp.bottomMargin = dp(12);
        page.addView(hint, hp);

        final boolean hideApps = getSharedPreferences("qins_launcher", MODE_PRIVATE)
                .getBoolean("hide_home_apps", false);

        // Software-update toggle card (Modern UI ON vs Stock QINS Classic OFF)
        addItem(page, modernUi
                ? "✓ עדכון ממשק QINS UI: מופעל (לחץ לכיבוי)"
                : "○ עדכון ממשק QINS UI: כבוי · לאונצ'ר מקורי (לחץ להפעלה)",
                true,
                new View.OnClickListener() {
            @Override public void onClick(View v) {
                boolean next = !modernUi;
                ThemeManager.setModernUiEnabled(AppMenuActivity.this, next);
                if (!next && bridgeMode) {
                    android.widget.Toast.makeText(AppMenuActivity.this,
                            "עדכון הממשק כובה — חוזר ללאונצ'ר המקורי של QINS",
                            android.widget.Toast.LENGTH_SHORT).show();
                    HomeModeManager.launchStockLauncher(AppMenuActivity.this);
                    finish();
                    return;
                }
                if (next && bridgeMode) {
                    HomeModeManager.activateSingleLauncherNow(AppMenuActivity.this);
                    finish();
                    return;
                }
                android.widget.Toast.makeText(AppMenuActivity.this,
                        next ? "עדכון הממשק הופעל" : "חזרת ללאונצ'ר הרגיל של QINS",
                        android.widget.Toast.LENGTH_SHORT).show();
                buildMenu();
            }
        });

        // Single-Launcher Bridge / Home Mode Card (eliminates dual-launcher chooser)
        LinearLayout homeCard = new LinearLayout(this);
        homeCard.setOrientation(LinearLayout.VERTICAL);
        homeCard.setPadding(dp(12), dp(10), dp(12), dp(10));
        GradientDrawable hcBg = new GradientDrawable();
        hcBg.setShape(GradientDrawable.RECTANGLE);
        hcBg.setColor(cardCol);
        hcBg.setCornerRadius(dp(modernUi ? (pal.mono ? 14 : 18) : 8));
        hcBg.setStroke(dp(1), borderCol);
        homeCard.setBackgroundDrawable(hcBg);

        TextView homeHeading = new TextView(this);
        homeHeading.setText(bridgeMode
                ? "מצב לאונצ'ר יחיד (אוטומטי · ללא נגישות)"
                : "מצב לאונצ'ר נפרד (גיבוי)");
        homeHeading.setTextSize(13);
        homeHeading.setTypeface(modernUi && pal.mono ? Typeface.MONOSPACE : Typeface.SANS_SERIF, Typeface.BOLD);
        homeHeading.setTextColor(accentCol);
        homeCard.addView(homeHeading);

        homeStatus = new TextView(this);
        updateHomeStatus();
        homeStatus.setTextSize(11);
        homeStatus.setTextColor(textCol);
        homeStatus.setPadding(0, dp(4), 0, dp(8));
        homeCard.addView(homeStatus);

        if (bridgeMode) {
            Button enableBridgeBtn = new Button(this);
            enableBridgeBtn.setText(singleActive && modernUi
                    ? "🏠 פתח מסך בית QINS (שירות העדכון פעיל ✓)"
                    : "⚡ הפעל עכשיו (לאונצ'ר יחיד · בלי בחירה)");
            if (!(singleActive && modernUi)) enableBridgeBtn.setTag("primary");
            enableBridgeBtn.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    HomeModeManager.activateSingleLauncherNow(AppMenuActivity.this);
                    finish();
                }
            });
            LinearLayout.LayoutParams ebLp = new LinearLayout.LayoutParams(-1, -2);
            ebLp.bottomMargin = dp(6);
            homeCard.addView(enableBridgeBtn, ebLp);

            Button switchFallbackBtn = new Button(this);
            switchFallbackBtn.setText("גיבוי: עבור למצב לאונצ'ר נפרד (רגיל)");
            switchFallbackBtn.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    HomeModeManager.setMode(AppMenuActivity.this, HomeModeManager.MODE_HOME_LAUNCHER);
                    android.widget.Toast.makeText(AppMenuActivity.this,
                            "עברת למצב לאונצ'ר נפרד — ניתן להגדיר כברירת מחדל.",
                            android.widget.Toast.LENGTH_SHORT).show();
                    buildMenu();
                }
            });
            homeCard.addView(switchFallbackBtn, new LinearLayout.LayoutParams(-1, -2));
        } else {
            if (!HomeModeManager.isQinsDefaultHome(this)) {
                Button setDefaultBtn = new Button(this);
                setDefaultBtn.setText("הגדר את QINS כברירת מחדל (תמיד)");
                setDefaultBtn.setTag("primary");
                setDefaultBtn.setOnClickListener(new View.OnClickListener() {
                    @Override public void onClick(View v) { chooseDefaultHome(); }
                });
                LinearLayout.LayoutParams sdLp = new LinearLayout.LayoutParams(-1, -2);
                sdLp.bottomMargin = dp(6);
                homeCard.addView(setDefaultBtn, sdLp);
            }
            Button switchBridgeBtn = new Button(this);
            switchBridgeBtn.setText("⚡ חזור למצב לאונצ'ר יחיד (ללא בחירת לאונצ'ר)");
            switchBridgeBtn.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    HomeModeManager.activateSingleLauncherNow(AppMenuActivity.this);
                    android.widget.Toast.makeText(AppMenuActivity.this,
                            "מצב לאונצ'ר יחיד הופעל אוטומטית!",
                            android.widget.Toast.LENGTH_SHORT).show();
                    finish();
                }
            });
            homeCard.addView(switchBridgeBtn, new LinearLayout.LayoutParams(-1, -2));
        }
        LinearLayout.LayoutParams hcLp = new LinearLayout.LayoutParams(-1, -2);
        hcLp.bottomMargin = dp(10);
        page.addView(homeCard, hcLp);

        addItem(page, "🎨 ערכת נושא מותאמת אישית (Good Lock)", false, new View.OnClickListener() {
            @Override public void onClick(View v) {
                startActivity(new Intent(AppMenuActivity.this, ThemeStudioActivity.class));
            }
        });

        addItem(page, hideApps
                ? "אפליקציות במסך הבית: מוסתרות (מסך נקי)"
                : "אפליקציות במסך הבית: מוצגות (לחץ להסתרה)",
                false,
                new View.OnClickListener() {
            @Override public void onClick(View v) {
                getSharedPreferences("qins_launcher", MODE_PRIVATE).edit()
                        .putBoolean("hide_home_apps", !hideApps).commit();
                buildMenu();
            }
        });

        final boolean instantLockAdmin = ScreenSleepController.isDeviceAdminActive(this);
        addItem(page, instantLockAdmin
                ? "✓ כיבוי מסך מיידי במקש ניתוק: פעיל (0ms)"
                : "🌙 כיבוי מסך מיידי במקש ניתוק (אופציונלי · מהיר יותר)",
                false,
                new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (instantLockAdmin) {
                    android.widget.Toast.makeText(AppMenuActivity.this,
                            "כיבוי מסך מיידי כבר מופעל — לחיצה על מקש הניתוק במסך הבית מכבה מיד את המסך.",
                            android.widget.Toast.LENGTH_SHORT).show();
                } else {
                    ScreenSleepController.requestDeviceAdmin(AppMenuActivity.this);
                }
            }
        });

        addItem(page, "🎵 הגדרות ווידג'ט מוזיקה", false, new View.OnClickListener() {
            @Override public void onClick(View v) {
                startActivity(new Intent(AppMenuActivity.this, MusicWidgetSettingsActivity.class));
            }
        });

        addItem(page, "⚡ פתח הגדרות מהירות (Quick Panel)", false, new View.OnClickListener() {
            @Override public void onClick(View v) {
                startActivity(new Intent(AppMenuActivity.this, QinsLauncherActivity.class).putExtra("open_quick_panel", true));
                finish();
            }
        });

        addItem(page, "🏠 " + getString(R.string.menu_home), false, new View.OnClickListener() {
            @Override public void onClick(View v) {
                startActivity(new Intent(AppMenuActivity.this, HomeStudioActivity.class));
                finish();
            }
        });

        addItem(page, "↩ " + getString(R.string.menu_close), false, new View.OnClickListener() {
            @Override public void onClick(View v) { finish(); }
        });

        setContentView(scroll);
        if (page.getChildCount() > 2) page.getChildAt(2).requestFocus();
    }

    private boolean isQinsDefaultHome() {
        return HomeModeManager.isQinsDefaultHome(this);
    }

    private void chooseDefaultHome() {
        if (isQinsDefaultHome()) {
            android.widget.Toast.makeText(this, "QINS כבר מוגדר כלאונצ'ר ברירת המחדל.",
                    android.widget.Toast.LENGTH_SHORT).show();
            return;
        }
        Intent home = new Intent(Intent.ACTION_MAIN);
        home.addCategory(Intent.CATEGORY_HOME);
        home.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try {
            Intent homeSettings = new Intent("android.settings.HOME_SETTINGS");
            if (homeSettings.resolveActivity(getPackageManager()) != null) {
                startActivity(homeSettings);
                return;
            }
        } catch (RuntimeException ignored) { }

        android.content.pm.ResolveInfo current = null;
        try {
            current = getPackageManager().resolveActivity(home,
                    android.content.pm.PackageManager.MATCH_DEFAULT_ONLY);
        } catch (RuntimeException ignored) { }
        if (current != null && current.activityInfo != null &&
                !getPackageName().equals(current.activityInfo.packageName) &&
                !"android".equals(current.activityInfo.packageName)) {
            try {
                Intent details = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.parse("package:" + current.activityInfo.packageName));
                startActivity(details);
                android.widget.Toast.makeText(this,
                        "לחץ 'נקה ברירות מחדל' (Clear defaults), ואז לחץ מקש בית ובחר QINS Home → תמיד.",
                        android.widget.Toast.LENGTH_LONG).show();
                return;
            } catch (RuntimeException ignored) { }
        }
        try {
            startActivity(home);
        } catch (RuntimeException error) {
            android.widget.Toast.makeText(this,
                    "לחץ על מקש הבית, בחר QINS Home, ולחץ 'תמיד' (Always).",
                    android.widget.Toast.LENGTH_LONG).show();
        }
    }

    private void addItem(LinearLayout page, String label, boolean primary, View.OnClickListener listener) {
        Button item = new Button(this);
        item.setText(label);
        if (primary) item.setTag("primary");
        item.setFocusable(true);
        item.setFocusableInTouchMode(false);
        item.setOnClickListener(listener);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.bottomMargin = dp(8);
        page.addView(item, params);
    }
}
