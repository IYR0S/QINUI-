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
        boolean def = isQinsDefaultHome();
        homeStatus.setText(def
                ? "✓ מוגדר כלאונצ'ר ברירת מחדל — לא תידרש בחירה חוזרת. לשינוי בין הממשק החדש לרגיל השתמש במתג למעלה."
                : "⚠ עדיין לא מוגדר כברירת מחדל — לחץ למטה ובחר QINS Home → תמיד (Always) כדי שלא ישאל כל פעם.");
    }

    private void buildMenu() {
        final ThemeManager.Appearance a = ThemeManager.getAppearance(this);
        final boolean modernUi = ThemeManager.isModernUiEnabled(this);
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
                : "○ עדכון ממשק QINS UI: כבוי · לאונצ'ר רגיל (לחץ להפעלה)",
                true,
                new View.OnClickListener() {
            @Override public void onClick(View v) {
                ThemeManager.setModernUiEnabled(AppMenuActivity.this, !modernUi);
                android.widget.Toast.makeText(AppMenuActivity.this,
                        !modernUi ? "עדכון הממשק הופעל" : "חזרת לעיצוב הלאונצ'ר הרגיל של QINS",
                        android.widget.Toast.LENGTH_SHORT).show();
                buildMenu();
            }
        });

        // Default Home Launcher card (eliminates repeated launcher picker prompt)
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
        homeHeading.setText("לאונצ'ר ברירת מחדל (בלי לבחור כל פעם)");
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

        if (!isQinsDefaultHome()) {
            Button setDefaultBtn = new Button(this);
            setDefaultBtn.setText("הגדר את QINS כברירת מחדל (תמיד)");
            setDefaultBtn.setTag("primary");
            setDefaultBtn.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { chooseDefaultHome(); }
            });
            homeCard.addView(setDefaultBtn, new LinearLayout.LayoutParams(-1, -2));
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
        try {
            Intent home = new Intent(Intent.ACTION_MAIN);
            home.addCategory(Intent.CATEGORY_HOME);
            android.content.pm.ResolveInfo resolved = getPackageManager().resolveActivity(home,
                    android.content.pm.PackageManager.MATCH_DEFAULT_ONLY);
            return resolved != null && resolved.activityInfo != null &&
                    getPackageName().equals(resolved.activityInfo.packageName);
        } catch (RuntimeException ignored) { return false; }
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
