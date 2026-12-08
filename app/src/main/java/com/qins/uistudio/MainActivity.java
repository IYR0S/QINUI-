package com.qins.uistudio;

import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.util.Log;
import android.view.KeyEvent;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/**
 * Minimal API-19-safe Studio entry screen, themed dynamically to the active OEM appearance.
 */
public class MainActivity extends StudioActivity {
    private static final String TAG = "QINS-Studio";

    @Override
    public void onCreate(Bundle state) {
        Log.i(TAG, "MainActivity onCreate: entered");
        setTheme(R.style.AppTheme);
        super.onCreate(state);
        try {
            showDashboard();
        } catch (Throwable error) {
            Log.e(TAG, "Dashboard creation failed", error);
            showFailure(error);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        try { showDashboard(); } catch (Throwable ignored) { }
    }

    private int dp(float value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    private void showDashboard() {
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

        final LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(16), dp(18), dp(16), dp(18));
        page.setFocusable(false);
        page.setBackgroundColor(bgCol);
        scroll.addView(page, new ScrollView.LayoutParams(-1, -2));

        TextView title = new TextView(this);
        title.setText(modern && pal.mono ? "QINS UI STUDIO" : "QINS UI Studio");
        title.setTextSize(22);
        title.setTypeface(modern && pal.mono ? Typeface.MONOSPACE : Typeface.SANS_SERIF, Typeface.BOLD);
        title.setTextColor(textCol);
        page.addView(title, new LinearLayout.LayoutParams(-1, -2));

        TextView hint = new TextView(this);
        hint.setText("ניווט מלא במקשי החצים ו-OK · לחץ חזרה ליציאה");
        hint.setTextSize(12);
        hint.setTextColor(mutedCol);
        LinearLayout.LayoutParams hintParams = new LinearLayout.LayoutParams(-1, -2);
        hintParams.topMargin = dp(2);
        hintParams.bottomMargin = dp(14);
        page.addView(hint, hintParams);

        HomeModeManager.applyHomeAliasState(this);
        boolean bridgeMode = HomeModeManager.isBridgeModeEnabled(this);
        boolean bridgeActive = HomeModeManager.isAccessibilityBridgeEnabled(this);

        if (bridgeMode && !bridgeActive) {
            Button activateBtn = new Button(this);
            activateBtn.setText("⚡ הפעל עדכון ממשק (לאונצ'ר יחיד · ללא בחירה)");
            activateBtn.setTag("primary");
            activateBtn.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    ThemeManager.setModernUiEnabled(MainActivity.this, true);
                    HomeModeManager.openAccessibilitySettings(MainActivity.this);
                }
            });
            LinearLayout.LayoutParams abLp = new LinearLayout.LayoutParams(-1, -2);
            abLp.bottomMargin = dp(8);
            page.addView(activateBtn, abLp);
        }

        addButton(page, "🎨 סטודיו ערכות נושא (Good Lock)", ThemeStudioActivity.class, !bridgeMode || bridgeActive);
        addButton(page, "⚙ תפריט הגדרות ומצב לאונצ'ר יחיד", AppMenuActivity.class, false);
        addButton(page, "🏠 סטודיו מסך בית", HomeStudioActivity.class, false);
        addButton(page, "🎵 הגדרות ווידג'ט מוזיקה", MusicWidgetSettingsActivity.class, false);
        addButton(page, "⇄ " + getString(R.string.w2q_qin_app_name), com.qins.uistudio.bt.BtTransferActivity.class, false);
        addButton(page, "↩ פתח מסך בית QINS", QinsLauncherActivity.class, false);

        setContentView(scroll);
        if (page.getChildCount() > 2) page.getChildAt(2).requestFocus();
    }

    private void addButton(LinearLayout page, String label, final Class<?> target, boolean primary) {
        Button button = new Button(this);
        button.setText(label);
        button.setTag(primary ? "primary" : null);
        button.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View view) {
                try {
                    startActivity(new Intent(MainActivity.this, target));
                } catch (Throwable error) {
                    Log.e(TAG, "Could not open " + target.getSimpleName(), error);
                    showFailure(error);
                }
            }
        });
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.bottomMargin = dp(8);
        page.addView(button, params);
    }

    private void showFailure(Throwable error) {
        String detail = error.getClass().getName() + ": " + error.getMessage();
        TextView message = new TextView(this);
        message.setText("QINS Studio error\n\n" + detail
                + "\n\nSend this message to the developer.");
        message.setTextSize(16);
        message.setPadding(dp(16), dp(16), dp(16), dp(16));
        try {
            setContentView(message);
        } catch (Throwable ignored) {
            android.widget.Toast.makeText(this, detail, android.widget.Toast.LENGTH_LONG).show();
        }
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (keyCode == KeyEvent.KEYCODE_MENU) {
            try {
                startActivity(new Intent(this, AppMenuActivity.class));
            } catch (Throwable error) {
                Log.e(TAG, "Could not open app menu", error);
                showFailure(error);
            }
            return true;
        }
        return super.onKeyDown(keyCode, event);
    }
}
