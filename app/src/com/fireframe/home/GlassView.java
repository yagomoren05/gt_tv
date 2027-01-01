package com.fireframe.home;

import android.graphics.Canvas;
import android.widget.FrameLayout;

// With a radius, the glass bar of the dock. Without one, the full page behind a menu (see Glass).
final class GlassView extends FrameLayout {
    final Ui ui;
    final boolean bar;
    final float corner;
    final float edgeWidth;
    boolean transparent;
    private int tint;

    GlassView(HomeScreen s, int radius, int tintColor) {
        super(s.ctx);
        ui = new Ui(s.ctx);
        bar = radius > 0;
        corner = s.px(Math.max(0, radius));
        edgeWidth = Math.max(1, s.px(1.3f));
        tint = tintColor;
        setWillNotDraw(false);
        if (!bar) setLayerType(LAYER_TYPE_HARDWARE, null);
    }

    void setTint(int color) {
        tint = color;
        invalidate();
    }

    @Override protected void onDraw(Canvas c) {
        if (transparent) return;
        if (bar) {
            android.graphics.Paint p = ui.p;
            android.graphics.RectF box = new android.graphics.RectF(0, 0, getWidth(), getHeight());
            p.setStyle(android.graphics.Paint.Style.FILL);
            p.setColor(0x38ffffff);
            c.drawRoundRect(box, corner, corner, p);
            p.setColor(tint);
            c.drawRoundRect(box, corner, corner, p);
            p.setStyle(android.graphics.Paint.Style.STROKE);
            p.setStrokeWidth(edgeWidth);
            p.setColor(0x7affffff);
            c.drawRoundRect(new android.graphics.RectF(.5f, .5f, getWidth() - .5f, getHeight() - .5f), corner, corner, p);
            p.setStyle(android.graphics.Paint.Style.FILL);
        } else {
            c.save();
            Ui.fit(c, getWidth(), getHeight());
            Glass.page(c, ui, false);
            c.restore();
        }
    }
}
