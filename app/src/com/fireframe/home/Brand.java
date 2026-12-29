package com.fireframe.home;

import android.graphics.*;
import android.view.View;

// Screen printed in the same 1920 by 1080 coordinates as the launcher.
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

    @Override protected void onDraw(Canvas c) {
        c.save();
        Ui.fit(c, getWidth(), getHeight());
        Chrome.brandBackground(c, ui);
        Chrome.glassSurface(c, ui, 92, 38, 1828, 174, 34);
        Chrome.glassSurface(c, ui, 120, 196, 1800, 630, 38);
        // GT TV: the Tech Tower as it is, on the left (the GT logo lives in the top left corner of the screen now)
        Chrome.image(c, "brand/site/techtower.png", 150, 226, 680, 626, 255);

        layout(ui);
        ui.p.setStyle(Paint.Style.FILL);
        ui.p.setColor(0x66cfbd98);
        c.drawRoundRect(new RectF(1264, 278, 1408, 322), 22, 22, ui.p);
        ui.p.setStyle(Paint.Style.STROKE);
        ui.p.setStrokeWidth(1.5f);
        ui.p.setColor(0x9ab49a63);
        c.drawRoundRect(new RectF(1264, 278, 1408, 322), 22, 22, ui.p);
        ui.p.setStyle(Paint.Style.FILL);
        ui.caps(c, "EST. 1885", 1404, 310, 25, Chrome.INK, 4, Paint.Align.RIGHT);
        ui.rect(c, 706, 332, 1398, 336, Chrome.GOLD);
        for (int i = 0; i < TITLE.length(); i++) {
            if (TITLE.charAt(i) == ' ' || (i == T_AT && tGone)) continue; // Buzz has the T
            letter(c, ui, TITLE.charAt(i), LX[i], lbase, lsize, i >= T_AT);
        }
        Chrome.rule(c, ui, 700, 1404, 474, Chrome.GOLD);
        ui.caps(c, "ATLANTA, GA", 700, 524, 23, Chrome.MUTED, 5, Paint.Align.LEFT);
        ui.caps(c, "RAMBLIN' RECK", 1404, 524, 23, Chrome.PURPLE, 5, Paint.Align.RIGHT);

        ui.rect(c, 1437, 260, 1441, 574, Chrome.GOLD);
        chapterShield(c);
        ui.caps(c, "SINCE 1961", 1611, 600, 22, Chrome.INK, 5, Paint.Align.CENTER);
        ui.rect(c, 690, 658, 1230, 662, 0x9ab49a63);
        c.restore();
    }


    // ---- The name: a clean, flat wordmark with discreet navy and champagne contrast ----
    static final String TITLE = "GEORGIA TECH";
    static final int T_AT = 8; // index of the T in TECH, the one Buzz walks off with
    static final float[] LX = new float[TITLE.length()];
    static float lsize, lbase, tW, tCap;
    static volatile boolean tGone;

    // Set the line to the available measure (also on a fallback face) and remember where each letter sits.
    static void layout(Ui ui) {
        if (lsize > 0) return;
        float track = 5, raw = 0;
        for (int i = 0; i < TITLE.length(); i++) raw += ui.width(TITLE.substring(i, i + 1), 100, Chrome.COND);
        lsize = Math.min(100, 100 * (690 - track * (TITLE.length() - 1)) / raw);
        float x = 700;
        for (int i = 0; i < TITLE.length(); i++) {
            LX[i] = x;
            x += ui.width(TITLE.substring(i, i + 1), lsize, Chrome.COND) + track;
        }
        lbase = 408 + lsize * .34f;
        tW = ui.width("T", lsize, Chrome.COND);
        Rect r = new Rect();
        ui.p.setTypeface(Chrome.COND);
        ui.p.setTextSize(lsize);
        ui.p.getTextBounds("T", 0, 1, r);
        tCap = r.height();
    }

    // Georgia is navy; Tech is a muted champagne gold.
    static void letter(Canvas c, Ui ui, char ch, float x, float base, float size, boolean tech) {
        Paint p = ui.p;
        String s = String.valueOf(ch);
        int face = tech ? Chrome.GOLD : Chrome.PURPLE;
        p.setTypeface(Chrome.COND);
        p.setTextSize(size);
        p.setTextAlign(Paint.Align.LEFT);
        p.setStyle(Paint.Style.FILL);
        p.setColor(face);
        c.drawText(s, x, base, p);
    }

    private void chapterShield(Canvas c) {
        Path shield = new Path();
        shield.moveTo(1473, 234);
        shield.lineTo(1749, 234);
        shield.lineTo(1749, 503);
        shield.lineTo(1611, 560);
        shield.lineTo(1473, 503);
        shield.close();
        Paint p = ui.p;
        p.setStyle(Paint.Style.FILL);
        p.setColor(0x260a1f33);
        shield.offset(8, 8);
        c.drawPath(shield, p);
        shield.offset(-8, -8);
        p.setColor(Chrome.PAPER2);
        c.drawPath(shield, p);
        p.setColor(Chrome.GOLD);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(4f);
        c.drawPath(shield, p);
        p.setStyle(Paint.Style.FILL);
        Chrome.image(c, Chrome.reck(), 1488, 280, 1734, 500, 255);
    }

    private void tower(Canvas c) {
        int gold = (Chrome.TECH_GOLD & 0xffffff) | 0x66000000; // GT TV: the tower reads from the couch
        c.save();
        c.translate(1200, 0);
        Path roof = new Path();
        roof.moveTo(-49, 321);
        roof.lineTo(-23, 288);
        roof.lineTo(0, 232);
        roof.lineTo(23, 288);
        roof.lineTo(49, 321);
        roof.close();
        ui.p.setStyle(Paint.Style.FILL);
        ui.p.setColor(gold);
        c.drawPath(roof, ui.p);
        ui.rect(c, -54, 321, 54, 330, gold);
        ui.rect(c, -44, 330, 44, 388, gold);
        ui.p.setColor(Chrome.PAPER);
        for (int x = -26; x <= 26; x += 26)
            c.drawRoundRect(x - 7, 343, x + 7, 378, 7, 7, ui.p);
        ui.rect(c, -57, 388, 57, 400, gold);
        ui.rect(c, -49, 400, 49, 542, gold);
        ui.rect(c, -66, 542, 66, 566, gold);
        ui.rect(c, -97, 566, 97, 588, gold);
        ui.rect(c, -144, 588, 144, 616, gold);
        c.restore();
    }
}
