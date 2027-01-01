package com.fireframe.home;

import android.graphics.*;
import android.widget.FrameLayout;

// With a radius, a pane of glass on the home screen: the dock, or the buttons at the top (see Liquid).
// Without one, the full page behind a menu (see Glass).
final class GlassView extends FrameLayout {
    final HomeScreen home;
    final Ui ui;
    final boolean bar;
    final float corner; // on the 1920 by 1080 canvas
    boolean transparent;
    private int veil;
    private Bitmap pane;
    private Object paneOf; // the scene, place and veil the pane was made for
    private String paneKey;
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final RectF box = new RectF();

    GlassView(HomeScreen s, int radius, int veil) {
        super(s.ctx);
        home = s;
        ui = new Ui(s.ctx);
        bar = radius > 0;
        corner = radius;
        this.veil = veil;
        setWillNotDraw(false);
        if (!bar) setLayerType(LAYER_TYPE_HARDWARE, null);
    }

    void setTint(int color) {
        veil = color;
        invalidate();
    }

    @Override protected void onDraw(Canvas c) {
        if (transparent) return;
        c.save();
        if (bar) {
            c.scale(home.s, home.s);
            drawBar(c, getWidth() / home.s, getHeight() / home.s);
        } else {
            Ui.fit(c, getWidth(), getHeight());
            Glass.page(c, ui);
        }
        c.restore();
    }

    private void drawBar(Canvas c, float w, float h) {
        float r = Math.min(corner, h / 2);
        Glass.shadow(c, ui, 0, 0, w, h, r, .8f, 3);
        Liquid.Scene sc = getParent() == home.base || getParent() == home ? Liquid.scene : null; // over a menu page there is nothing to bend
        fill.setShader(null);
        box.set(0, 0, w, h);
        if (sc == null) {
            fill.setColor(0xb8ffffff);
        } else {
            int milk = Liquid.milk(sc, getLeft() / home.s, getTop() / home.s, w, h, veil);
            String key = getLeft() + "," + getTop() + "," + getWidth() + "," + getHeight() + "," + milk;
            // While the dock changes width its old pane is stretched; the new one is made when it has stopped.
            boolean still = home.dockAnim == null || !home.dockAnim.isRunning();
            if (pane == null || (still && (paneOf != sc || !key.equals(paneKey)))) {
                try {
                    pane = Liquid.pane(sc, getLeft() / home.s, getTop() / home.s, w, h, r, milk);
                } catch (OutOfMemoryError e) {
                    pane = null;
                }
                paneOf = sc;
                paneKey = key;
            }
            fill.setColor(0xffffffff);
            if (pane != null) {
                BitmapShader b = new BitmapShader(pane, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP);
                Matrix m = new Matrix();
                m.setScale(w / pane.getWidth(), h / pane.getHeight());
                b.setLocalMatrix(m);
                fill.setShader(b);
            }
        }
        c.drawRoundRect(box, r, r, fill);
        Glass.rim(c, ui, 0, 0, w, h, r, sc != null && sc.dark ? .6f : 1);
    }
}
