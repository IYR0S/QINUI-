package com.qins.uistudio;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.View;

/** Small original vector glyphs for QINS controls; drawn at runtime for API 19. */
public final class QinsGlyphView extends View {
    private String glyph;
    private String visualStyle = "galaxy";
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private int tint;

    public QinsGlyphView(Context context, String glyph, int tint) {
        super(context);
        this.glyph = glyph == null ? "" : glyph;
        this.tint = tint;
        setFocusable(false);
        setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
    }

    public void setGlyph(String value) { glyph = value == null ? "" : value; invalidate(); }

    public void setVisualStyle(String style) {
        visualStyle = style == null ? "galaxy" : style;
        invalidate();
    }

    public void setTint(int color) {
        tint = color;
        invalidate();
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float unit = Math.min(getWidth(), getHeight()) / 24f;
        if (unit <= 0) return;
        canvas.save();
        canvas.translate(getWidth() / 2f, getHeight() / 2f);
        canvas.scale(unit, unit);

        // A tiny offset shadow gives the glyph a physical edge without making
        // it look like a sticker. Nothing stays crisp and high-contrast.
        paint.setAntiAlias(true);
        paint.setStrokeCap("nothing".equals(visualStyle) ? Paint.Cap.SQUARE : Paint.Cap.ROUND);
        paint.setStrokeJoin(Paint.Join.ROUND);
        paint.setStrokeWidth("nothing".equals(visualStyle) ? 2.25f :
                ("galaxy".equals(visualStyle) ? 2.45f : 2.15f));
        if ("nothing".equals(visualStyle)) {
            canvas.save();
            canvas.translate(0.35f, 0.65f);
            paint.setColor(0x55000000);
            paint.setStyle(Paint.Style.STROKE);
            drawGlyph(canvas);
            canvas.restore();
        } else {
            canvas.save();
            canvas.translate(0.45f, 0.7f);
            paint.setColor("galaxy".equals(visualStyle) ? 0x44303D55 : 0x44304739);
            paint.setStyle(Paint.Style.STROKE);
            drawGlyph(canvas);
            canvas.restore();
        }

        paint.clearShadowLayer();
        paint.setColor(tint);
        paint.setStrokeWidth("nothing".equals(visualStyle) ? 2.25f :
                ("galaxy".equals(visualStyle) ? 2.45f : 2.15f));
        paint.setStrokeCap("nothing".equals(visualStyle) ? Paint.Cap.SQUARE : Paint.Cap.ROUND);
        paint.setStrokeJoin(Paint.Join.ROUND);
        paint.setStyle(Paint.Style.STROKE);
        drawGlyph(canvas);
        canvas.restore();
    }

    private void drawGlyph(Canvas canvas) {
        paint.setStyle(Paint.Style.STROKE);
        if ("apps".equals(glyph)) drawApps(canvas);
        else if ("settings".equals(glyph)) drawSettings(canvas);
        else if ("wifi".equals(glyph)) drawWifi(canvas);
        else if ("bluetooth".equals(glyph)) drawBluetooth(canvas);
        else if ("sound".equals(glyph) || "volume".equals(glyph)) drawSound(canvas);
        else if ("sound-muted".equals(glyph)) drawMutedSound(canvas);
        else if ("sound-vibrate".equals(glyph)) drawVibrateSound(canvas);
        else if ("brightness".equals(glyph)) drawBrightness(canvas);
        else if ("flashlight".equals(glyph)) drawFlashlight(canvas);
        else if ("hotspot".equals(glyph)) drawHotspot(canvas);
        else if ("dnd".equals(glyph)) drawDoNotDisturb(canvas);
        else if ("dark-mode".equals(glyph)) drawDarkMode(canvas);
        else if ("home".equals(glyph)) drawHome(canvas);
        else if ("add".equals(glyph)) drawAdd(canvas);
        else if ("remove".equals(glyph)) drawRemove(canvas);
        else if ("done".equals(glyph)) drawDone(canvas);
        else if ("left".equals(glyph)) drawArrow(canvas, false);
        else if ("right".equals(glyph)) drawArrow(canvas, true);
        else if ("down".equals(glyph)) drawChevron(canvas, false);
        else if ("up".equals(glyph)) drawChevron(canvas, true);
        else if ("palette".equals(glyph)) drawPalette(canvas);
        else if ("folder".equals(glyph)) drawFolder(canvas);
        else if ("scale".equals(glyph)) drawScale(canvas);
        else if ("clock".equals(glyph)) drawClock(canvas);
        else if ("location".equals(glyph)) drawLocation(canvas);
        else if ("airplane".equals(glyph)) drawAirplane(canvas);
        else if ("notifications".equals(glyph)) drawNotifications(canvas);
        else if ("media".equals(glyph)) drawMedia(canvas);
    }

    
    private void drawClock(Canvas c) {
        c.drawCircle(0, 0, 9, paint);
        c.drawLine(0, 0, 0, -5, paint);
        c.drawLine(0, 0, 5, 3, paint);
    }

