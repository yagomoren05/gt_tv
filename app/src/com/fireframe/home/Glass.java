package com.fireframe.home;

import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import java.util.Locale;

// The look of the menus (settings, all apps, folders, pickers, small menus): the wallpaper out of focus under
// Georgia Tech navy, quiet translucent surfaces, Inter for the text, and a white platter under whatever the
// remote is on. Same 1920 by 1080 canvas as Ui. The games keep the printed look in Chrome.
final class Glass {
    static final int LABEL = 0xffffffff, SECONDARY = 0xc4ffffff, ACCENT = Chrome.GOLD2,
        ON_FOCUS = Chrome.INK, ON_FOCUS_2 = 0xff3d5166;
    private static final int FOCUS = 0xfff6f8fa, FILL = 0x1effffff, FILL_CLEAR = 0x00ffffff, EDGE = 0x2effffff;
    // What a focusable surface is: an app's card, a wide row or button, or a line in a small menu.
    static final int CARD = 0, ROW = 1, LINE = 2;

    private static final int BW = 96, BH = 54;
    static volatile Bitmap backdrop; // the wallpaper, tiny and blurred; set when a wallpaper is shown
    private static final RectF box = new RectF();

    private Glass() {}

    // Android 11 has no blur for views, so the photo is shrunk to 96 by 54, blurred there, and stretched
    // back when it is drawn. Takes a few milliseconds and 20 KB. Called off the UI thread.
    static Bitmap blur(Bitmap photo) {
        if (photo == null) return null;
        try {
            Bitmap small = Bitmap.createBitmap(BW, BH, Bitmap.Config.ARGB_8888);
            Canvas c = new Canvas(small);
            float k = Math.max(BW / (float) photo.getWidth(), BH / (float) photo.getHeight()); // cropped like the wallpaper itself
            float w = photo.getWidth() * k, h = photo.getHeight() * k;
            c.drawBitmap(photo, null, new RectF((BW - w) / 2, (BH - h) / 2, (BW + w) / 2, (BH + h) / 2),
                    new Paint(Paint.FILTER_BITMAP_FLAG));
            int[] px = new int[BW * BH];
            small.getPixels(px, 0, BW, 0, 0, BW, BH);
            for (int pass = 0; pass < 3; pass++) px = smooth(smooth(px, BW, BH, 4, true), BW, BH, 4, false);
            calm(px);
            small.setPixels(px, 0, BW, 0, 0, BW, BH);
            return small;
        } catch (RuntimeException | OutOfMemoryError e) {
            return null; // the page is plain navy then
        }
    }

