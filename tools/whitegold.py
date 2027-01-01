#!/usr/bin/env python3
"""Draws the white and gold artwork of the home screen. Needs numpy, scipy and Pillow.

  python3 tools/whitegold.py
    app/assets/wallpapers/whitegold.jpg   folds of white silk with gold light in them
    app/assets/home/gold.jpg              the same silk all in gold, behind the apps
    app/assets/home/gt-glass.png          the GT logo as a piece of gold glass
"""
import numpy as np
from pathlib import Path
from PIL import Image
from scipy.ndimage import distance_transform_edt, gaussian_filter

OUT = Path(__file__).resolve().parent.parent / "app/assets"


def smooth(a, b, x):
    t = np.clip((x - a) / (b - a), 0, 1)
    return t * t * (3 - 2 * t)


def ramp(t, stops):
    xs = [s[0] for s in stops]
    return np.stack([np.interp(t, xs, [s[1][i] for s in stops]) for i in range(3)], -1)


def wallpaper(w=1920, h=1080, ss=2, gilded=False):
    W, H = w * ss, h * ss
    y, x = np.mgrid[0:H, 0:W].astype(np.float32)
    x = x / W * 1.78
    y = y / H
    img = ramp(np.clip(y * .75 + (1.78 - x) * .12, 0, 1), [(0, (253, 252, 249)), (.55, (249, 245, 236)), (1, (238, 226, 198))])
    if gilded:
        img = ramp(np.clip(y * .6 + x * .2, 0, 1), [(0, (247, 232, 192)), (.5, (232, 208, 148)), (1, (214, 184, 114))])
    glow = np.exp(-(((x - 1.35) / .62) ** 2 + ((y - .26) / .42) ** 2))
    img += glow[..., None] * np.array([2, -2, -16])
    # Sheets of silk, back to front. Each is a band under a slow curve, lit along its upper edge.
    sheets = [  # height at the left, rise to the right, wave, phase, depth of the shade, how gold
        (.50, -.20, .070, .3, .34, .10), (.62, -.27, .085, 1.5, .30, .42), (.71, -.20, .060, 2.7, .26, .16),
        (.79, -.25, .075, 3.7, .26, .78), (.90, -.22, .060, 5.0, .22, .30), (1.03, -.27, .070, 6.1, .24, 1.0)]
    for base, rise, amp, ph, depth, gold in sheets:
        u = x / 1.78
        edge = base + rise * u ** 1.6 + amp * np.sin(u * 4.3 + ph) + amp * .32 * np.sin(u * 9.1 + ph * 2.1)
        d = y - edge
        inside = smooth(-.0008, .0008, d)
        cast = np.exp(-np.clip(-d, 0, None) / .045) * (1 - inside) * .17  # the shadow it throws on the sheet behind
        img = img * (1 - cast[..., None] * np.array([.42, .58, 1.0]))
        fold = .5 + .5 * np.sin(d * 26 + u * 7.5 + ph * 3 + 1.6 * np.sin(u * 3.1 + ph))
        t = np.clip(d / depth, 0, 1)
        white = ramp(np.clip(t * .72 + fold * .16, 0, 1), [(0, (255, 254, 251)), (.45, (250, 245, 234)), (1, (233, 220, 190))])
        golden = ramp(np.clip(t * .8 + fold * .24, 0, 1), [(0, (250, 236, 200)), (.28, (229, 205, 146)), (.62, (203, 172, 102)), (1, (176, 143, 74))])
        if gilded:  # calmer and lighter, because a page of apps goes over it
            golden = ramp(np.clip(t * .8 + fold * .2, 0, 1), [(0, (249, 235, 198)), (.35, (236, 213, 156)), (1, (211, 179, 106))])
        k = (gold * smooth(.05, .9, u + .25 * np.sin(ph * 5)))[..., None]
        if gilded:
            k = np.ones_like(k)
        sheet = white * (1 - k) + golden * k
        rim = np.exp(-np.clip(d, 0, None) / .0035)[..., None] * (.35 + .65 * smooth(.1, .8, u))[..., None]
        sheet = sheet * (1 - rim * .75) + np.array([255, 250, 234]) * rim * .75
        line = np.exp(-((d - .0125) / .0016) ** 2)[..., None] * k * .55
        sheet = sheet * (1 - line) + np.array([168, 132, 62]) * line
        img = img * (1 - inside[..., None]) + sheet * inside[..., None]
    img = img.reshape(h, ss, w, ss, 3).mean((1, 3))
    img += np.random.default_rng(7).normal(0, .9, img.shape)  # no banding in the slow gradients
    return Image.fromarray(np.clip(img, 0, 255).astype(np.uint8))


