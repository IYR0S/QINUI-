package com.qins.uistudio;

import android.app.AlertDialog;
import android.content.DialogInterface;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.view.KeyEvent;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.TextView;

/** API-19 physical-key focus and OEM-themed button styling helpers. No touch input is required. */
public final class KeyboardSupport {
    private KeyboardSupport() {}

    public static void makeFocusable(View view) {
        view.setFocusable(true);
        view.setFocusableInTouchMode(false);
        view.setOnKeyListener(new View.OnKeyListener() {
            @Override public boolean onKey(View v, int keyCode, KeyEvent event) {
                if (event.getAction() == KeyEvent.ACTION_UP &&
                    (keyCode == KeyEvent.KEYCODE_DPAD_CENTER ||
                     keyCode == KeyEvent.KEYCODE_ENTER ||
                     keyCode == KeyEvent.KEYCODE_NUMPAD_ENTER ||
                     keyCode == KeyEvent.KEYCODE_BUTTON_A)) {
                    return v.performClick();
                }
                return false;
            }
        });
    }

    public static void makeFocusable(final View view, final int fillColor,
                                     final int focusColor, final int textColor,
                                     final int radiusPx) {
        makeFocusable(view);
        styleFocusable(view, fillColor, focusColor, textColor, radiusPx);
    }

    /** Apply a clean modern OEM surface to a non-interactive card/preview. */
    public static void setRaisedSurface(View view, int fillColor, int borderColor,
                                        int focusColor, int radiusPx) {
        view.setLayerType(View.LAYER_TYPE_SOFTWARE, null);
        view.setBackgroundDrawable(new OemControlDrawable(
                fillColor, borderColor, focusColor, radiusPx, false));
    }

    /** Shared modern OEM surface for buttons and controls across all Studio screens. */
    public static void styleFocusable(final View view, final int fillColor,
                                      final int focusColor, final int textColor,
                                      final int radiusPx) {
        styleFocusable(view, fillColor, deriveBorder(fillColor), focusColor, textColor, radiusPx);
    }

    public static void styleFocusable(final View view, final int fillColor, final int borderColor,
                                      final int focusColor, final int textColor, final int radiusPx) {
        makeFocusable(view);
        if (view instanceof TextView) {
            ((TextView) view).setTextColor(textColor);
        }
        view.setLayerType(View.LAYER_TYPE_SOFTWARE, null);
        final int focusedFill = blendFillWithFocus(fillColor, focusColor);
        final int focusedText = ThemeManager.isColorLight(focusedFill) ? 0xFF121418 : 0xFFFFFFFF;
        view.setBackgroundDrawable(new OemControlDrawable(fillColor, borderColor, focusColor, radiusPx, view.hasFocus()));
        view.setOnFocusChangeListener(new View.OnFocusChangeListener() {
            @Override public void onFocusChange(View v, boolean hasFocus) {
                v.setBackgroundDrawable(new OemControlDrawable(
                        hasFocus ? focusedFill : fillColor,
                        borderColor, focusColor, radiusPx, hasFocus));
                if (v instanceof TextView) {
                    ((TextView) v).setTextColor(hasFocus ? focusedText : textColor);
                }
            }
        });
    }

    /** Styles a button directly from the active OEM palette (One UI 9 / Android 16 / Nothing OS 3). */
    public static void styleOemButton(final View view, final QinsuiQuickSettingsManager.OemPalette p,
                                      final boolean primary) {
        if (view == null || p == null) return;
        float d = view.getResources().getDisplayMetrics().density;
        int radiusDp = p.theme == QinsuiQuickSettingsManager.ThemeType.NOTHING_OS_5 ? 16
                : (p.theme == QinsuiQuickSettingsManager.ThemeType.ANDROID_17 ? 20 : 22);
        int radiusPx = (int) (radiusDp * d + 0.5f);
        int fill = primary ? p.tileActive : p.card;
        int border = p.theme == QinsuiQuickSettingsManager.ThemeType.ONE_UI_8 && !primary
                ? (p.dark ? 0x33FFFFFF : 0x22000000) : p.border;
        int text = primary ? p.textOnActive : p.text;
        styleFocusable(view, fill, border, p.focus, text, radiusPx);
        if (view instanceof Button) {
            Button b = (Button) view;
            b.setAllCaps(false);
            b.setTypeface(p.mono ? Typeface.MONOSPACE : Typeface.SANS_SERIF,
                    primary ? Typeface.BOLD : Typeface.NORMAL);
            int padH = (int) (14 * d + 0.5f);
            int padV = (int) (9 * d + 0.5f);
            b.setPadding(padH, padV, padH, padV);
        } else if (view instanceof CheckBox) {
            CheckBox cb = (CheckBox) view;
            cb.setTypeface(p.mono ? Typeface.MONOSPACE : Typeface.SANS_SERIF, Typeface.NORMAL);
            int padH = (int) (10 * d + 0.5f);
            cb.setPadding(cb.getPaddingLeft() + padH, 0, padH, 0);
        }
    }

