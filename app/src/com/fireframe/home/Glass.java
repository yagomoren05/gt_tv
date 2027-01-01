package com.fireframe.home;

import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

// The look of GT TV: white and gold. The pages of the menus are the wallpaper far out of focus under a white veil,
// with white surfaces on them, Inter in navy ink, and gold under whatever the remote is on. The apps are the other way
// round: a gold page, clear glass, and white under what the remote is on. Same 1920 by 1080 canvas as Ui. The games keep the printed look in Chrome.
final class Glass {
    static final int LABEL = Chrome.INK, SECONDARY = 0xb80a1f33, ACCENT = 0xff695518, // gold that reads on white
        ON_FOCUS = Chrome.PURPLE3, ON_FOCUS_2 = 0xff3f3413;
    static final int GOLD_TOP = 0xfff2e2b4, GOLD_BOTTOM = 0xffcfb062; // what has the focus
    private static final int FILL = 0xa6ffffff, FILL_CLEAR = 0x00ffffff, EDGE = 0xe6ffffff;
    // What a focusable surface is: an app's card in a menu, a wide row or button, a line in a small menu,
    // an app in the top row, a round button over the apps, or a choice in the quick menu.
    static final int CARD = 0, ROW = 1, LINE = 2, DOCK = 3, ROUND = 4, CHOICE = 5;

    // Written straight on the wallpaper of the home screen: ink on a light one, white on a dark one.
    static boolean onDark() { Liquid.Scene s = Liquid.scene; return s != null && s.dark; }
    static int homeInk() { return onDark() ? 0xffffffff : LABEL; }
    static int homeSoft() { return onDark() ? 0xd9ffffff : SECONDARY; }
    static int homeGold() { return onDark() ? 0xfff0dca6 : ACCENT; }

    static volatile Bitmap gold; // the page of the apps
    private static final int BW = 96, BH = 54;
    static volatile Bitmap backdrop; // the wallpaper, tiny and blurred; set when a wallpaper is shown
    private static final RectF box = new RectF();

    private Glass() {}

    // Android 11 has no blur for views, so the photo is shrunk to 96 by 54, blurred there, and stretched
    // back when it is drawn. Takes a few milliseconds and 20 KB. Called off the UI thread.
    static Bitmap blur(Bitmap photo) {
        if (photo == null) return null;
        try {
            int[] px = shrink(photo, BW, BH);
            for (int pass = 0; pass < 3; pass++) px = smooth(smooth(px, BW, BH, 4, true), BW, BH, 4, false);
            return Bitmap.createBitmap(px, BW, BH, Bitmap.Config.ARGB_8888);
        } catch (RuntimeException | OutOfMemoryError e) {
            return null; // the page is plain white then
        }
    }

    // The pixels of a photo at w by h, cropped like the wallpaper itself.
    static int[] shrink(Bitmap photo, int w, int h) {
        Bitmap small = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        float k = Math.max(w / (float) photo.getWidth(), h / (float) photo.getHeight());
        float pw = photo.getWidth() * k, ph = photo.getHeight() * k;
        new Canvas(small).drawBitmap(photo, null, new RectF((w - pw) / 2, (h - ph) / 2, (w + pw) / 2, (h + ph) / 2),
                new Paint(Paint.FILTER_BITMAP_FLAG));
        int[] px = new int[w * h];
        small.getPixels(px, 0, w, 0, 0, w, h);
        return px;
    }