def glass_logo(width=900, ss=2):
    src = Image.open(OUT / "brand/site/gt.png").convert("RGBA")
    W = width * ss
    H = round(W * src.height / src.width)
    pad = 60 * ss
    a = np.asarray(src.resize((W, H), Image.LANCZOS).split()[3], np.float32) / 255
    a = gaussian_filter(np.pad(a, pad), 3 * ss) > .5  # the source is small: round its edge off
    d = distance_transform_edt(a)
    R = 30 * ss  # how far in the edge is rounded
    t = np.clip(d / R, 0, 1)
    height = gaussian_filter(np.sqrt(1 - (1 - t) ** 2) * R, 2.2 * ss)
    gy, gx = np.gradient(height)
    n = np.stack([-gx, -gy, np.ones_like(gx) * .9], -1)
    n /= np.linalg.norm(n, axis=-1, keepdims=True)
    hh, ww = a.shape
    yy, xx = np.mgrid[0:hh, 0:ww].astype(np.float32)
    v = yy / hh + .25 * xx / ww
    base = ramp(np.clip(v / 1.25, 0, 1), [(0, (246, 228, 178)), (.45, (216, 186, 116)), (1, (178, 143, 72))])
    def light(l, p):
        l = np.array(l, float)
        l /= np.linalg.norm(l)
        return np.clip((n * l).sum(-1), 0, 1) ** p
    lit = light((-.55, -.75, .55), 7)
    back = light((.6, .78, .35), 7)
    slope = 1 - n[..., 2]
    rgb = base * (1 - .36 * slope[..., None])
    rgb += (255 - rgb) * (lit * .95)[..., None]
    rgb += (np.array([255, 240, 200]) - rgb) * (back * .75)[..., None]
    sheen = smooth(.46, .5, 1 - (yy / hh + .16 * np.sin(xx / ww * 3.2))) * .17  # the broad reflection across the top
    rgb += (255 - rgb) * sheen[..., None]
    edge = np.exp(-d / (1.6 * ss)) * a
    rgb += (255 - rgb) * (edge * .6)[..., None]
    alpha = np.clip(.74 + slope * .5 + lit * .5 + edge, 0, 1) * np.clip(gaussian_filter(a.astype(np.float32), .8 * ss), 0, 1)
    # A warm shadow, and light that came through the glass
    sh = gaussian_filter(np.roll(a.astype(np.float32), (20 * ss, 6 * ss), (0, 1)), 15 * ss) * .36
    sh_rgb = np.array([122, 92, 34.])
    oa = alpha + sh * (1 - alpha)
    out = (rgb * alpha[..., None] + sh_rgb * (sh * (1 - alpha))[..., None]) / np.maximum(oa, 1e-4)[..., None]
    im = np.dstack([np.clip(out, 0, 255), oa * 255]).astype(np.uint8)
    return Image.fromarray(im, "RGBA").resize((ww // ss, hh // ss), Image.LANCZOS)


if __name__ == "__main__":
    wallpaper().save(OUT / "wallpapers/whitegold.jpg", quality=93, subsampling=0)
    wallpaper(1280, 720, gilded=True).save(OUT / "home/gold.jpg", quality=93, subsampling=0)
    glass_logo().save(OUT / "home/gt-glass.png", optimize=True)
