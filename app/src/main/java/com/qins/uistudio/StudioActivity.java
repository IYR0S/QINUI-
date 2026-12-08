package com.qins.uistudio;

import android.app.Activity;
import android.content.Intent;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CheckBox;

/**
 * Shared app shell: applies the active OEM palette (One UI 9 / Android 16 / Nothing OS 3
 * + Light/Dark + Custom user colors) to every Studio screen and button.
 */
public abstract class StudioActivity extends Activity {
    private int dp(float value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    @Override protected void onResume() {
        super.onResume();
        refreshSharedTheme();
    }

    @Override public void setContentView(View view) {
        super.setContentView(view);
        applyTheme(view);
    }

    @Override public void setContentView(View view, ViewGroup.LayoutParams params) {
        super.setContentView(view, params);
        applyTheme(view);
    }

    protected final void refreshSharedTheme() {
        ViewGroup content = (ViewGroup) findViewById(android.R.id.content);
        if (content != null && content.getChildCount() > 0) {
            applyTheme(content.getChildAt(0));
        }
    }

    private void applyTheme(View root) {
        ThemeManager.Appearance appearance = ThemeManager.getAppearance(this);
        if (!ThemeManager.isModernUiEnabled(this)) {
            root.setBackgroundColor(appearance.background);
            styleLegacyButtons(root, appearance.surface, appearance.border,
                    appearance.focus, appearance.text, dp(8));
            return;
        }
        QinsuiQuickSettingsManager.OemPalette pal =
                QinsuiQuickSettingsManager.OemPalette.forContext(this, appearance.id);
        root.setBackgroundColor(pal.bg);
        styleOemControls(root, pal);
    }

    private void styleOemControls(View view, QinsuiQuickSettingsManager.OemPalette pal) {
        if (view instanceof Button || view instanceof CheckBox) {
            if (!"skip-auto-style".equals(view.getTag())) {
                boolean primary = "primary".equals(view.getTag());
                KeyboardSupport.styleOemButton(view, pal, primary);
            }
        }
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                styleOemControls(group.getChildAt(i), pal);
            }
        }
    }

    private void styleLegacyButtons(View view, int fill, int border, int focus, int text, int radius) {
        if (view instanceof Button || view instanceof CheckBox) {
            if (!"skip-auto-style".equals(view.getTag())) {
                KeyboardSupport.styleFocusable(view, fill, border, focus, text, radius);
                if (view instanceof Button) ((Button) view).setAllCaps(false);
            }
        }
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                styleLegacyButtons(group.getChildAt(i), fill, border, focus, text, radius);
            }
        }
    }

    @Override public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (keyCode == KeyEvent.KEYCODE_MENU && !(this instanceof AppMenuActivity)) {
            startActivity(new Intent(this, AppMenuActivity.class));
            return true;
        }
        return super.onKeyDown(keyCode, event);
    }
}
