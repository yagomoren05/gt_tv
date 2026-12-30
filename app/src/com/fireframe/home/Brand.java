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
    private final HomeScreen home;

    Brand(HomeScreen s) {
        super(s.ctx);
        home = s;
        ui = new Ui(s.ctx);
    }

    @Override protected void onDraw(Canvas c) {
        c.save();
        Ui.fit(c, getWidth(), getHeight());
        Chrome.brandBackground(c, ui);

        // A calm header with the system actions floating in their own glass capsule.
        Chrome.glassSurface(c, ui, 92, 38, 1180, 174, 36);
        Chrome.glassSurface(c, ui, 1206, 38, 1828, 174, 36);

        // Two hero cards keep the clock and the campus artwork in the first glance.
        Chrome.glassSurface(c, ui, 92, 210, 986, 452, 40);
        Chrome.glassSurface(c, ui, 1012, 210, 1828, 452, 40);

        // A pair of content cards anchor the bottom of the screen without crowding the app row.
        Chrome.glassSurface(c, ui, 92, 686, 1168, 920, 38);
        Chrome.glassSurface(c, ui, 1194, 686, 1828, 920, 38);

        layout(ui);
        // Georgia Tech wordmark and its quiet campus signature.
        ui.rect(c, 315, 68, 318, 145, 0x9ab49a63);
        for (int i = 0; i < TITLE.length(); i++) {
            if (TITLE.charAt(i) == ' ' || (i == T_AT && tGone)) continue;
            letter(c, ui, TITLE.charAt(i), LX[i], lbase, lsize, i >= T_AT);
        }
        ui.caps(c, "ATLANTA, GA  ·  EST. 1885", 360, 158, 22, Chrome.MUTED, 3.2f, Paint.Align.LEFT);

        // Greeting and place are part of the glass, while the live clock/date are native views.
        ui.caps(c, "WELCOME BACK, YELLOW JACKETS", 152, 270, 21, Chrome.GOLD, 3.4f, Paint.Align.LEFT);
        int hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY);
        String greeting = hour < 12 ? "Good morning," : hour < 18 ? "Good afternoon," : "Good evening,";
        ui.text(c, greeting, 572, 330, 42, Chrome.INK, Chrome.TEXT, Paint.Align.LEFT);
        ui.text(c, "Yellow Jackets!", 572, 379, 43, Chrome.TECH_GOLD, Chrome.TEXT, Paint.Align.LEFT);
        ui.caps(c, "PROGRESS AND SERVICE", 574, 422, 20, Chrome.INK, 3.5f, Paint.Align.LEFT);

        ui.caps(c, "LIFE AT GEORGIA TECH", 1052, 256, 21, Chrome.GOLD, 3.4f, Paint.Align.LEFT);
        ui.caps(c, "ATLANTA  ·  GEORGIA", 1780, 256, 18, Chrome.INK, 2.8f, Paint.Align.RIGHT);
        Chrome.image(c, "brand/site/techtower.png", 1100, 270, 1435, 436, 255);
        Chrome.image(c, "home/buzz.png", 1515, 270, 1786, 434, 255);

        ui.caps(c, "CAMPUS SPOTLIGHT", 136, 730, 20, Chrome.GOLD, 3.5f, Paint.Align.LEFT);
        Chrome.image(c, Chrome.reck(), 132, 752, 410, 892, 255);
        ui.text(c, "YELLOW JACKETS", 448, 812, 42, Chrome.INK, Chrome.TEXT, Paint.Align.LEFT);
        ui.text(c, "Progress and service", 450, 858, 27, Chrome.MUTED, Chrome.TEXT, Paint.Align.LEFT);

        ui.caps(c, "ATLANTA, GEORGIA", 1236, 730, 20, Chrome.GOLD, 3.5f, Paint.Align.LEFT);
        String weather = Weather.line(home.prefs);
        if (weather.isEmpty()) {
            ui.text(c, "Home of the", 1238, 790, 28, Chrome.INK, Chrome.TEXT, Paint.Align.LEFT);
            ui.text(c, "Yellow Jackets", 1238, 832, 37, Chrome.TECH_GOLD, Chrome.TEXT, Paint.Align.LEFT);
        } else {
            ui.text(c, weather, 1238, 812, 34, Chrome.INK, Chrome.TEXT, Paint.Align.LEFT);
            ui.text(c, home.prefs.getString("weather_city", "Atlanta"), 1238, 858, 27, Chrome.MUTED, Chrome.TEXT, Paint.Align.LEFT);
        }
        Chrome.image(c, "home/buzz.png", 1510, 742, 1790, 900, 255);

        // The small page indicators echo the understated navigation in the reference.
        Paint dot = ui.p;
        dot.setStyle(Paint.Style.FILL);
        for (int n = 0; n < 4; n++) {
            dot.setColor(n == 0 ? Chrome.TECH_GOLD : 0x88909aa5);
            c.drawCircle(912 + n * 40, 934, n == 0 ? 9 : 7, dot);
        }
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
        float track = 2.6f, raw = 0;
        for (int i = 0; i < TITLE.length(); i++) raw += ui.width(TITLE.substring(i, i + 1), 70, Chrome.COND);
        lsize = Math.min(70, 70 * (690 - track * (TITLE.length() - 1)) / raw);
        float x = 360;
        for (int i = 0; i < TITLE.length(); i++) {
            LX[i] = x;
            x += ui.width(TITLE.substring(i, i + 1), lsize, Chrome.COND) + track;
        }
        lbase = 130;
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