    private void drawLocation(Canvas c) {
        Path p = new Path();
        p.moveTo(0, 11);
        p.cubicTo(-2, 6, -9, 0, -9, -5);
        p.cubicTo(-9, -16, 9, -16, 9, -5);
        p.cubicTo(9, 0, 2, 6, 0, 11);
        p.close();
        c.drawPath(p, paint);
        c.drawCircle(0, -6, 2.5f, paint);
    }

    private void drawAirplane(Canvas c) {
        Path p = new Path();
        p.moveTo(0, -11); p.lineTo(2, -2); p.lineTo(10, 4);
        p.lineTo(10, 7); p.lineTo(2, 4); p.lineTo(1, 10);
        p.lineTo(-1, 10); p.lineTo(-2, 4); p.lineTo(-10, 7);
        p.lineTo(-10, 4); p.lineTo(-2, -2); p.close();
        c.drawPath(p, paint);
    }

    private void drawNotifications(Canvas c) {
        c.drawArc(new RectF(-8, -10, 8, 8), 180, 180, false, paint);
        c.drawLine(-8, -1, -8, 5, paint);
        c.drawLine(8, -1, 8, 5, paint);
        c.drawLine(-8, 5, 8, 5, paint);
        c.drawCircle(0, 8, 1.5f, paint);
    }

    private void drawMedia(Canvas c) {
        Path p = new Path();
        p.moveTo(-4, -8); p.lineTo(8, 0); p.lineTo(-4, 8); p.close();
        c.drawPath(p, paint);
    }

    private void drawSettings(Canvas c) {
        c.drawCircle(0, 0, 4.2f, paint);
        for (int i = 0; i < 8; i++) {
            double angle = Math.PI * i / 4.0;
            float x1 = (float) Math.cos(angle) * 6.5f;
            float y1 = (float) Math.sin(angle) * 6.5f;
            float x2 = (float) Math.cos(angle) * 10.5f;
            float y2 = (float) Math.sin(angle) * 10.5f;
            c.drawLine(x1, y1, x2, y2, paint);
        }
        c.drawCircle(0, 0, 2.0f, paint);
    }

    private void drawChevron(Canvas c, boolean up) {
        Path p = new Path();
        if (up) { p.moveTo(-8, 4); p.lineTo(0, -4); p.lineTo(8, 4); }
        else { p.moveTo(-8, -4); p.lineTo(0, 4); p.lineTo(8, -4); }
        c.drawPath(p, paint);
    }

    private void drawScale(Canvas c) {
        c.drawRoundRect(new RectF(-8, -8, 8, 8), 2f, 2f, paint);
        Path p = new Path();
        p.moveTo(1, -7); p.lineTo(7, -7); p.lineTo(7, -1);
        p.moveTo(7, -7); p.lineTo(1, -1);
        p.moveTo(-7, 7); p.lineTo(-7, 1); p.lineTo(-1, 1);
        p.moveTo(-7, 7); p.lineTo(-1, 1);
        c.drawPath(p, paint);
    }

