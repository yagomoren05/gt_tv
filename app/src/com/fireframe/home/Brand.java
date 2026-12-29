package com.fireframe.home;

import android.graphics.*;
import android.view.View;

// Georgia Tech's home screen identity: warm white glass, champagne gold and a quiet campus backdrop.
// All artwork is drawn once into the existing hardware-accelerated brand layer.
final class Brand extends View {
    static final String KEY = "north_avenue";
    static final int NAVY = 0xff003057, GOLD = 0xffb3a369, PAPER = 0xffffffff,
        INK = 0xff0a1f33, PANEL = 0xff0b3a5c, SELECTED = 0xff3a5dae,
        PURPLE = 0xff003057, GREEN = 0xff3a5dae, YELLOW = 0xffeaaa00,
        SHADOW = 0x26000000;
    static Typeface BLOCK = Typeface.create("sans-serif-condensed", Typeface.BOLD);

    private final Ui ui;

    Brand(HomeScreen s) {
        super(s.ctx);
        ui = new Ui(s.ctx);
    }

    @Override protected void onDraw(Canvas c) {
        c.save();
        Ui.fit(c, getWidth(), getHeight());
        Chrome.brandBackground(c, ui);

        // A compact identity bar: the official GT mark is placed by HomeScreen on top of this glass.
        Chrome.glassSurface(c, ui, 92, 38, 1010, 174, 34);
        ui.text(c, "GEORGIA TECH", 310, 111, 54, Chrome.INK, Chrome.COND, Paint.Align.LEFT);
        ui.caps(c, "ATLANTA, GEORGIA  ·  EST. 1885", 314, 145, 22, Chrome.MUTED, 4, Paint.Align.LEFT);

        // The clock lives in this panel as a native TextView, so it remains crisp and updates every minute.
        Chrome.glassSurface(c, ui, 92, 196, 970, 630, 38);
        ui.caps(c, "WELCOME BACK, YELLOW JACKETS", 154, 278, 24, Chrome.GOLD, 4, Paint.Align.LEFT);
        ui.text(c, "PROGRESS AND SERVICE", 154, 582, 25, Chrome.INK, Chrome.COND, Paint.Align.LEFT);
        ui.rect(c, 154, 600, 580, 602, 0x66b3a369);

        // Campus landmark panel. Keep the illustration soft and let the wallpaper show through.
        Chrome.glassSurface(c, ui, 1000, 196, 1828, 630, 38);
        ui.caps(c, "LIFE AT GEORGIA TECH", 1060, 270, 23, Chrome.GOLD, 4, Paint.Align.LEFT);
        Chrome.image(c, "brand/site/techtower.png", 1080, 280, 1690, 600, 255);
        Chrome.image(c, "home/buzz.png", 1610, 430, 1770, 602, 255);
        ui.caps(c, "ATLANTA  ·  GEORGIA", 1768, 590, 19, Chrome.INK, 3, Paint.Align.RIGHT);

        c.restore();
    }
}