    // A bright photo is brought down, so white and gold text read over any wallpaper.
    static void calm(int[] px) {
        int top = 1;
        for (int p : px) top = Math.max(top, (3 * (p >> 16 & 255) + 6 * (p >> 8 & 255) + (p & 255)) / 10);
        float k = Math.min(1, 110f / top);
        for (int i = 0; i < px.length; i++) {
            int p = px[i];
            px[i] = 0xff000000 | (int) ((p >> 16 & 255) * k) << 16 | (int) ((p >> 8 & 255) * k) << 8 | (int) ((p & 255) * k);
        }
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

    // light: the frosted white of the home screen, for moving apps, where the dock's navy icons stay in view.
    static void page(Canvas c, Ui ui, boolean light) {
        ui.rect(c, 0, 0, Ui.W, Ui.H, light ? Chrome.PAPER3 : Chrome.PURPLE2);
        Bitmap b = backdrop;
        Paint p = ui.p;
        if (b != null) {
            box.set(0, 0, Ui.W, Ui.H);
            p.setColor(0xffffffff);
            c.drawBitmap(b, null, box, p);
        }
        p.setShader(new LinearGradient(0, 0, 0, Ui.H, light ? new int[] {0xdcf4f6f8, 0xd0f4f6f8} : new int[] {0xb8062644, 0xd6001a30},
                null, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, Ui.W, Ui.H, p);
        p.setShader(null);
    }

    // The large title, with Georgia Tech's logo small on the other side.
    static void title(Canvas c, Ui ui, String title, boolean light) {
        ui.text(c, title, 130, 128, 60, light ? Chrome.INK : LABEL, ui.bold, Paint.Align.LEFT);
        Chrome.image(c, light ? "brand/site/gt-paper.png" : "brand/site/gt.png", 1686, 74, 1790, 138, 255);
    }

    // The left half of a settings page: what it is about, big and centred.
    static void side(Canvas c, Ui ui, String title, String under) {
        float cx = 440;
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

    // f is how focused it is, 0 to 1: the surface turns white and a soft shadow lifts it off the page.
    static void platter(Canvas c, Ui ui, float w, float h, float f, int kind) {
        float in = kind == CARD ? 8 : 0, radius = kind == CARD ? 26 : kind == ROW ? 24 : 18;
        if (f > .01f && kind != LINE) {
            for (int i = 8; i >= 1; i--) { // a blurred shadow, built from rings that add up towards the middle
                float d = i * 3;
                ui.p.setStyle(Paint.Style.FILL);
                ui.p.setColor(Color.argb(Math.round(11 * f), 0, 10, 22));
                box.set(in - d, in - d + 12, w - in + d, h - in + d + 12);
                c.drawRoundRect(box, radius + d, radius + d, ui.p);
            }
        }
        surface(c, ui, in, in, w - in, h - in, radius, Ui.mix(kind == LINE ? FILL_CLEAR : FILL, FOCUS, f),
                kind == LINE ? 0 : Ui.mix(EDGE, FOCUS, f));
    }

    // The small menu that opens by a button or an app.
    static GradientDrawable panel(float radius, int edgeWidth) {
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[] {0xfb1c3f5f, 0xfb0c2a45});
        g.setCornerRadius(radius);
        g.setStroke(edgeWidth, 0x3dffffff);
        return g;
    }

    // ---- The remote's keys, at the bottom ----

    // The same line of text as Chrome.hints: groups split by spaces, each the key names and what they do.
    static void hints(Canvas c, Ui ui, String s, float cx, float cy, boolean light) {
        float total = hintsRow(c, ui, s, 0, cy, false, light);
        hintsRow(c, ui, s, cx - total / 2, cy, true, light);
    }

    private static float hintsRow(Canvas c, Ui ui, String s, float x0, float cy, boolean draw, boolean light) {
        float x = x0;
        for (String group : s.trim().split("\\s{4,}")) {
            if (x > x0) x += 44;
            int sep = group.indexOf("  ");
            for (String k : group.substring(0, sep).split(" ")) x += key(c, ui, k, x, cy, draw, light) + 8;
            String label = L.t(sentence(group.substring(sep).trim()));
            x += 4;
            if (draw) ui.text(c, label, x, cy + 9, 25, light ? Chrome.INK : SECONDARY, ui.body, Paint.Align.LEFT);
            x += ui.width(label, 25, ui.body);
        }
        return x - x0;
    }

    static String sentence(String s) {
        return s.isEmpty() ? s : s.charAt(0) + s.substring(1).toLowerCase(Locale.ROOT);
    }

    // Draws one key, if asked to, and returns how wide it is.
    static float key(Canvas c, Ui ui, String key, float x, float cy, boolean draw, boolean light) {
        boolean arrow = key.equals("UP") || key.equals("DOWN") || key.equals("LEFT") || key.equals("RIGHT");
        String label = key.equals("OK") ? key : L.t(sentence(key));
        float w = arrow ? 42 : Math.max(42, ui.width(label, 21, ui.bold) + 28);
        if (!draw) return w;
        int ink = light ? Chrome.INK : LABEL;
        surface(c, ui, x, cy - 21, x + w, cy + 21, 21, light ? 0x1f0a1f33 : 0x2effffff, 0);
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

    // Moving an app on the dock: the page under the dock, and what the Menu key would do right now.
    static void movePage(Canvas c, Ui ui, String folderHint) {
        page(c, ui, true);
        title(c, ui, L.t("Move"), true);
        if (folderHint != null) {
            float text = ui.width(folderHint, 27, ui.body), k = key(c, ui, "MENU", 0, 0, false, true), w = text + k + 50, l = 960 - w / 2;
            surface(c, ui, l, 826, l + w, 890, 32, 0x8cffffff, 0xb0ffffff);
            key(c, ui, "MENU", l + 12, 858, true, true);
            ui.text(c, folderHint, l + k + 26, 868, 27, Chrome.INK, ui.body, Paint.Align.LEFT);
        }
        hints(c, ui, "LEFT RIGHT  MOVE      UP DOWN  MENU      OK  DONE      BACK  CANCEL", 960, 976, true);
    }
}
