package com.qins.uistudio;

import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.util.List;

/**
 * Good Lock (Theme Park) style Custom Theme Studio operated entirely by physical keys.
 * Lets users customize Focus/Cursor color, Accent, Surface/Cards, Background, and Text,
 * preview changes live with the Good Lock target circle indicator, and save/load custom themes.
 */
public class ThemeStudioActivity extends StudioActivity {
    private static final String[] ROLE_KEYS = new String[] {"focus", "accent", "surface", "background", "text"};
    private static final String[] ROLE_NAMES = new String[] {
            "1 · צבע סמן (פוקוס)",
            "2 · צבע הדגשה (אריחים וסליידר)",
            "3 · כרטיסים ופאנלים",
            "4 · רקע מסך ווילון",
            "5 · טקסט ושעון"
    };
    private static final String[] SWATCH_NAMES = new String[] {
            "ברירת מחדל של המערכת",
            "כחול סמסונג",
            "אדום Nothing",
            "מנטה Pixel",
            "סגול ניאון",
            "טורקיז / ציאן",
            "זהב / ענבר",
            "ורוד קורל",
            "שחור OLED",
            "פחם כהה",
            "לבן נקי"
    };
    private static final int[] SWATCH_COLORS = new int[] {
            0,
            0xFF3B82F6,
            0xFFD71921,
            0xFF4FB380,
            0xFF8B5CF6,
            0xFF06B6D4,
            0xFFF59E0B,
            0xFFEC4899,
            0xFF000000,
            0xFF1A1C22,
            0xFFFFFFFF
    };

    private String editingId;
    private int[] colors = new int[5];
    private int[] defaults = new int[5];
    private GoodLockThemePreviewView preview;
    private Button[] roleButtons = new Button[5];

    private int dp(float value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        loadCurrentColors();
        buildScreen();
    }

    private void loadCurrentColors() {
        ThemeManager.Appearance current = ThemeManager.getAppearance(this);
        editingId = ThemeManager.isModernUiEnabled(this) ? current.id : ThemeManager.APPEARANCE_GALAXY;
        QinsuiQuickSettingsManager.OemPalette basePal = QinsuiQuickSettingsManager.OemPalette.forTheme(
                QinsuiQuickSettingsManager.OemPalette.themeForAppearanceId(editingId),
                ThemeManager.isEffectiveDarkMode(this, editingId));
        defaults[0] = basePal.focus;
        defaults[1] = basePal.accent;
        defaults[2] = basePal.card;
        defaults[3] = basePal.bg;
        defaults[4] = basePal.text;

        for (int i = 0; i < 5; i++) {
            colors[i] = ThemeManager.getCustomColor(this, editingId, ROLE_KEYS[i], defaults[i]);
        }
    }

    private void buildScreen() {
        final QinsuiQuickSettingsManager.OemPalette pal =
                QinsuiQuickSettingsManager.OemPalette.forContext(this, editingId);
        ScrollView scroll = new ScrollView(this);
        scroll.setFocusable(false);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(pal.bg);

        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(12), dp(12), dp(12), dp(18));
        page.setBackgroundColor(pal.bg);
        scroll.addView(page, new ScrollView.LayoutParams(-1, -2));

        TextView title = new TextView(this);
        title.setText(pal.mono ? "THEME STUDIO · GOOD LOCK" : "סטודיו ערכות נושא · Good Lock");
        title.setTextSize(17);
        title.setTypeface(pal.mono ? Typeface.MONOSPACE : Typeface.SANS_SERIF, Typeface.BOLD);
        title.setTextColor(pal.text);
        page.addView(title);

        TextView subtitle = new TextView(this);
        subtitle.setText("העיגול בתצוגה מראה בדיוק איזה אלמנט משתנה כרגע");
        subtitle.setTextSize(11);
        subtitle.setTextColor(pal.muted);
        LinearLayout.LayoutParams subLp = new LinearLayout.LayoutParams(-1, -2);
        subLp.bottomMargin = dp(8);
        page.addView(subtitle, subLp);

