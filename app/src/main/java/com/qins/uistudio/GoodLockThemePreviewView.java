package com.qins.uistudio;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.view.View;

/**
 * Good Lock (Theme Park) style live miniature preview for Custom Theme editing.
 * Draws a live miniature launcher + Quick Settings preview and highlights the
 * exact component currently being edited with an animated Good Lock target circle
 * and explanatory Hebrew callout badge. Pure API-19 Canvas.
 */
public final class GoodLockThemePreviewView extends View {
    public static final int ROLE_FOCUS = 0;
    public static final int ROLE_ACCENT = 1;
    public static final int ROLE_SURFACE = 2;
    public static final int ROLE_BACKGROUND = 3;
    public static final int ROLE_TEXT = 4;

    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint ringPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint haloPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint badgePaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private String appearanceId = ThemeManager.APPEARANCE_GALAXY;
    private int colorFocus = 0xFF3B82F6;
    private int colorAccent = 0xFF3B82F6;
    private int colorSurface = 0xFF17181B;
    private int colorBg = 0xFF000000;
    private int colorText = 0xFFFFFFFF;
    private int highlightedRole = ROLE_FOCUS;

    private float pulsePhase = 0f;
    private boolean animating = false;
    private final Runnable pulseTicker = new Runnable() {
        @Override public void run() {
            if (!animating) return;
            pulsePhase = (pulsePhase + 0.14f) % (float) (Math.PI * 2.0);
            invalidate();
            postDelayed(this, 85);
        }
    };

    public GoodLockThemePreviewView(Context context) {
        super(context);
        setLayerType(View.LAYER_TYPE_SOFTWARE, null);
    }

    public void setThemePreview(String appearanceId, int focus, int accent, int surface, int bg, int text) {
        this.appearanceId = appearanceId == null ? ThemeManager.APPEARANCE_GALAXY : appearanceId;
        this.colorFocus = focus;
        this.colorAccent = accent;
        this.colorSurface = surface;
        this.colorBg = bg;
        this.colorText = text;
        invalidate();
    }

    public void setHighlightedRole(int role) {
        this.highlightedRole = Math.max(ROLE_FOCUS, Math.min(ROLE_TEXT, role));
        invalidate();
    }

    public static String roleDescription(int role) {
        switch (role) {
            case ROLE_FOCUS: return "צבע סמן (פוקוס) — המסגרת סביב האייקון והכפתור הנבחר";
            case ROLE_ACCENT: return "צבע הדגשה — אריחים פעילים, סליידר וכפתורים ראשיים";
            case ROLE_SURFACE: return "צבע כרטיסים — קוויק סטינגס, ווידג'ט וכפתורים";
            case ROLE_BACKGROUND: return "רקע מסך ווילון — צבע הרקע הראשי";
            case ROLE_TEXT: return "טקסט ושעון — צבע הכיתובים, השעון והאייקונים";
            default: return "";
        }
    }

