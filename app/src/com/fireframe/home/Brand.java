package com.fireframe.home;

import android.graphics.*;
import android.text.format.DateFormat;
import android.view.View;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;

// Georgia Tech home identity, drawn in the launcher's 1920x1080 canvas over the campus photo.
final class Brand extends View {
    static final String KEY = "north_avenue";
    static final int NAVY = 0xff003057, GOLD = 0xffb3a369, PAPER = 0xffffffff,
        INK = 0xff0a1f33, PANEL = 0xff0b3a5c, SELECTED = 0xff3a5dae,
        PURPLE = 0xff003057, GREEN = 0xff3a5dae, YELLOW = 0xffeaaa00,
        SHADOW = 0x26000000;
    static Typeface BLOCK = Typeface.create("sans-serif-condensed", Typeface.BOLD);

    // BuzzGag animates the final T in the header.
    static final String TITLE = "GEORGIA TECH";
    static final int T_AT = 8;
    static final float[] LX = new float[TITLE.length()];
    static float lsize = 54, lbase = 111, tW, tCap;
    static volatile boolean tGone;

    private final Ui ui;
    private final HomeScreen home;

    static void layout(Ui ui) {
        float x = 310;
        for (int i = 0; i < TITLE.length(); i++) {
            LX[i] = x;
            String s = TITLE.substring(i, i + 1);
            float w = ui.width(s, lsize, Chrome.COND);
            if (i == T_AT) {
                tW = w;
                Rect bounds = new Rect();
                ui.p.setTypeface(Chrome.COND);
                ui.p.setTextSize(lsize);
                ui.p.getTextBounds("T", 0, 1, bounds);
                tCap = bounds.height();
            }
            x += w;
        }
    }

    static void letter(Canvas c, Ui ui, char ch, float x, float base, float size, boolean tech) {
        ui.p.setTypeface(Chrome.COND);
        ui.p.setTextSize(size);
        ui.p.setTextAlign(Paint.Align.LEFT);
        ui.p.setStyle(Paint.Style.FILL);
        ui.p.setColor(tech ? Chrome.GOLD : Chrome.PURPLE);
        c.drawText(String.valueOf(ch), x, base, ui.p);
    }

    Brand(HomeScreen s) {
        super(s.ctx);
        home = s;
        ui = new Ui(s.ctx);
    }

    @Override protected void onDraw(Canvas c) {
        c.save();
        Ui.fit(c, getWidth(), getHeight());
        Chrome.brandBackground(c, ui);
        layout(ui);

        // Header and live status chip.
        Chrome.glassSurface(c, ui, 92, 48, 1010, 218, 34);
        for (int i = 0; i < TITLE.length(); i++) {
            if (i == T_AT && tGone) continue;
            letter(c, ui, TITLE.charAt(i), LX[i], lbase + 14, lsize, i == T_AT);
        }
        ui.caps(c, "ATLANTA, GA  ·  EST. 1885", 314, 178, 22, Chrome.MUTED, 4, Paint.Align.LEFT);
        status(c);

        // Welcome and clock, with the time and greeting in separate columns.
        Chrome.glassSurface(c, ui, 92, 250, 1010, 492, 38);
        ui.rect(c, 468, 302, 471, 446, 0x667f755e);
        greeting(c);

        // Lower campus cards leave the Tech Tower visible in the wallpaper above the dock.
        Chrome.glassSurface(c, ui, 92, 730, 1198, 976, 36);
        ui.caps(c, "CAMPUS SPOTLIGHT", 132, 786, 22, Chrome.INK, 3, Paint.Align.LEFT);
        Chrome.image(c, Chrome.reck(), 122, 805, 322, 946, 255);
        ui.text(c, "YELLOW JACKETS", 350, 864, 48, Chrome.INK, Chrome.SLAB, Paint.Align.LEFT);
        ui.caps(c, "PROGRESS AND SERVICE", 354, 907, 24, 0xff9a7415, 3, Paint.Align.LEFT);
        ui.rect(c, 354, 927, 1128, 930, Chrome.GOLD);
        ui.caps(c, "ATLANTA  ·  EST. 1885", 1128, 954, 18, Chrome.MUTED, 3, Paint.Align.RIGHT);

        Chrome.glassSurface(c, ui, 1220, 730, 1828, 976, 36);
        ui.caps(c, "ATLANTA, GEORGIA", 1260, 786, 22, Chrome.INK, 3, Paint.Align.LEFT);
        weather(c);
        Chrome.image(c, "home/buzz.png", 1550, 796, 1788, 958, 255);

        // A quiet page indicator mirrors the reference concept.
        ui.p.setStyle(Paint.Style.FILL);
        float[] xs = {888, 930, 972, 1014};
        for (int i = 0; i < xs.length; i++) {
            ui.p.setColor(i == 0 ? Chrome.GOLD2 : 0x99ffffff);
            c.drawCircle(xs[i], 1024, i == 0 ? 9 : 7, ui.p);
        }
        c.restore();
    }

    private void status(Canvas c) {
        Chrome.glassSurface(c, ui, 1508, 54, 1828, 144, 44);
        Paint p = ui.p;
        p.setColor(Chrome.INK);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(4);
        c.drawArc(new RectF(1532, 78, 1570, 116), 225, 90, false, p);
        c.drawArc(new RectF(1538, 84, 1564, 110), 225, 90, false, p);
        p.setStyle(Paint.Style.FILL);
        c.drawCircle(1551, 108, 3, p);
        boolean h24 = DateFormat.is24HourFormat(home.ctx);
        String time = DateFormat.format(h24 ? "H:mm" : "h:mm a", new Date()).toString();
        String date = new SimpleDateFormat("EEE, d MMM", L.locale()).format(new Date());
        ui.text(c, time, 1590, 98, 26, Chrome.INK, Chrome.TEXT, Paint.Align.LEFT);
        ui.caps(c, date.toUpperCase(L.locale()), 1798, 122, 14, Chrome.MUTED, 2, Paint.Align.RIGHT);
    }

    private void greeting(Canvas c) {
        int hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        String salutation = hour < 12 ? "GOOD MORNING," : hour < 18 ? "GOOD AFTERNOON," : "GOOD EVENING,";
        ui.caps(c, salutation, 520, 344, 24, Chrome.INK, 3, Paint.Align.LEFT);
        ui.text(c, "YELLOW JACKETS!", 520, 392, 40, 0xff9a7415, Chrome.SLAB, Paint.Align.LEFT);
        ui.caps(c, "PROGRESS AND SERVICE", 522, 444, 18, Chrome.MUTED, 3, Paint.Align.LEFT);
    }

    private void weather(Canvas c) {
        String current = Weather.line(home.prefs);
        String city = home.prefs.getString("weather_city", "");
        if (current.isEmpty()) {
            ui.text(c, "HOME OF THE", 1260, 862, 29, Chrome.INK, Chrome.COND, Paint.Align.LEFT);
            ui.text(c, "YELLOW JACKETS", 1260, 905, 37, 0xff9a7415, Chrome.SLAB, Paint.Align.LEFT);
            ui.caps(c, "CAMPUS  ·  MIDTOWN ATLANTA", 1262, 946, 17, Chrome.MUTED, 2, Paint.Align.LEFT);
            return;
        }
        ui.text(c, current, 1260, 868, 29, Chrome.INK, Chrome.COND, Paint.Align.LEFT);
        ui.caps(c, city.toUpperCase(L.locale()), 1262, 916, 18, Chrome.MUTED, 2, Paint.Align.LEFT);
    }
}
