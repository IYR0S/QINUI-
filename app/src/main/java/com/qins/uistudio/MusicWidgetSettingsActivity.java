package com.qins.uistudio;

import android.content.Intent;
import android.content.pm.ResolveInfo;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.app.AlertDialog;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/** Music widget editor. All controls are focusable for physical D-pad navigation. */
public class MusicWidgetSettingsActivity extends StudioActivity {
    private static final String PREFS = "qins_music_widget";
    private String selectedPackage = "";
    private String selectedLabel = "Automatic (active player)";
    private CheckBox artwork, title, artist, controls;
    private TextView playerSummary;
    private TextView accessSummary;
    private int dp(float v) { return (int)(v * getResources().getDisplayMetrics().density + 0.5f); }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        android.content.SharedPreferences p = getSharedPreferences(PREFS, MODE_PRIVATE);
        selectedPackage = p.getString("player_package", "");
        artwork = null;
        buildPage();
    }

    @Override protected void onResume() {
        super.onResume();
        refreshAccessSummary();
    }

    private void buildPage() {
        final ThemeManager.Appearance a = ThemeManager.getAppearance(this);
        final boolean modern = ThemeManager.isModernUiEnabled(this);
        final QinsuiQuickSettingsManager.OemPalette pal =
                QinsuiQuickSettingsManager.OemPalette.forContext(this, a.id);
        final int bgCol = modern ? pal.bg : a.background;
        final int textCol = modern ? pal.text : a.text;
        final int mutedCol = modern ? pal.muted : a.muted;
        ScrollView scroll = new ScrollView(this);
        scroll.setFocusable(false);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(bgCol);
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(16), dp(16), dp(16), dp(22));
        page.setBackgroundColor(bgCol);
        scroll.addView(page, new ScrollView.LayoutParams(-1, -2));
        TextView heading = new TextView(this);
        heading.setText("עורך ווידג'ט מוזיקה");
        heading.setTextSize(20);
        heading.setTextColor(textCol);
        page.addView(heading);
        TextView hint = new TextView(this);
        hint.setText("הווידג'ט מזהה גם התראות מדיה וגם שידורי נגן מובנה של אנדרואיד 4.4.");
        hint.setTextColor(mutedCol);
        hint.setTextSize(12);
        page.addView(hint);

        accessSummary = new TextView(this);
        accessSummary.setTextSize(12);
        accessSummary.setPadding(0, dp(10), 0, dp(4));
        page.addView(accessSummary);
        addButton(page, "הפעל / נהל גישה להתראות מוזיקה", new View.OnClickListener() {
            @Override public void onClick(View v) { openNotificationAccessSettings(); }
        });

        playerSummary = new TextView(this);
        playerSummary.setTextColor(textCol);
        playerSummary.setTextSize(14);
        playerSummary.setPadding(0, dp(12), 0, dp(5));
        page.addView(playerSummary);
        addButton(page, "בחר נגן מוזיקה ברירת מחדל", new View.OnClickListener() {
            @Override public void onClick(View v) { showPlayerPicker(); }
        });

        android.content.SharedPreferences p = getSharedPreferences(PREFS, MODE_PRIVATE);
        artwork = addCheck(page, "הצג עטיפת אלבום", p.getBoolean("show_artwork", true));
        title = addCheck(page, "הצג שם שיר", p.getBoolean("show_title", true));
        artist = addCheck(page, "הצג שם אמן / פרטים", p.getBoolean("show_artist", true));
        controls = addCheck(page, "הצג כפתורי שליטה (הקודם / נגן / הבא)", p.getBoolean("show_controls", true));

        addButton(page, "תצוגה מקדימה", new View.OnClickListener() {
            @Override public void onClick(View v) { showPreview(); }
        });
        Button saveBtn = new Button(this);
        saveBtn.setText("✓ שמור הגדרות ווידג'ט מוזיקה");
        saveBtn.setTag("primary");
        saveBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { saveSettings(); }
        });
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(-1, -2);
        slp.topMargin = dp(8);
        page.addView(saveBtn, slp);
        addButton(page, "↩ חזרה", new View.OnClickListener() {
            @Override public void onClick(View v) { finish(); }
        });
        setContentView(scroll);
        refreshPlayerSummary();
        refreshAccessSummary();
        if (page.getChildCount() > 2) page.getChildAt(2).requestFocus();
    }

    private void refreshAccessSummary() {
        if (accessSummary == null) return;
        boolean enabled = NotificationBridgeService.isAccessEnabled(this);
        QinsuiQuickSettingsManager.OemPalette pal = QinsuiQuickSettingsManager.OemPalette.forContext(
                this, ThemeManager.getAppearance(this).id);
        accessSummary.setText(enabled
                ? "✓ גישת התראות פעילה: זיהוי מלא של שיר, אמן, עטיפה וכפתורי נגן."
                : "ℹ גישת התראות כבויה (הווידג'ט עדיין שולט בנגן דרך שידורי מערכת; הפעלת גישה מוסיפה עטיפות ושירים נוספים).");
        accessSummary.setTextColor(enabled ? pal.muted : 0xFFE8A44A);
    }

    private void openNotificationAccessSettings() {
        try {
            Intent settings = new Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS");
            if (settings.resolveActivity(getPackageManager()) != null) {
                startActivity(settings);
                return;
            }
        } catch (RuntimeException ignored) { }
        try {
            startActivity(new Intent("android.settings.SETTINGS"));
            android.widget.Toast.makeText(this,
                    "Open Security > Notification access and enable QINS UI Studio.",
                    android.widget.Toast.LENGTH_LONG).show();
        } catch (RuntimeException error) {
            android.widget.Toast.makeText(this, "Notification access settings are unavailable on this firmware.",
                    android.widget.Toast.LENGTH_LONG).show();
        }
    }

    private CheckBox addCheck(LinearLayout page, String label, boolean checked) {
        CheckBox box = new CheckBox(this);
        box.setText(label);
        box.setTextSize(15);
        box.setChecked(checked);
        box.setFocusable(true);
        box.setFocusableInTouchMode(false);
        page.addView(box, new LinearLayout.LayoutParams(-1, dp(48)));
        return box;
    }

    private void addButton(LinearLayout page, String label, View.OnClickListener action) {
        Button button = new Button(this);
        button.setText(label);
        button.setFocusable(true);
        button.setFocusableInTouchMode(false);
        button.setOnClickListener(action);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = dp(5);
        page.addView(button, lp);
    }

    private void showPlayerPicker() {
        final ArrayList<String> packages = new ArrayList<String>();
        final ArrayList<String> labels = new ArrayList<String>();
        packages.add("");
        labels.add("Automatic (active player)");
        Intent query = new Intent(Intent.ACTION_MAIN);
        query.addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> apps = getPackageManager().queryIntentActivities(query, 0);
        Collections.sort(apps, new Comparator<ResolveInfo>() {
            @Override public int compare(ResolveInfo a, ResolveInfo b) {
                return String.valueOf(a.loadLabel(getPackageManager())).compareToIgnoreCase(
                        String.valueOf(b.loadLabel(getPackageManager())));
            }
        });
        for (ResolveInfo info : apps) {
            String pkg = info.activityInfo == null ? "" : info.activityInfo.packageName;
            if (pkg.length() == 0 || packages.contains(pkg)) continue;
            packages.add(pkg);
            labels.add(String.valueOf(info.loadLabel(getPackageManager())));
        }
        int selected = packages.indexOf(selectedPackage);
        new AlertDialog.Builder(this).setTitle("Default music app")
                .setSingleChoiceItems(labels.toArray(new String[labels.size()]), Math.max(0, selected),
                        new android.content.DialogInterface.OnClickListener() {
                    @Override public void onClick(android.content.DialogInterface dialog, int which) {
                        selectedPackage = packages.get(which);
                        selectedLabel = labels.get(which);
                        dialog.dismiss();
                        refreshPlayerSummary();
                    }
                }).setNegativeButton(android.R.string.cancel, null).show();
    }

    private void refreshPlayerSummary() {
        if (selectedPackage.length() == 0) selectedLabel = "Automatic (active player)";
        else if (selectedLabel.equals("Automatic (active player)")) {
            try {
                android.content.pm.ApplicationInfo info = getPackageManager().getApplicationInfo(selectedPackage, 0);
                selectedLabel = String.valueOf(getPackageManager().getApplicationLabel(info));
            } catch (Exception ignored) { selectedLabel = selectedPackage; }
        }
        playerSummary.setText("Selected player: " + selectedLabel);
    }

    private void showPreview() {
        final ThemeManager.Appearance a = ThemeManager.getAppearance(this);
        LinearLayout preview = new LinearLayout(this);
        preview.setOrientation(LinearLayout.HORIZONTAL);
        preview.setPadding(dp(12), dp(12), dp(12), dp(12));
        KeyboardSupport.setRaisedSurface(preview, a.surface, a.border, a.accent,
                dp(a.cardCornerDp));
        if (artwork.isChecked()) {
            TextView art = new TextView(this);
            art.setText("♪");
            art.setTextSize(30);
            art.setTextColor(a.accent);
            art.setGravity(android.view.Gravity.CENTER);
            preview.addView(art, new LinearLayout.LayoutParams(dp(58), dp(58)));
        }
        LinearLayout text = new LinearLayout(this);
        text.setOrientation(LinearLayout.VERTICAL);
        if (title.isChecked()) {
            TextView song = new TextView(this); song.setText("Song title preview"); song.setTextSize(16); song.setTextColor(a.text);
            text.addView(song);
        }
        if (artist.isChecked()) {
            TextView performer = new TextView(this); performer.setText("Artist / track details"); performer.setTextSize(12); performer.setTextColor(a.muted);
            text.addView(performer);
        }
        preview.addView(text, new LinearLayout.LayoutParams(0, -2, 1));
        if (controls.isChecked()) {
            TextView buttons = new TextView(this); buttons.setText("‹     ▶ / Ⅱ     ›"); buttons.setTextSize(16);
            buttons.setTextColor(a.accent);
            buttons.setGravity(android.view.Gravity.CENTER);
            preview.addView(buttons, new LinearLayout.LayoutParams(-2, -1));
        }
        new AlertDialog.Builder(this).setTitle("Widget preview").setView(preview)
                .setPositiveButton(android.R.string.ok, null).show();
    }

    private void saveSettings() {
        boolean saved = getSharedPreferences(PREFS, MODE_PRIVATE).edit()
                .putString("player_package", selectedPackage)
                .putBoolean("show_artwork", artwork.isChecked())
                .putBoolean("show_title", title.isChecked())
                .putBoolean("show_artist", artist.isChecked())
                .putBoolean("show_controls", controls.isChecked())
                .commit();
        if (saved) {
            sendBroadcast(new Intent(NotificationBridgeService.ACTION_SETTINGS_CHANGED).setPackage(getPackageName()));
            sendBroadcast(new Intent(NotificationBridgeService.ACTION_CHANGED).setPackage(getPackageName()));
            android.widget.Toast.makeText(this, "Music Widget settings saved.", android.widget.Toast.LENGTH_SHORT).show();
            finish();
        } else {
            android.widget.Toast.makeText(this, "Could not save settings.", android.widget.Toast.LENGTH_LONG).show();
        }
    }
}
