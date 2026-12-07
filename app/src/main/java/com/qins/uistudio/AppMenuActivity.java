package com.qins.uistudio;

import android.content.Intent;
import android.net.Uri;
import android.provider.Settings;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** Physical-key navigable in-app menu. */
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
        if (homeStatus != null) updateHomeStatus();
    }

    private void updateHomeStatus() {
        homeStatus.setText(isQinsDefaultHome() ?
                "Status: QINS is the default Home app." :
                "Status: QINS is not the default Home app.");
    }

    private void buildMenu() {
        final ThemeManager.Appearance a = ThemeManager.getAppearance(this);
        ScrollView scroll = new ScrollView(this);
        scroll.setFocusable(false);
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(20), dp(24), dp(20), dp(24));
        page.setBackgroundColor(a.background);
        scroll.addView(page);

        TextView title = new TextView(this);
        title.setText(R.string.app_menu_title);
        title.setTextSize(26);
        title.setTextColor(a.text);
        page.addView(title);

        TextView hint = new TextView(this);
        hint.setText(R.string.app_menu_hint);
        hint.setTextSize(14);
        hint.setTextColor(a.muted);
        LinearLayout.LayoutParams hp = new LinearLayout.LayoutParams(-1, -2);
        hp.bottomMargin = dp(18);
        page.addView(hint, hp);

        final boolean modernUi = ThemeManager.isModernUiEnabled(this);
        final boolean hideApps = getSharedPreferences("qins_launcher", MODE_PRIVATE)
                .getBoolean("hide_home_apps", false);

        addItem(page, modernUi
                ? "עדכון ממשק QINS UI: מופעל (לחץ לכיבוי)"
                : "עדכון ממשק QINS UI: כבוי · לאונצ'ר רגיל (לחץ להפעלה)",
                new View.OnClickListener() {
            @Override public void onClick(View v) {
                ThemeManager.setModernUiEnabled(AppMenuActivity.this, !modernUi);
                android.widget.Toast.makeText(AppMenuActivity.this,
                        !modernUi ? "עדכון הממשק הופעל" : "חזרת לעיצוב הלאונצ'ר הרגיל של QINS",
                        android.widget.Toast.LENGTH_SHORT).show();
                buildMenu();
            }
        });
        addItem(page, hideApps
                ? "אפליקציות במסך הבית: מוסתרות (מסך נקי)"
                : "אפליקציות במסך הבית: מוצגות (לחץ להסתרה)",
                new View.OnClickListener() {
            @Override public void onClick(View v) {
                getSharedPreferences("qins_launcher", MODE_PRIVATE).edit()
                        .putBoolean("hide_home_apps", !hideApps).commit();
                buildMenu();
            }
        });
        addItem(page, R.string.menu_dashboard, new View.OnClickListener() {
            @Override public void onClick(View v) {
                Intent intent = new Intent(AppMenuActivity.this, MainActivity.class);
                intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
                startActivity(intent);
                finish();
            }
        });
        addItem(page, "Quick Panel", new View.OnClickListener() {
            @Override public void onClick(View v) {
                startActivity(new Intent(AppMenuActivity.this, QinsLauncherActivity.class).putExtra("open_quick_panel", true));
                finish();
            }
        });
        addItem(page, "Music Widget settings", new View.OnClickListener() {
            @Override public void onClick(View v) {
                startActivity(new Intent(AppMenuActivity.this, MusicWidgetSettingsActivity.class));
            }
        });
        addItem(page, "Set QINS as default Home launcher", new View.OnClickListener() {
            @Override public void onClick(View v) { chooseDefaultHome(); }
        });
        TextView homeHeading = new TextView(this);
        homeHeading.setText("Default Home Launcher");
        homeHeading.setTextSize(18);
        homeHeading.setTextColor(a.text);
        homeHeading.setPadding(0, dp(14), 0, dp(4));
        page.addView(homeHeading);
        homeStatus = new TextView(this);
        updateHomeStatus();
        homeStatus.setTextSize(13);
        homeStatus.setTextColor(a.muted);
        page.addView(homeStatus);
        TextView homeHelp = new TextView(this);
        homeHelp.setText("Android 4.4: if another launcher is already selected, clear its defaults in App info, then press the physical Home key and choose QINS Home → Always.");
        homeHelp.setTextSize(12);
        homeHelp.setTextColor(a.muted);
        homeHelp.setPadding(0, dp(5), 0, dp(8));
        page.addView(homeHelp);
        addItem(page, R.string.menu_home, new View.OnClickListener() {
            @Override public void onClick(View v) {
                startActivity(new Intent(AppMenuActivity.this, HomeStudioActivity.class));
                finish();
            }
        });
        addItem(page, R.string.menu_themes, new View.OnClickListener() {
            @Override public void onClick(View v) {
                startActivity(new Intent(AppMenuActivity.this, ThemeStudioActivity.class));
                finish();
            }
        });
        addItem(page, R.string.menu_close, new View.OnClickListener() {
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
            android.widget.Toast.makeText(this, "QINS is already the default Home launcher.",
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
            // Android 4.4 has no public Home-settings action on every firmware.
            // Open the currently preferred launcher's App info so its Clear defaults
            // button is one step away; then the physical Home key presents the chooser.
            try {
                Intent details = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.parse("package:" + current.activityInfo.packageName));
                startActivity(details);
                android.widget.Toast.makeText(this,
                        "In App info, choose Clear defaults. Then press the physical Home key and select QINS Home (Always).",
                        android.widget.Toast.LENGTH_LONG).show();
                return;
            } catch (RuntimeException ignored) { }
        }
        try {
            // Without a preferred Home app, Android itself presents its Home resolver.
            startActivity(home);
        } catch (RuntimeException error) {
            android.widget.Toast.makeText(this,
                    "Press the physical Home key, choose QINS Home, then select Always.",
                    android.widget.Toast.LENGTH_LONG).show();
        }
    }

    private void addItem(LinearLayout page, String label, View.OnClickListener listener) {
        addItemView(page, label, listener);
    }

    private void addItem(LinearLayout page, int label, View.OnClickListener listener) {
        addItemView(page, getString(label), listener);
    }

    private void addItemView(LinearLayout page, String label, View.OnClickListener listener) {
        Button item = new Button(this);
        item.setText(label);
        item.setFocusable(true);
        item.setFocusableInTouchMode(false);
        item.setOnClickListener(listener);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.bottomMargin = dp(8);
        page.addView(item, params);
    }
}
