package com.fireframe.home;

import android.graphics.*;

// Liquid Glass for a TV that cannot blur a view (Android 11). The wallpaper does not move, so a piece of glass
// is worked out once from it: the photo a little out of focus, bent at the rim as a thick pane bends it, with the
// colours parting slightly where it bends most. The result is a small bitmap; drawing it costs nothing per frame.
final class Liquid {
    static final int W = 640, H = 360; // the wallpaper the panes are cut from
    static final float K = Ui.W / (float) W;

    // The wallpaper of one moment, as pixels.
    static final class Scene {
        final int[] px;
        final boolean dark; // what is written straight on it has to be white

        Scene(int[] px) {
            this.px = px;
            dark = luminance(px, 0, 0, W * 55 / 100, H * 7 / 10) < .30f;
        }
    }

    static volatile Scene scene, gold; // the wallpaper, and the gold page of the apps

    private Liquid() {}

    // Called off the UI thread, when a wallpaper is shown. Null if there is no memory for it: the glass is plain then.
    static Scene look(Bitmap photo) {
        if (photo == null) return null;
        try {
            int[] px = Glass.shrink(photo, W, H);
            for (int pass = 0; pass < 2; pass++) px = Glass.smooth(Glass.smooth(px, W, H, 3, true), W, H, 3, false);
            return new Scene(px);
        } catch (RuntimeException | OutOfMemoryError e) {
            return null;
        }
    }

    // How bright a part of the picture is to the eye, 0 to 1.
    static float luminance(int[] px, int l, int t, int r, int b) {
        double sum = 0;
        int n = 0;
        for (int y = t; y < b; y += 4) for (int x = l; x < r; x += 4, n++) {
            int p = px[y * W + x];
            sum += .2126 * Math.pow((p >> 16 & 255) / 255.0, 2.2) + .7152 * Math.pow((p >> 8 & 255) / 255.0, 2.2)
                    + .0722 * Math.pow((p & 255) / 255.0, 2.2);
        }
        return n == 0 ? 1 : (float) (sum / n);
    }

    // How milky a pane has to be. Its text follows the whole photo, so where the photo right behind it is the other
    // way round (a dark sky over a bright earth), the glass gets thicker until the text reads.
    static int milk(Scene s, float l, float t, float w, float h, int veil) {
        float here = luminance(s.px, Math.max(0, (int) (l / K)), Math.max(0, (int) (t / K)),
                Math.min(W, (int) ((l + w) / K)), Math.min(H, (int) ((t + h) / K)));
        if (s.dark) return Math.round(0x52 + 0x70 * Math.min(1, here / .3f)) << 24 | 0x142a3e;
        int least = Math.round(0xc4 * Math.max(0, Math.min(1, (.6f - here) / .45f)));
        return Math.max(veil >>> 24, least) << 24 | veil & 0xffffff;
    }

    // The pane that covers l, t, w, h of the 1920 by 1080 screen, at half size. veil is the milk in the glass.
    static Bitmap pane(Scene s, float l, float t, float w, float h, float radius, int veil) {
        int pw = Math.max(1, Math.round(w / 2)), ph = Math.max(1, Math.round(h / 2));
        int[] out = new int[pw * ph];
        float rim = Math.min(40, h * .36f), va = (veil >>> 24) / 255f, hw = w / 2, hh = h / 2;
        int vr = veil >> 16 & 255, vg = veil >> 8 & 255, vb = veil & 255;
        for (int y = 0; y < ph; y++) for (int x = 0; x < pw; x++) {
            float cx = (x + .5f) * 2 - hw, cy = (y + .5f) * 2 - hh; // from the middle of the pane
            float qx = Math.abs(cx) - hw + radius, qy = Math.abs(cy) - hh + radius, nx = 0, ny = 0, in;
            if (qx > 0 && qy > 0) { // a corner
                float d = (float) Math.sqrt(qx * qx + qy * qy);
                in = radius - d;
                nx = qx / d;
                ny = qy / d;
            } else if (qx > qy) {
                in = radius - qx;
                nx = 1;
            } else {
                in = radius - qy;
                ny = 1;
            }
            if (cx < 0) nx = -nx;
            if (cy < 0) ny = -ny;
            float k = Math.max(0, Math.min(1, 1 - in / rim)), bend = k * k * k * 74;
            float sx = l + hw + cx, sy = t + hh + cy;
            int r, g, b;
            if (bend < .5f) {
                int p = at(s.px, sx, sy);
                r = p >> 16 & 255;
                g = p >> 8 & 255;
                b = p & 255;
            } else {
                r = at(s.px, sx - nx * bend * .86f, sy - ny * bend * .86f) >> 16 & 255;
                g = at(s.px, sx - nx * bend, sy - ny * bend) >> 8 & 255;
                b = at(s.px, sx - nx * bend * 1.14f, sy - ny * bend * 1.14f) & 255;
            }
            int grey = (r * 3 + g * 6 + b) / 10; // livelier than the photo, then the milk
            float lit = k * k * Math.abs(nx * .5f + ny * .86f) * .42f; // the thick edge catches the light, above and below
            out[y * pw + x] = 0xff000000 | mix(r, grey, vr, va, lit) << 16 | mix(g, grey, vg, va, lit) << 8 | mix(b, grey, vb, va, lit);
        }
        return Bitmap.createBitmap(out, pw, ph, Bitmap.Config.ARGB_8888);
    }

    private static int mix(int c, int grey, int veil, float va, float lit) {
        float v = Math.max(0, Math.min(255, grey + (c - grey) * 1.35f));
        v += (veil - v) * va;
        return (int) (v + (255 - v) * lit);
    }

    // The colour at a place on the 1920 by 1080 screen, between the pixels around it. Outside it, the edge repeats.
    private static int at(int[] px, float x, float y) {
        x = Math.max(0, Math.min(W - 1.001f, x / K - .5f));
        y = Math.max(0, Math.min(H - 1.001f, y / K - .5f));
        int x0 = (int) x, y0 = (int) y, i = y0 * W + x0;
        int fx = (int) ((x - x0) * 256), fy = (int) ((y - y0) * 256);
        return lerp(lerp(px[i], px[i + 1], fx), lerp(px[i + W], px[i + W + 1], fx), fy);
    }

    private static int lerp(int a, int b, int f) {
        int rb = ((a & 0xff00ff) * (256 - f) + (b & 0xff00ff) * f) >>> 8 & 0xff00ff;
        int g = ((a & 0xff00) * (256 - f) + (b & 0xff00) * f) >>> 8 & 0xff00;
        return rb | g;
    }
}