    private void drawFolder(Canvas c) {
        paint.setStyle(Paint.Style.FILL);
        Path p = new Path();
        p.moveTo(-10, -7); p.lineTo(-2, -7); p.lineTo(1, -4);
        p.lineTo(10, -4); p.lineTo(9, 8); p.quadTo(9, 10, 7, 10);
        p.lineTo(-8, 10); p.quadTo(-10, 10, -10, 8); p.close();
        c.drawPath(p, paint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(1.3f);
        c.drawLine(-10, -3, 10, -3, paint);
    }

    private void drawPalette(Canvas c) {
        Path p = new Path();
        p.moveTo(-10, 6);
        p.cubicTo(-12, -2, -7, -10, 1, -10);
        p.cubicTo(9, -10, 11, -4, 10, 2);
        p.cubicTo(9, 8, 3, 10, -2, 8);
        p.close();
        c.drawPath(p, paint);
        paint.setStyle(Paint.Style.FILL);
        c.drawCircle(-4, -2, 1.3f, paint);
        c.drawCircle(1, -5, 1.3f, paint);
        c.drawCircle(6, -1, 1.3f, paint);
    }

    private void drawApps(Canvas c) {
        paint.setStyle(Paint.Style.FILL);
        float r = 3.2f;
        c.drawRoundRect(new RectF(-9, -9, -2, -2), 1.7f, 1.7f, paint);
        c.drawRoundRect(new RectF(2, -9, 9, -2), 1.7f, 1.7f, paint);
        c.drawRoundRect(new RectF(-9, 2, -2, 9), 1.7f, 1.7f, paint);
        c.drawRoundRect(new RectF(2, 2, 9, 9), 1.7f, 1.7f, paint);
    }

    private void drawWifi(Canvas c) {
        Paint.Cap prevCap = paint.getStrokeCap();
        float prevWidth = paint.getStrokeWidth();
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeWidth(2.15f);
        float cy = 7.4f;
        c.drawArc(new RectF(-14.2f, cy - 14.2f, 14.2f, cy + 14.2f), 226, 88, false, paint);
        c.drawArc(new RectF(-9.8f, cy - 9.8f, 9.8f, cy + 9.8f), 227, 86, false, paint);
        c.drawArc(new RectF(-5.5f, cy - 5.5f, 5.5f, cy + 5.5f), 229, 82, false, paint);
        paint.setStyle(Paint.Style.FILL);
        c.drawCircle(0, cy, 1.85f, paint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeCap(prevCap);
        paint.setStrokeWidth(prevWidth);
    }

    private void drawBluetooth(Canvas c) {
        Path p = new Path();
        p.moveTo(0, -11);
        p.lineTo(7, -5);
        p.lineTo(-6, 6);
        p.moveTo(0, -11);
        p.lineTo(0, 11);
        p.lineTo(7, 5);
        p.lineTo(-6, -6);
        c.drawPath(p, paint);
        if ("nothing".equals(visualStyle)) {
            paint.setStyle(Paint.Style.FILL);
            c.drawCircle(0, -11, 1.7f, paint);
            c.drawCircle(0, 11, 1.7f, paint);
            paint.setStyle(Paint.Style.STROKE);
        }
    }

    private void drawSound(Canvas c) {
        Path speaker = new Path();
        speaker.moveTo(-10, -4);
        speaker.lineTo(-5, -4);
        speaker.lineTo(1, -9);
        speaker.lineTo(1, 9);
        speaker.lineTo(-5, 4);
        speaker.lineTo(-10, 4);
        speaker.close();
        c.drawPath(speaker, paint);
        c.drawArc(new RectF(-2, -8, 11, 8), -55, 110, false, paint);
        c.drawArc(new RectF(-1, -12, 16, 12), -55, 110, false, paint);
    }

    private void drawMutedSound(Canvas c) {
        Path speaker = new Path();
        speaker.moveTo(-10, -4);
        speaker.lineTo(-5, -4);
        speaker.lineTo(1, -9);
        speaker.lineTo(1, 9);
        speaker.lineTo(-5, 4);
        speaker.lineTo(-10, 4);
        speaker.close();
        c.drawPath(speaker, paint);
        c.drawLine(4, -6, 11, 6, paint);
        c.drawLine(11, -6, 4, 6, paint);
    }

    private void drawVibrateSound(Canvas c) {
        Path speaker = new Path();
        speaker.moveTo(-10, -4);
        speaker.lineTo(-5, -4);
        speaker.lineTo(1, -9);
        speaker.lineTo(1, 9);
        speaker.lineTo(-5, 4);
        speaker.lineTo(-10, 4);
        speaker.close();
        c.drawPath(speaker, paint);
        c.drawLine(5, -8, 5, 8, paint);
        c.drawLine(9, -6, 9, 6, paint);
    }

    private void drawBrightness(Canvas c) {
        c.drawCircle(0, 0, 4.2f, paint);
        for (int i = 0; i < 8; i++) {
            double angle = Math.PI * i / 4.0;
            float x1 = (float) Math.cos(angle) * 7.0f;
            float y1 = (float) Math.sin(angle) * 7.0f;
            float x2 = (float) Math.cos(angle) * 10.5f;
            float y2 = (float) Math.sin(angle) * 10.5f;
            c.drawLine(x1, y1, x2, y2, paint);
        }
    }

    private void drawFlashlight(Canvas c) {
        c.drawRoundRect(new RectF(-5, -10, 5, 7), 2f, 2f, paint);
        c.drawLine(-3, -10, -3, -13, paint);
        c.drawLine(3, -10, 3, -13, paint);
        c.drawLine(-4, 7, 4, 7, paint);
        c.drawLine(-2, 10, 2, 10, paint);
        c.drawLine(0, 10, 0, 13, paint);
    }

    private void drawHotspot(Canvas c) {
        c.drawCircle(0, 0, 2.2f, paint);
        c.drawArc(new RectF(-6, -6, 6, 6), 210, 120, false, paint);
        c.drawArc(new RectF(-10, -10, 10, 10), 210, 120, false, paint);
        c.drawArc(new RectF(-6, -6, 6, 6), 30, 120, false, paint);
        c.drawArc(new RectF(-10, -10, 10, 10), 30, 120, false, paint);
    }

    private void drawDarkMode(Canvas c) {
        c.drawCircle(0, 0, 9, paint);
        paint.setStyle(Paint.Style.FILL);
        Path cut = new Path(); cut.addCircle(5, -4, 8, Path.Direction.CW);
        c.drawPath(cut, paint);
        paint.setStyle(Paint.Style.STROKE);
    }

    private void drawDoNotDisturb(Canvas c) {
        c.drawCircle(0, 0, 9, paint);
        c.drawLine(-5, 0, 5, 0, paint);
    }

    private void drawHome(Canvas c) {
        Path p = new Path();
        p.moveTo(-10, -1);
        p.lineTo(0, -10);
        p.lineTo(10, -1);
        p.moveTo(-7, -3);
        p.lineTo(-7, 9);
        p.lineTo(7, 9);
        p.lineTo(7, -3);
        c.drawPath(p, paint);
        c.drawRect(-2, 2, 2, 9, paint);
    }

    private void drawAdd(Canvas c) {
        c.drawLine(0, -9, 0, 9, paint);
        c.drawLine(-9, 0, 9, 0, paint);
    }

    private void drawRemove(Canvas c) {
        c.drawLine(-8, -8, 8, 8, paint);
        c.drawLine(8, -8, -8, 8, paint);
    }

    private void drawArrow(Canvas c, boolean right) {
        Path p = new Path();
        if (right) { p.moveTo(-4, -8); p.lineTo(4, 0); p.lineTo(-4, 8); }
        else { p.moveTo(4, -8); p.lineTo(-4, 0); p.lineTo(4, 8); }
        c.drawPath(p, paint);
    }

    private void drawDone(Canvas c) {
        Path p = new Path();
        p.moveTo(-9, 0);
        p.lineTo(-3, 6);
        p.lineTo(9, -7);
        c.drawPath(p, paint);
    }
}