        // Live Good Lock Preview
        preview = new GoodLockThemePreviewView(this);
        preview.setThemePreview(editingId, colors[0], colors[1], colors[2], colors[3], colors[4]);
        preview.setHighlightedRole(GoodLockThemePreviewView.ROLE_FOCUS);
        LinearLayout.LayoutParams pvLp = new LinearLayout.LayoutParams(-1, dp(148));
        pvLp.bottomMargin = dp(10);
        page.addView(preview, pvLp);

        // Base OEM selector pills (One UI 9 / Android 16 / Nothing OS 3)
        LinearLayout baseRow = new LinearLayout(this);
        baseRow.setOrientation(LinearLayout.HORIZONTAL);
        baseRow.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        final String[] ids = new String[] {
                ThemeManager.APPEARANCE_GALAXY, ThemeManager.APPEARANCE_PIXEL, ThemeManager.APPEARANCE_NOTHING
        };
        final String[] names = new String[] {"One UI 9", "Android 16", "Nothing 3"};
        for (int i = 0; i < ids.length; i++) {
            final String id = ids[i];
            Button b = new Button(this);
            b.setText(names[i] + (id.equals(editingId) ? " ✓" : ""));
            b.setTextSize(10);
            if (id.equals(editingId)) b.setTag("primary");
            b.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    ThemeManager.setModernUiEnabled(ThemeStudioActivity.this, true);
                    ThemeManager.applyAppearance(ThemeStudioActivity.this, id);
                    loadCurrentColors();
                    buildScreen();
                }
            });
            LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(0, dp(36), 1f);
            blp.setMargins(dp(2), 0, dp(2), dp(8));
            baseRow.addView(b, blp);
        }
        page.addView(baseRow, new LinearLayout.LayoutParams(-1, -2));

        // 5 Customizable Roles with live Good Lock target circle tracking on focus!
        for (int i = 0; i < 5; i++) {
            final int roleIdx = i;
            final Button roleBtn = new Button(this);
            roleButtons[i] = roleBtn;
            updateRoleButtonAppearance(roleBtn, roleIdx);
            roleBtn.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
            roleBtn.setTextSize(12);
            roleBtn.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    preview.setHighlightedRole(roleIdx);
                    openSwatchPicker(roleIdx);
                }
            });
            LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(-1, dp(42));
            rp.bottomMargin = dp(6);
            page.addView(roleBtn, rp);
        }

        // Action Buttons: Apply, Save as Custom Theme, Saved Themes, Reset
        Button applyBtn = new Button(this);
        applyBtn.setText("✓ החל שינויים על הממשק");
        applyBtn.setTag("primary");
        applyBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                applyWorkingColors();
                Toast.makeText(ThemeStudioActivity.this, "הצבעים הוחלו בהצלחה", Toast.LENGTH_SHORT).show();
                buildScreen();
            }
        });
        LinearLayout.LayoutParams apLp = new LinearLayout.LayoutParams(-1, dp(42));
        apLp.topMargin = dp(6);
        apLp.bottomMargin = dp(6);
        page.addView(applyBtn, apLp);

        Button savePresetBtn = new Button(this);
        savePresetBtn.setText("💾 שמור כערכת נושא מותאמת אישית");
        savePresetBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { showSavePresetDialog(); }
        });
        LinearLayout.LayoutParams spLp = new LinearLayout.LayoutParams(-1, dp(40));
        spLp.bottomMargin = dp(6);
        page.addView(savePresetBtn, spLp);

        List<ThemeManager.CustomThemePreset> presets = ThemeManager.getCustomThemePresets(this);
        Button loadPresetBtn = new Button(this);
        loadPresetBtn.setText("📂 ערכות מותאמות שמורות (" + presets.size() + ")");
        loadPresetBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { showSavedPresetsDialog(); }
        });
        LinearLayout.LayoutParams lpLp = new LinearLayout.LayoutParams(-1, dp(40));
        lpLp.bottomMargin = dp(6);
        page.addView(loadPresetBtn, lpLp);

        Button resetBtn = new Button(this);
        resetBtn.setText("↺ איפוס לצבעי המקור");
        resetBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                ThemeManager.clearCustomColors(ThemeStudioActivity.this, editingId);
                loadCurrentColors();
                Toast.makeText(ThemeStudioActivity.this, "אופס לצבעי ברירת המחדל", Toast.LENGTH_SHORT).show();
                buildScreen();
            }
        });
        LinearLayout.LayoutParams rsLp = new LinearLayout.LayoutParams(-1, dp(40));
        rsLp.bottomMargin = dp(6);
        page.addView(resetBtn, rsLp);

        Button backBtn = new Button(this);
        backBtn.setText("↩ חזרה");
        backBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { finish(); }
        });
        page.addView(backBtn, new LinearLayout.LayoutParams(-1, dp(40)));

        setContentView(scroll);

        // Wire Good Lock focus listeners AFTER setContentView/applyTheme so we wrap rather than overwrite focus styling!
        for (int i = 0; i < 5; i++) {
            final int roleIdx = i;
            final Button rb = roleButtons[i];
            final View.OnFocusChangeListener prevListener = rb.getOnFocusChangeListener();
            rb.setOnFocusChangeListener(new View.OnFocusChangeListener() {
                @Override public void onFocusChange(View v, boolean hasFocus) {
                    if (prevListener != null) prevListener.onFocusChange(v, hasFocus);
                    if (hasFocus && preview != null) {
                        preview.setHighlightedRole(roleIdx);
                    }
                }
            });
        }
        if (roleButtons[0] != null) roleButtons[0].requestFocus();
    }

    private void updateRoleButtonAppearance(Button btn, int roleIdx) {
        String hex = String.format("#%06X", colors[roleIdx] & 0xFFFFFF);
        btn.setText(ROLE_NAMES[roleIdx] + "   (" + hex + ")");
        GradientDrawable dot = new GradientDrawable();
        dot.setShape(GradientDrawable.OVAL);
        dot.setColor(colors[roleIdx]);
        dot.setStroke(dp(1), 0x88FFFFFF);
        dot.setBounds(0, 0, dp(15), dp(15));
        btn.setCompoundDrawables(dot, null, null, null);
        btn.setCompoundDrawablePadding(dp(8));
    }

    private void openSwatchPicker(final int roleIdx) {
        final QinsuiQuickSettingsManager.OemPalette pal =
                QinsuiQuickSettingsManager.OemPalette.forContext(this, editingId);
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(ROLE_NAMES[roleIdx])
                .setItems(SWATCH_NAMES, new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int which) {
                        if (which == 0) colors[roleIdx] = defaults[roleIdx];
                        else colors[roleIdx] = SWATCH_COLORS[which];
                        preview.setThemePreview(editingId, colors[0], colors[1], colors[2], colors[3], colors[4]);
                        preview.setHighlightedRole(roleIdx);
                        updateRoleButtonAppearance(roleButtons[roleIdx], roleIdx);
                    }
                })
                .setNegativeButton("ביטול", null)
                .create();
        dialog.show();
        KeyboardSupport.styleDialogButtons(dialog, pal);
    }

    private void applyWorkingColors() {
        ThemeManager.setModernUiEnabled(this, true);
        ThemeManager.applyAppearance(this, editingId);
        for (int i = 0; i < 5; i++) {
            int val = (colors[i] == defaults[i]) ? 0 : colors[i];
            ThemeManager.setCustomColor(this, editingId, ROLE_KEYS[i], val);
        }
    }

    private void showSavePresetDialog() {
        final QinsuiQuickSettingsManager.OemPalette pal =
                QinsuiQuickSettingsManager.OemPalette.forContext(this, editingId);
        final EditText input = new EditText(this);
        input.setHint("לדוגמה: כחול ניאון / אדום שלי");
        input.setSingleLine(true);
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("שמירת ערכת נושא מותאמת")
                .setView(input)
                .setPositiveButton("שמור והחל", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int which) {
                        String name = input.getText().toString().trim();
                        if (name.length() == 0) name = "ערכה מותאמת " + (ThemeManager.getCustomThemePresets(ThemeStudioActivity.this).size() + 1);
                        int f = colors[0] == defaults[0] ? 0 : colors[0];
                        int a = colors[1] == defaults[1] ? 0 : colors[1];
                        int s = colors[2] == defaults[2] ? 0 : colors[2];
                        int b = colors[3] == defaults[3] ? 0 : colors[3];
                        int t = colors[4] == defaults[4] ? 0 : colors[4];
                        ThemeManager.CustomThemePreset preset = ThemeManager.saveCustomThemePreset(
                                ThemeStudioActivity.this, name, editingId, f, a, s, b, t);
                        if (preset != null) {
                            ThemeManager.applyCustomThemePreset(ThemeStudioActivity.this, preset);
                            Toast.makeText(ThemeStudioActivity.this, "נשמרה ערכת הנושא: " + preset.name, Toast.LENGTH_SHORT).show();
                            buildScreen();
                        }
                    }
                })
                .setNegativeButton("ביטול", null)
                .create();
        dialog.show();
        KeyboardSupport.styleDialogButtons(dialog, pal);
    }

    private void showSavedPresetsDialog() {
        final QinsuiQuickSettingsManager.OemPalette pal =
                QinsuiQuickSettingsManager.OemPalette.forContext(this, editingId);
        final List<ThemeManager.CustomThemePreset> presets = ThemeManager.getCustomThemePresets(this);
        if (presets.isEmpty()) {
            Toast.makeText(this, "עדיין אין ערכות מותאמות שמורות — עצב צבעים ולחץ שמור", Toast.LENGTH_SHORT).show();
            return;
        }
        String activeId = ThemeManager.getActiveCustomPresetId(this);
        String[] labels = new String[presets.size()];
        for (int i = 0; i < presets.size(); i++) {
            ThemeManager.CustomThemePreset pr = presets.get(i);
            labels[i] = pr.name + (pr.id.equals(activeId) ? "  ✓" : "");
        }
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("ערכות מותאמות שמורות")
                .setItems(labels, new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, final int which) {
                        final ThemeManager.CustomThemePreset chosen = presets.get(which);
                        AlertDialog act = new AlertDialog.Builder(ThemeStudioActivity.this)
                                .setTitle(chosen.name)
                                .setItems(new String[] {"✓ החל ערכה זו", "🗑 מחק ערכה"}, new DialogInterface.OnClickListener() {
                                    @Override public void onClick(DialogInterface d2, int action) {
                                        if (action == 0) {
                                            ThemeManager.applyCustomThemePreset(ThemeStudioActivity.this, chosen);
                                            loadCurrentColors();
                                            Toast.makeText(ThemeStudioActivity.this, "הוחלה: " + chosen.name, Toast.LENGTH_SHORT).show();
                                            buildScreen();
                                        } else {
                                            ThemeManager.deleteCustomThemePreset(ThemeStudioActivity.this, chosen.id);
                                            Toast.makeText(ThemeStudioActivity.this, "נמחקה: " + chosen.name, Toast.LENGTH_SHORT).show();
                                            buildScreen();
                                        }
                                    }
                                })
                                .setNegativeButton("ביטול", null)
                                .create();
                        act.show();
                        KeyboardSupport.styleDialogButtons(act, pal);
                    }
                })
                .setNegativeButton("סגור", null)
                .create();
        dialog.show();
        KeyboardSupport.styleDialogButtons(dialog, pal);
    }
}
