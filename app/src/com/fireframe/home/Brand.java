package com.fireframe.home;

import android.graphics.*;
import android.view.View;

// What is printed on the wallpaper, in the same 1920 by 1080 coordinates as the launcher.
final class Brand extends View {
    static final String KEY = "north_avenue";
    // Georgia Tech navy, white and gold. PURPLE and GREEN keep their inherited names for compatibility.
    static final int NAVY = 0xff003057, GOLD = 0xffb3a369, PAPER = 0xffffffff,
        INK = 0xff0a1f33, PANEL = 0xff0b3a5c, SELECTED = 0xff3a5dae,
        PURPLE = 0xff003057, GREEN = 0xff3a5dae, YELLOW = 0xffeaaa00,
        SHADOW = 0x40000000;
    // The site's own tokens live in Chrome (PAPER, INK, PURPLE, GOLD, TECH_GOLD, ...) with the fonts and the shared widgets.
    static Typeface BLOCK = Typeface.create("sans-serif-condensed", Typeface.BOLD); // Chrome.init swaps in Barlow Condensed
    private final Ui ui;

    Brand(HomeScreen s) {
        super(s.ctx);
        ui = new Ui(s.ctx);
    }

    // All that is printed on the wallpaper: the name, and the logo as a piece of gold glass. The clock, the date and
    // the greeting are views of HomeScreen.
    @Override protected void onDraw(Canvas c) {
        c.save();
        Ui.fit(c, getWidth(), getHeight());
        Chrome.image(c, "home/gt-glass.png", 1030, 250, 1846, 800, 255);
        layout(ui);
        for (int i = 0; i < TITLE.length(); i++) {
            if (TITLE.charAt(i) == ' ' || (i == T_AT && tGone)) continue;
            letter(c, ui, TITLE.charAt(i), LX[i], lbase, lsize, i >= T_AT);
        }
        c.restore();
    }

    // ---- The name, letter by letter, because Buzz walks off with one of them ----
    static final String TITLE = "Georgia Tech";
    static final int T_AT = 8; // index of the T in TECH, the one Buzz walks off with
    static final float[] LX = new float[TITLE.length()];
    static float lsize, lbase, tW, tCap;
    static volatile boolean tGone;

    static final float INSET = 36; // from the edge of the glass under the name to its first letter

    static float paneWidth(Ui ui) {
        layout(ui);
        int last = TITLE.length() - 1;
        return LX[last] + ui.width(TITLE.substring(last), lsize, ui.bold) + INSET - 96;
    }

    // Remembers where each letter sits.
    static void layout(Ui ui) {
        if (lsize > 0) return;
        lsize = 48;
        float x = 96 + INSET;
        for (int i = 0; i < TITLE.length(); i++) {
            LX[i] = x;
            x += ui.width(TITLE.substring(i, i + 1), lsize, ui.bold) - .8f;
        }
        lbase = 111; // level with the buttons on the right
        tW = ui.width("T", lsize, ui.bold);
        Rect r = new Rect();
        ui.p.getTextBounds("T", 0, 1, r);
        tCap = r.height();
    }

    // Georgia in ink, Tech in gold.
    static void letter(Canvas c, Ui ui, char ch, float x, float base, float size, boolean tech) {
        ui.text(c, String.valueOf(ch), x, base, size, tech ? Glass.homeGold() : Glass.homeInk(), ui.bold, Paint.Align.LEFT);
    }
}