    // The average of the 2r+1 pixels around each one, along the rows or down the columns. Edges repeat.
    static int[] smooth(int[] in, int w, int h, int r, boolean across) {
        int[] out = new int[in.length];
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
            int red = 0, green = 0, blue = 0, n = 2 * r + 1;
            for (int d = -r; d <= r; d++) {
                int p = across ? in[y * w + Math.max(0, Math.min(w - 1, x + d))] : in[Math.max(0, Math.min(h - 1, y + d)) * w + x];
                red += p >> 16 & 255;
                green += p >> 8 & 255;
                blue += p & 255;
            }
            out[y * w + x] = 0xff000000 | red / n << 16 | green / n << 8 | blue / n;
        }
        return out;
    }

    // ---- The page ----

    static void page(Canvas c, Ui ui) {
        ui.rect(c, 0, 0, Ui.W, Ui.H, 0xfff8f4ea);
        Bitmap b = backdrop;
        Paint p = ui.p;
        if (b != null) {
            box.set(0, 0, Ui.W, Ui.H);
            p.setColor(0xffffffff);
            c.drawBitmap(b, null, box, p);
        }
        p.setDither(true);
        // Dense enough for ink to read over any photo, black ones too.
        p.setShader(new LinearGradient(0, 0, 0, Ui.H, new int[] {0xccfdfcf9, 0xb8f9f4e8}, null, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, Ui.W, Ui.H, p);
        p.setShader(null);
    }

    // Behind the apps: gold silk.
    static void goldPage(Canvas c, Ui ui) {
        ui.rect(c, 0, 0, Ui.W, Ui.H, 0xffe6cd92);
        Bitmap b = gold;
        if (b == null) return;
        box.set(0, 0, Ui.W, Ui.H);
        ui.p.setColor(0xffffffff);
        c.drawBitmap(b, null, box, ui.p);
    }

    // The large title, with Georgia Tech's logo small on the other side.
    static void title(Canvas c, Ui ui, String title) {
        ui.text(c, title, 130, 128, 60, LABEL, ui.bold, Paint.Align.LEFT);
        Chrome.image(c, "brand/site/gt.png", 1686, 74, 1790, 138, 255);
    }

    // The left half of a settings page: what it is about, big and centred.
    static void side(Canvas c, Ui ui, String title, String under) {
        float cx = 440;
        shadow(c, ui, cx - 120, 300, cx + 120, 540, 54, .6f, 2);
        surface(c, ui, cx - 120, 300, cx + 120, 540, 54, FILL, EDGE);
        float size = 60;
        while (size > 34 && ui.width(title, size, ui.bold) > 620) size -= 2;
        ui.text(c, title, cx, 628, size, LABEL, ui.bold, Paint.Align.CENTER);
        if (under != null) ui.text(c, under, cx, 678, 28, SECONDARY, ui.body, Paint.Align.CENTER);
    }

    // ---- Surfaces ----

    private static void surface(Canvas c, Ui ui, float l, float t, float r, float b, float radius, int fill, int edge) {
        Paint p = ui.p;
        p.setStyle(Paint.Style.FILL);
        p.setColor(fill);
        box.set(l, t, r, b);
        c.drawRoundRect(box, radius, radius, p);
        if (Color.alpha(edge) == 0) return;
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(1.5f);
        p.setColor(edge);
        box.inset(.75f, .75f);
        c.drawRoundRect(box, radius - .75f, radius - .75f, p);
        p.setStyle(Paint.Style.FILL);
    }

    private static final Map<String, Bitmap> shadows = new HashMap<>();

    // A soft shadow, f strong. It is worked out once per size, at a quarter of it, and then drawn as one picture:
    // a stack of translucent shapes would be painted again on every frame of a focus animation.
    static void shadow(Canvas c, Ui ui, float l, float t, float r, float b, float radius, float f, int soft) {
        int w = Math.round((r - l) / 4), h = Math.round((b - t) / 4), m = soft * 4;
        if (w < 1 || h < 1 || f <= 0) return;
        String key = w + "," + h + "," + Math.round(radius) + "," + soft;
        Bitmap s = shadows.get(key);
        if (s == null) {
            try {
                int sw = w + 2 * m, sh = h + 2 * m;
                s = Bitmap.createBitmap(sw, sh, Bitmap.Config.ARGB_8888);
                Canvas k = new Canvas(s);
                k.drawColor(0xff000000);
                Paint white = new Paint(Paint.ANTI_ALIAS_FLAG);
                white.setColor(0xffffffff);
                k.drawRoundRect(new RectF(m, m, m + w, m + h), radius / 4, radius / 4, white);
                int[] px = new int[sw * sh];
                s.getPixels(px, 0, sw, 0, 0, sw, sh);
                for (int pass = 0; pass < 3; pass++) px = smooth(smooth(px, sw, sh, soft, true), sw, sh, soft, false);
                for (int i = 0; i < px.length; i++) px[i] = (px[i] & 255) << 24;
                s = Bitmap.createBitmap(px, sw, sh, Bitmap.Config.ARGB_8888).extractAlpha();
            } catch (OutOfMemoryError e) {
                return;
            }
            if (shadows.size() > 40) shadows.clear();
            shadows.put(key, s);
        }
        Paint p = ui.p;
        p.setStyle(Paint.Style.FILL);
        p.setColor(Color.argb(Math.round(100 * f), 84, 58, 8));
        float d = m * 4, down = soft * 4;
        box.set(l - d, t - d + down, r + d, b + d + down);
        c.drawBitmap(s, null, box, p); // an alpha picture takes the colour of the paint
    }

    // The light on the edge of a pane: bright above and below, where it faces the light, faint at the sides.
    static void rim(Canvas c, Ui ui, float l, float t, float r, float b, float radius, float f) {
        Paint p = ui.p;
        p.setStyle(Paint.Style.STROKE);
        p.setColor(0xffffffff);
        int hi = Color.argb(Math.round(255 * f), 255, 255, 255), lo = Color.argb(Math.round(110 * f), 255, 255, 255);
        p.setShader(new LinearGradient(l, t, l + (r - l) * .35f, b, new int[] {hi, lo, hi}, null, Shader.TileMode.CLAMP));
        p.setStrokeWidth(2.2f);
        box.set(l + 1.1f, t + 1.1f, r - 1.1f, b - 1.1f);
        c.drawRoundRect(box, radius - 1.1f, radius - 1.1f, p);
        p.setShader(null);
        p.setStrokeWidth(1);
        p.setColor(0x24765a1c); // and a hairline around it, so it holds its shape over white
        box.set(l - .5f, t - .5f, r + .5f, b + .5f);
        c.drawRoundRect(box, radius + .5f, radius + .5f, p);
        p.setStyle(Paint.Style.FILL);
    }

    // f is how focused it is, 0 to 1: the surface fills with gold, or with white on the gold page, and a shadow lifts it off the page.
    static void platter(Canvas c, Ui ui, float w, float h, float f, int kind) {
        float in = kind == CARD || kind == CHOICE ? 8 : 0, radius = in > 0 ? 26 : kind == ROW ? 24 : kind == DOCK ? 30 : kind == ROUND ? h / 2 : 18;
        boolean bare = kind == LINE || kind == ROUND; // nothing there until it has the focus
        boolean onGold = kind == CARD || kind == DOCK || kind == ROUND;
        float l = in, t = in, r = w - in, b = h - in;
        if (!bare) shadow(c, ui, l, t, r, b, radius, .45f, 1);
        if (!bare) shadow(c, ui, l, t, r, b, radius, f, 2);
        surface(c, ui, l, t, r, b, radius, bare ? FILL_CLEAR : onGold ? 0x59ffffff : FILL, bare ? 0 : onGold ? 0x8cffffff : EDGE);
        if (f <= .01f) return;
        Paint p = ui.p;
        p.setShader(new LinearGradient(0, t, 0, b, onGold ? 0xffffffff : GOLD_TOP, onGold ? 0xfffdf9ee : GOLD_BOTTOM, Shader.TileMode.CLAMP));
        p.setColor(Color.argb(Math.round(255 * f), 255, 255, 255));
        box.set(l, t, r, b);
        c.drawRoundRect(box, radius, radius, p);
        p.setShader(null);
        rim(c, ui, l, t, r, b, radius, f);
    }

    // A white card that floats over the home screen.
    static void sheet(Canvas c, Ui ui, float l, float t, float r, float b, float radius) {
        shadow(c, ui, l, t, r, b, radius, 1, 2);
        surface(c, ui, l, t, r, b, radius, 0xf0ffffff, 0);
        rim(c, ui, l, t, r, b, radius, 1);
    }

    // The small menu that opens by a button or an app.
    static GradientDrawable panel(float radius, int edgeWidth) {
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[] {0xfaffffff, 0xfaf9f4e8});
        g.setCornerRadius(radius);
        g.setStroke(edgeWidth, 0x3db3a369);
        return g;
    }

    // ---- The remote's keys, at the bottom ----

    // The same line of text as Chrome.hints: groups split by spaces, each the key names and what they do.
    static void hints(Canvas c, Ui ui, String s, float cx, float cy) {
        float total = hintsRow(c, ui, s, 0, cy, false);
        hintsRow(c, ui, s, cx - total / 2, cy, true);
    }

    private static float hintsRow(Canvas c, Ui ui, String s, float x0, float cy, boolean draw) {
        float x = x0;
        for (String group : s.trim().split("\\s{4,}")) {
            if (x > x0) x += 44;
            int sep = group.indexOf("  ");
            for (String k : group.substring(0, sep).split(" ")) x += key(c, ui, k, x, cy, draw) + 8;
            String label = L.t(sentence(group.substring(sep).trim()));
            x += 4;
            if (draw) ui.text(c, label, x, cy + 9, 25, SECONDARY, ui.body, Paint.Align.LEFT);
            x += ui.width(label, 25, ui.body);
        }
        return x - x0;
    }

    static String sentence(String s) {
        return s.isEmpty() ? s : s.charAt(0) + s.substring(1).toLowerCase(Locale.ROOT);
    }

    // Draws one key, if asked to, and returns how wide it is.
    static float key(Canvas c, Ui ui, String key, float x, float cy, boolean draw) {
        boolean arrow = key.equals("UP") || key.equals("DOWN") || key.equals("LEFT") || key.equals("RIGHT");
        String label = key.equals("OK") ? key : L.t(sentence(key));
        float w = arrow ? 42 : Math.max(42, ui.width(label, 21, ui.bold) + 28);
        if (!draw) return w;
        int ink = LABEL;
        surface(c, ui, x, cy - 21, x + w, cy + 21, 21, 0x1a0a1f33, 0);
        if (!arrow) {
            ui.text(c, label, x + w / 2, cy + 7.5f, 21, ink, ui.bold, Paint.Align.CENTER);
            return w;
        }
        Paint p = ui.p;
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(3);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setColor(ink);
        c.save();
        c.rotate(key.equals("RIGHT") ? 0 : key.equals("DOWN") ? 90 : key.equals("LEFT") ? 180 : 270, x + w / 2, cy);
        c.drawLine(x + w / 2 - 3, cy - 7, x + w / 2 + 4, cy, p);
        c.drawLine(x + w / 2 + 4, cy, x + w / 2 - 3, cy + 7, p);
        c.restore();
        p.setStrokeCap(Paint.Cap.BUTT);
        p.setStyle(Paint.Style.FILL);
        return w;
    }

    // Moving an app on the dock: the page around the top row, and what the Menu key would do right now.
    static void movePage(Canvas c, Ui ui, String folderHint) {
        goldPage(c, ui);
        ui.text(c, L.t("Move"), 96, 112, 60, LABEL, ui.bold, Paint.Align.LEFT);
        hints(c, ui, "LEFT RIGHT  MOVE      UP DOWN  MENU      OK  DONE      BACK  CANCEL", 960, 1004);
        if (folderHint != null) {
            float w = key(c, ui, "MENU", 0, 0, false) + 12 + ui.width(folderHint, 25, ui.body), x = 960 - w / 2;
            x += key(c, ui, "MENU", x, 940, true) + 12;
            ui.text(c, folderHint, x, 949, 25, SECONDARY, ui.body, Paint.Align.LEFT);
        }
    }
}
