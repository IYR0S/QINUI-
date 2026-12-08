package com.qins.uistudio;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.view.View;

/**
 * Good Lock (ClockFace / LockStar) style live interactive preview for Clock Editing.
 * Draws a live miniature Home clock and encircles the active property being edited
 * (Style, Color, Background, Position/Alignment) with an animated target ring and
 * explanatory Hebrew callout badge. Pure API-19 Canvas.
 */
public final class GoodLockClockPreviewView extends View {
    public static final int ROLE_STYLE = 0;
    public static final int ROLE_COLOR = 1;
    public static final int ROLE_BACKGROUND = 2;
    public static final int ROLE_POSITION = 3;

    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint ringPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint haloPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private String appearanceId = ThemeManager.APPEARANCE_GALAXY;
    private String clockStyle = "oneui";
    private int screenBg = 0xFF000000;
    private int clockTextColor = 0xFFFFFFFF;
    private int accentColor = 0xFF3B82F6;
    private boolean bgFilled = false;
    private int cardBgColor = 0xFF1A1C22;
    private int alignment = 0; // 0 = left/center, 1 = right
    private boolean compactTop = false;
    private int highlightedRole = ROLE_STYLE;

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

    public GoodLockClockPreviewView(Context context) {
        super(context);
        setLayerType(View.LAYER_TYPE_SOFTWARE, null);
    }

    public void update(String appearanceId, String clockStyle, int screenBg, int clockTextColor,
                       int accentColor, boolean bgFilled, int cardBgColor, int alignment, boolean compactTop) {
        this.appearanceId = appearanceId == null ? ThemeManager.APPEARANCE_GALAXY : appearanceId;
        this.clockStyle = clockStyle == null ? "oneui" : clockStyle;
        this.screenBg = screenBg;
        this.clockTextColor = clockTextColor;
        this.accentColor = accentColor;
        this.bgFilled = bgFilled;
        this.cardBgColor = cardBgColor;
        this.alignment = alignment;
        this.compactTop = compactTop;
        invalidate();
    }

    public void setHighlightedRole(int role) {
        this.highlightedRole = Math.max(ROLE_STYLE, Math.min(ROLE_POSITION, role));
        invalidate();
    }