    @Override protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        animating = true;
        removeCallbacks(pulseTicker);
        postDelayed(pulseTicker, 85);
    }

    @Override protected void onDetachedFromWindow() {
        animating = false;
        removeCallbacks(pulseTicker);
        super.onDetachedFromWindow();
    }

    @Override protected void onWindowVisibilityChanged(int visibility) {
        super.onWindowVisibilityChanged(visibility);
        if (visibility == VISIBLE) {
            animating = true;
            removeCallbacks(pulseTicker);
            postDelayed(pulseTicker, 85);
        } else {
            animating = false;
            removeCallbacks(pulseTicker);
        }
    }

    private float dp(float v) {
        return v * getResources().getDisplayMetrics().density;
    }

    @Override protected void onDraw(Canvas canvas) {
        float w = getWidth();
        float h = getHeight();
        if (w <= 0 || h <= 0) return;

        boolean nothing = ThemeManager.APPEARANCE_NOTHING.equals(appearanceId);
        boolean pixel = ThemeManager.APPEARANCE_PIXEL.equals(appearanceId);
        float cardR = dp(nothing ? 12 : (pixel ? 14 : 16));
        float pillR = dp(nothing ? 10 : 12);

        float pad = dp(4);
        float captionH = dp(24);
        RectF screenRect = new RectF(pad, pad, w - pad, h - captionH - dp(4));

        // 1. Mini Screen Background
        fillPaint.setStyle(Paint.Style.FILL);
        fillPaint.setColor(colorBg);
        canvas.drawRoundRect(screenRect, cardR, cardR, fillPaint);
        strokePaint.setStyle(Paint.Style.STROKE);
        strokePaint.setStrokeWidth(dp(1));
        strokePaint.setColor(ThemeManager.isColorLight(colorBg) ? 0x33000000 : 0x33FFFFFF);
        canvas.drawRoundRect(screenRect, cardR, cardR, strokePaint);

        // 2. Mini Clock & Text (top of preview)
        float clockX = screenRect.left + dp(12);
        float clockY = screenRect.top + dp(20);
        textPaint.setTypeface(nothing ? Typeface.MONOSPACE : Typeface.SANS_SERIF);
        textPaint.setFakeBoldText(true);
        textPaint.setTextAlign(Paint.Align.LEFT);
        textPaint.setTextSize(dp(14));
        textPaint.setColor(colorText);
        canvas.drawText("12:45", clockX, clockY, textPaint);

        textPaint.setFakeBoldText(false);
        textPaint.setTextSize(dp(8.5f));
        textPaint.setColor((colorText & 0x00FFFFFF) | 0xBB000000);
        canvas.drawText(nothing ? "NOTHING OS 3" : (pixel ? "Android 16" : "One UI 9"),
                screenRect.right - dp(68), clockY - dp(2), textPaint);

        // 3. Mini Card / Panel (Surface)
        RectF panelRect = new RectF(screenRect.left + dp(8), screenRect.top + dp(28),
                screenRect.right - dp(8), screenRect.bottom - dp(8));
        fillPaint.setColor(colorSurface);
        canvas.drawRoundRect(panelRect, pillR, pillR, fillPaint);

        // 4. Inside Panel: Active Tile (Accent) + Focused Tile (Focus Cursor Ring) + Mini Slider (Accent)
        float innerPad = dp(7);
        float tileH = dp(26);
        float tileW = (panelRect.width() - innerPad * 3f) / 2f;

        // Left tile: Active Accent Tile
        RectF activeTile = new RectF(panelRect.left + innerPad, panelRect.top + innerPad,
                panelRect.left + innerPad + tileW, panelRect.top + innerPad + tileH);
        fillPaint.setColor(colorAccent);
        canvas.drawRoundRect(activeTile, dp(11), dp(11), fillPaint);
        textPaint.setTextAlign(Paint.Align.CENTER);
        textPaint.setFakeBoldText(true);
        textPaint.setTextSize(dp(8.5f));
        textPaint.setColor(ThemeManager.isColorLight(colorAccent) ? 0xFF14161A : 0xFFFFFFFF);
        canvas.drawText("Wi-Fi · ON", activeTile.centerX(), activeTile.centerY() + dp(3), textPaint);

        // Right tile: Focused Button with LIVE Focus Cursor Ring
        RectF focusTile = new RectF(activeTile.right + innerPad, panelRect.top + innerPad,
                panelRect.right - innerPad, panelRect.top + innerPad + tileH);
        int inactiveTileFill = ThemeManager.isColorLight(colorSurface)
                ? darken(colorSurface, 16) : lighten(colorSurface, 20);
        fillPaint.setColor(inactiveTileFill);
        canvas.drawRoundRect(focusTile, dp(11), dp(11), fillPaint);
        strokePaint.setStrokeWidth(dp(2.4f));
        strokePaint.setColor(colorFocus);
        canvas.drawRoundRect(focusTile, dp(11), dp(11), strokePaint);
        textPaint.setColor(colorText);
        canvas.drawText("סמן בחירה", focusTile.centerX(), focusTile.centerY() + dp(3), textPaint);

        // Mini Slider Bar below the two tiles
        float sliderTop = activeTile.bottom + dp(7);
        float sliderBottom = Math.min(panelRect.bottom - innerPad, sliderTop + dp(14));
        if (sliderBottom > sliderTop + dp(6)) {
            RectF sliderTrack = new RectF(panelRect.left + innerPad, sliderTop,
                    panelRect.right - innerPad, sliderBottom);
            float sr = sliderTrack.height() / 2f;
            fillPaint.setColor(inactiveTileFill);
            canvas.drawRoundRect(sliderTrack, sr, sr, fillPaint);
            RectF sliderFill = new RectF(sliderTrack.left, sliderTrack.top,
                    sliderTrack.left + sliderTrack.width() * 0.64f, sliderTrack.bottom);
            fillPaint.setColor(colorAccent);
            canvas.drawRoundRect(sliderFill, sr, sr, fillPaint);
        }

        // 5. Good Lock Target Circle Indicator around the active editing element!
        float targetX;
        float targetY;
        float baseR;
        if (highlightedRole == ROLE_FOCUS) {
            targetX = focusTile.centerX();
            targetY = focusTile.centerY();
            baseR = dp(17);
        } else if (highlightedRole == ROLE_ACCENT) {
            targetX = activeTile.centerX();
            targetY = activeTile.centerY();
            baseR = dp(17);
        } else if (highlightedRole == ROLE_SURFACE) {
            targetX = panelRect.centerX();
            targetY = panelRect.bottom - dp(12);
            baseR = dp(15);
        } else if (highlightedRole == ROLE_BACKGROUND) {
            targetX = screenRect.right - dp(24);
            targetY = screenRect.top + dp(14);
            baseR = dp(14);
        } else {
            targetX = clockX + dp(18);
            targetY = clockY - dp(5);
            baseR = dp(16);
        }

        float pulse = (float) Math.sin(pulsePhase);
        float ringR = baseR + pulse * dp(2.2f);
        int ringColor = 0xFFFFD54F; // High-visibility Good Lock gold/amber indicator ring
        haloPaint.setStyle(Paint.Style.STROKE);
        haloPaint.setStrokeWidth(dp(4.5f));
        haloPaint.setColor(Color.argb((int) (75 + 45 * (pulse * 0.5f + 0.5f)), 255, 213, 79));
        canvas.drawCircle(targetX, targetY, ringR + dp(2), haloPaint);

        ringPaint.setStyle(Paint.Style.STROKE);
        ringPaint.setStrokeWidth(dp(2));
        ringPaint.setColor(ringColor);
        canvas.drawCircle(targetX, targetY, ringR, ringPaint);

        // Small numbered target dot on top-right of the Good Lock circle
        float dotCx = targetX + ringR * 0.72f;
        float dotCy = targetY - ringR * 0.72f;
        fillPaint.setColor(ringColor);
        canvas.drawCircle(dotCx, dotCy, dp(6), fillPaint);
        textPaint.setTextAlign(Paint.Align.CENTER);
        textPaint.setFakeBoldText(true);
        textPaint.setTextSize(dp(7.5f));
        textPaint.setColor(0xFF121418);
        canvas.drawText(String.valueOf(highlightedRole + 1), dotCx, dotCy + dp(2.6f), textPaint);

        // 6. Explanatory Good Lock Callout Pill at bottom
        RectF captionRect = new RectF(pad, h - captionH, w - pad, h - dp(2));
        badgePaint.setStyle(Paint.Style.FILL);
        badgePaint.setColor(ThemeManager.isColorLight(colorBg) ? 0xFF1F2430 : 0xFF23262E);
        canvas.drawRoundRect(captionRect, dp(10), dp(10), badgePaint);
        strokePaint.setStrokeWidth(dp(1));
        strokePaint.setColor(ringColor);
        canvas.drawRoundRect(captionRect, dp(10), dp(10), strokePaint);

        textPaint.setTextAlign(Paint.Align.CENTER);
        textPaint.setFakeBoldText(true);
        textPaint.setTextSize(dp(8.3f));
        textPaint.setColor(0xFFFFE082);
        String label = "◉ " + roleDescription(highlightedRole);
        canvas.drawText(label, captionRect.centerX(), captionRect.centerY() + dp(3), textPaint);
    }

    private static int lighten(int c, int d) {
        return Color.argb(255, Math.min(255, Color.red(c) + d),
                Math.min(255, Color.green(c) + d), Math.min(255, Color.blue(c) + d));
    }

    private static int darken(int c, int d) {
        return Color.argb(255, Math.max(0, Color.red(c) - d),
                Math.max(0, Color.green(c) - d), Math.max(0, Color.blue(c) - d));
    }
}