    /** Styles AlertDialog action buttons to match the active OEM theme after dialog.show(). */
    public static void styleDialogButtons(AlertDialog dialog, QinsuiQuickSettingsManager.OemPalette p) {
        if (dialog == null || p == null) return;
        try {
            Button pos = dialog.getButton(DialogInterface.BUTTON_POSITIVE);
            if (pos != null) styleOemButton(pos, p, true);
            Button neg = dialog.getButton(DialogInterface.BUTTON_NEGATIVE);
            if (neg != null) styleOemButton(neg, p, false);
            Button neu = dialog.getButton(DialogInterface.BUTTON_NEUTRAL);
            if (neu != null) styleOemButton(neu, p, false);
        } catch (RuntimeException ignored) { }
    }

    private static int deriveBorder(int fill) {
        boolean light = ThemeManager.isColorLight(fill);
        int delta = light ? -22 : 26;
        return Color.argb(Math.max(90, Color.alpha(fill)),
                Math.max(0, Math.min(255, Color.red(fill) + delta)),
                Math.max(0, Math.min(255, Color.green(fill) + delta)),
                Math.max(0, Math.min(255, Color.blue(fill) + delta)));
    }

    private static int blendFillWithFocus(int fill, int focus) {
        // Subtle 22% focus tint on the button surface so focused state feels rich & OEM-authentic
        // while keeping text crisp and readable.
        int r = (int) (Color.red(fill) * 0.78f + Color.red(focus) * 0.22f);
        int g = (int) (Color.green(fill) * 0.78f + Color.green(focus) * 0.22f);
        int b = (int) (Color.blue(fill) * 0.78f + Color.blue(focus) * 0.22f);
        return Color.argb(255, Math.min(255, r), Math.min(255, g), Math.min(255, b));
    }

    /** Clean modern flat/tonal OEM control drawable with crisp focus ring and no legacy gloss. */
    private static final class OemControlDrawable extends Drawable {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final int fill;
        private final int border;
        private final int focus;
        private final float radius;
        private final boolean focused;

        OemControlDrawable(int fill, int border, int focus, int radiusPx, boolean focused) {
            this.fill = fill;
            this.border = border;
            this.focus = focus;
            this.radius = Math.max(0, radiusPx);
            this.focused = focused;
        }

        @Override public void draw(Canvas canvas) {
            Rect bounds = getBounds();
            float inset = focused ? 2.2f : 1.5f;
            RectF r = new RectF(bounds.left + inset, bounds.top + inset,
                    bounds.right - inset, bounds.bottom - inset);
            if (r.width() <= 1f || r.height() <= 1f) return;
            float corner = Math.min(radius, Math.min(r.width(), r.height()) / 2f);

            if (((fill >>> 24) & 0xFF) > 0) {
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(fill);
                canvas.drawRoundRect(r, corner, corner, paint);
            }

            paint.setStyle(Paint.Style.STROKE);
            if (focused) {
                paint.setStrokeWidth(2.6f);
                paint.setColor(focus);
                canvas.drawRoundRect(r, corner, corner, paint);
            } else if (((border >>> 24) & 0xFF) > 0) {
                paint.setStrokeWidth(1.1f);
                paint.setColor(border);
                canvas.drawRoundRect(r, corner, corner, paint);
            }
        }

        @Override public void setAlpha(int alpha) { }
        @Override public void setColorFilter(ColorFilter filter) { }
        @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    }
}