    public static String roleCaption(int role) {
        switch (role) {
            case ROLE_STYLE: return "1 · סגנון שעון — גופן וצורת הספרות / מחוגים";
            case ROLE_COLOR: return "2 · צבע שעון — צבע הספרות והתצוגה";
            case ROLE_BACKGROUND: return "3 · רקע לשעון — כרטיס וצבע מאחורי השעון";
            case ROLE_POSITION: return "4 · תצוגה, מיקום ויישור — פריסת השעון במסך";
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
        float pad = dp(4);
        float captionH = dp(24);
        RectF screen = new RectF(pad, pad, w - pad, h - captionH - dp(4));

        // Miniature Home backdrop
        fillPaint.setStyle(Paint.Style.FILL);
        fillPaint.setColor(screenBg);
        canvas.drawRoundRect(screen, dp(16), dp(16), fillPaint);
        strokePaint.setStyle(Paint.Style.STROKE);
        strokePaint.setStrokeWidth(dp(1));
        strokePaint.setColor(ThemeManager.isColorLight(screenBg) ? 0x2A000000 : 0x2AFFFFFF);
        canvas.drawRoundRect(screen, dp(16), dp(16), strokePaint);

        // Clock card region depending on alignment & compact mode
        float cardW = compactTop ? screen.width() * 0.56f : screen.width() * 0.78f;
        float cardH = compactTop ? dp(44) : dp(64);
        float cardLeft;
        if (alignment == 1) cardLeft = screen.right - dp(10) - cardW;
        else if (nothing && ("dot".equals(clockStyle) || "stacked".equals(clockStyle))) cardLeft = screen.centerX() - cardW / 2f;
        else cardLeft = screen.left + dp(10);
        float cardTop = compactTop ? screen.top + dp(10) : screen.centerY() - cardH / 2f - dp(4);
        RectF card = new RectF(cardLeft, cardTop, cardLeft + cardW, cardTop + cardH);

        if (bgFilled) {
            fillPaint.setColor(cardBgColor);
            canvas.drawRoundRect(card, dp(nothing ? 12 : 16), dp(nothing ? 12 : 16), fillPaint);
        } else {
            strokePaint.setColor(ThemeManager.isColorLight(screenBg) ? 0x22000000 : 0x22FFFFFF);
            canvas.drawRoundRect(card, dp(14), dp(14), strokePaint);
        }

        // Draw live miniature clock according to selected style
        float cx = card.centerX();
        float cy = card.centerY() - dp(3);
        if ("analog".equals(clockStyle)) {
            float r = Math.min(cardH * 0.36f, dp(18));
            strokePaint.setStrokeWidth(dp(1.8f));
            strokePaint.setColor(clockTextColor);
            canvas.drawCircle(cx, cy, r, strokePaint);
            canvas.drawLine(cx, cy, cx, cy - r * 0.58f, strokePaint);
            strokePaint.setColor(accentColor);
            canvas.drawLine(cx, cy, cx + r * 0.50f, cy + r * 0.25f, strokePaint);
        } else {
            Typeface tf = Typeface.SANS_SERIF;
            if ("serif".equals(clockStyle)) tf = Typeface.SERIF;
            else if ("mono".equals(clockStyle) || "dot".equals(clockStyle)) tf = Typeface.MONOSPACE;
            textPaint.setTypeface(tf);
            textPaint.setFakeBoldText("bold".equals(clockStyle) || "digital".equals(clockStyle) || "oneui".equals(clockStyle));
            textPaint.setTextAlign(alignment == 1 ? Paint.Align.RIGHT : Paint.Align.CENTER);
            float tx = alignment == 1 ? card.right - dp(10) : cx;
            textPaint.setColor("stacked".equals(clockStyle) && nothing ? accentColor : clockTextColor);
            if ("stacked".equals(clockStyle)) {
                textPaint.setTextSize(dp(compactTop ? 14 : 18));
                canvas.drawText("12", tx, cy - dp(2), textPaint);
                canvas.drawText("45", tx, cy + dp(compactTop ? 12 : 16), textPaint);
            } else {
                textPaint.setTextSize(dp(compactTop ? 18 : ("compact".equals(clockStyle) ? 20 : 26)));
                canvas.drawText("dot".equals(clockStyle) ? "12:45" : "12:45", tx, cy + dp(7), textPaint);
            }
        }

        // Mini date line below clock
        textPaint.setTypeface(nothing ? Typeface.MONOSPACE : Typeface.SANS_SERIF);
        textPaint.setFakeBoldText(false);
        textPaint.setTextAlign(alignment == 1 ? Paint.Align.RIGHT : Paint.Align.CENTER);
        textPaint.setTextSize(dp(8.5f));
        textPaint.setColor((clockTextColor & 0x00FFFFFF) | 0xAA000000);
        canvas.drawText("יום א׳ · 7 דצמ׳", alignment == 1 ? card.right - dp(10) : cx, card.bottom - dp(5), textPaint);

        // Good Lock animated target circle
        float targetX = cx;
        float targetY = cy;
        float baseR = dp(18);
        if (highlightedRole == ROLE_STYLE) {
            targetX = cx;
            targetY = cy;
            baseR = dp(19);
        } else if (highlightedRole == ROLE_COLOR) {
            targetX = cx + dp(14);
            targetY = cy;
            baseR = dp(15);
        } else if (highlightedRole == ROLE_BACKGROUND) {
            targetX = card.left + dp(16);
            targetY = card.bottom - dp(14);
            baseR = dp(14);
        } else {
            targetX = alignment == 1 ? card.right - dp(12) : card.left + dp(12);
            targetY = card.top + dp(12);
            baseR = dp(15);
        }

        float pulse = (float) Math.sin(pulsePhase);
        float ringR = baseR + pulse * dp(2.2f);
        int ringColor = 0xFFFFD54F;
        haloPaint.setStyle(Paint.Style.STROKE);
        haloPaint.setStrokeWidth(dp(4.2f));
        haloPaint.setColor(Color.argb((int) (75 + 45 * (pulse * 0.5f + 0.5f)), 255, 213, 79));
        canvas.drawCircle(targetX, targetY, ringR + dp(2), haloPaint);

        ringPaint.setStyle(Paint.Style.STROKE);
        ringPaint.setStrokeWidth(dp(2));
        ringPaint.setColor(ringColor);
        canvas.drawCircle(targetX, targetY, ringR, ringPaint);

        float dotCx = targetX + ringR * 0.72f;
        float dotCy = targetY - ringR * 0.72f;
        fillPaint.setColor(ringColor);
        canvas.drawCircle(dotCx, dotCy, dp(6), fillPaint);
        textPaint.setTextAlign(Paint.Align.CENTER);
        textPaint.setFakeBoldText(true);
        textPaint.setTextSize(dp(7.5f));
        textPaint.setColor(0xFF121418);
        canvas.drawText(String.valueOf(highlightedRole + 1), dotCx, dotCy + dp(2.6f), textPaint);

        // Callout pill at bottom
        RectF captionRect = new RectF(pad, h - captionH, w - pad, h - dp(2));
        fillPaint.setColor(ThemeManager.isColorLight(screenBg) ? 0xFF1F2430 : 0xFF23262E);
        canvas.drawRoundRect(captionRect, dp(10), dp(10), fillPaint);
        strokePaint.setStrokeWidth(dp(1));
        strokePaint.setColor(ringColor);
        canvas.drawRoundRect(captionRect, dp(10), dp(10), strokePaint);

        textPaint.setTextAlign(Paint.Align.CENTER);
        textPaint.setFakeBoldText(true);
        textPaint.setTextSize(dp(8.3f));
        textPaint.setColor(0xFFFFE082);
        canvas.drawText("◉ " + roleCaption(highlightedRole), captionRect.centerX(), captionRect.centerY() + dp(3), textPaint);
    }
}
