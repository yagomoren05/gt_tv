#!/usr/bin/env python3
# Tech Tower (Lettie Pate Evans Administration Building, Georgia Tech) as a flat illustration.
# Red brick, white stone trim, slate roofs, and TECH in gold down the tower. Transparent PNG.
# Usage: techtower.py out.png [bg]
import sys, math
import cairocffi as cairo

W, H = 900, 820
S = cairo.ImageSurface(cairo.FORMAT_ARGB32, W, H)
c = cairo.Context(S)
if len(sys.argv) > 2:
    c.set_source_rgb(*[int(sys.argv[2][i:i+2], 16) / 255 for i in (0, 2, 4)]); c.paint()

def rgb(h): return tuple(int(h[i:i+2], 16) / 255 for i in (0, 2, 4))
BRICK, BRICK_D, BRICK_L = rgb("9a3b2b"), rgb("7a2c20"), rgb("b04a36")
STONE, STONE_D = rgb("efe8d8"), rgb("cfc5ad")
SLATE, SLATE_D = rgb("3d4650"), rgb("2a3138")
GLASS, GLASS_L = rgb("1d2b3a"), rgb("33475c")
GOLD, GOLD_D = rgb("eaaa00"), rgb("b3871a")
INK = rgb("0a1f33")

def rect(x0, y0, x1, y1, col, ink=None, lw=3):
    c.rectangle(x0, y0, x1 - x0, y1 - y0); c.set_source_rgb(*col)
    if ink: c.fill_preserve(); c.set_source_rgb(*ink); c.set_line_width(lw); c.stroke()
    else: c.fill()

def poly(pts, col, ink=INK, lw=3):
    c.move_to(*pts[0])
    for p in pts[1:]: c.line_to(*p)
    c.close_path(); c.set_source_rgb(*col); c.fill_preserve()
    if ink: c.set_source_rgb(*ink); c.set_line_width(lw); c.set_line_join(cairo.LINE_JOIN_ROUND); c.stroke()
    else: c.new_path()

def bricks(x0, y0, x1, y1):
    rect(x0, y0, x1, y1, BRICK)
    c.set_source_rgba(*BRICK_D, 0.35); c.set_line_width(1.2)
    y = y0 + 9
    k = 0
    while y < y1:
        c.move_to(x0, y); c.line_to(x1, y); c.stroke()
        off = 0 if k % 2 else 14
        x = x0 + off
        while x < x1:
            c.move_to(x, y - 9); c.line_to(x, y); c.stroke(); x += 28
        y += 9; k += 1

def arch_window(cx, top, w, h, frame=STONE):
    r = w / 2
    c.new_path(); c.move_to(cx - r - 5, top + h); c.line_to(cx - r - 5, top + r)
    c.arc(cx, top + r, r + 5, math.pi, 2 * math.pi); c.line_to(cx + r + 5, top + h); c.close_path()
    c.set_source_rgb(*frame); c.fill()
    c.new_path(); c.move_to(cx - r, top + h); c.line_to(cx - r, top + r)
    c.arc(cx, top + r, r, math.pi, 2 * math.pi); c.line_to(cx + r, top + h); c.close_path()
    g = cairo.LinearGradient(0, top, 0, top + h); g.add_color_stop_rgb(0, *GLASS_L); g.add_color_stop_rgb(1, *GLASS)
    c.set_source(g); c.fill()
    c.set_source_rgb(*frame); c.set_line_width(2.5)
    c.move_to(cx, top + 4); c.line_to(cx, top + h); c.stroke()
    c.move_to(cx - r, top + h * 0.55); c.line_to(cx + r, top + h * 0.55); c.stroke()
    rect(cx - r - 8, top + h, cx + r + 8, top + h + 7, frame)            # sill

GROUND = 790
TX0, TX1 = 375, 525                                                     # the tower
# ---- wings: four storeys each side, gable ends with slate roofs ----
for (x0, x1) in ((95, 377), (523, 805)):
    # roof
    poly([(x0 - 8, 470), (x0 + 30, 418), (x1 - 30, 418), (x1 + 8, 470)], SLATE)
    for dx in (0.3, 0.7):                                               # dormers
        dxp = x0 + (x1 - x0) * dx
        poly([(dxp - 22, 450), (dxp - 22, 428), (dxp, 404), (dxp + 22, 428), (dxp + 22, 450)], STONE, lw=2.5)
        rect(dxp - 11, 428, dxp + 11, 448, GLASS)
    bricks(x0, 470, x1, GROUND)
    rect(x0 - 6, 466, x1 + 6, 476, STONE)                               # cornice
    for yb in (560, 650, 735):
        rect(x0, yb, x1, yb + 5, STONE_D)                               # string courses
    n = 4
    for k in range(n):
        cx = x0 + (k + 0.5) * (x1 - x0) / n
        arch_window(cx, 492, 30, 58)
        arch_window(cx, 580, 30, 58)
        arch_window(cx, 668, 30, 54)
    c.rectangle(x0, 470, x1 - x0, GROUND - 470); c.set_source_rgb(*INK); c.set_line_width(3); c.stroke()

# ---- the tower ----
bricks(TX0, 250, TX1, GROUND)
for x in (TX0, TX1 - 14):                                               # stone quoins on the corners
    y = 250
    while y < GROUND:
        rect(x, y, x + 14, y + 14, STONE); y += 28
rect(TX0 - 8, 244, TX1 + 8, 256, STONE)                                 # band under the belfry
# entrance arch at the foot
c.new_path(); c.move_to(410, GROUND); c.line_to(410, 735); c.arc(450, 735, 40, math.pi, 2 * math.pi); c.line_to(490, GROUND)
c.close_path(); c.set_source_rgb(*STONE); c.fill()
c.new_path(); c.move_to(420, GROUND); c.line_to(420, 738); c.arc(450, 738, 30, math.pi, 2 * math.pi); c.line_to(480, GROUND)
c.close_path(); c.set_source_rgb(*GLASS); c.fill()
# TECH down the face, gold block letters with a dark outline
c.select_font_face("DejaVu Sans", cairo.FONT_SLANT_NORMAL, cairo.FONT_WEIGHT_BOLD)
c.set_font_size(78)
for k, ch in enumerate("TECH"):
    y = 340 + k * 92
    ext = c.text_extents(ch)
    x = 450 - ext[2] / 2 - ext[0]
    c.move_to(x + 4, y + 4); c.text_path(ch); c.set_source_rgba(0, 0, 0, 0.35); c.fill()
    c.move_to(x, y); c.text_path(ch)
    c.set_source_rgb(*GOLD); c.fill_preserve(); c.set_source_rgb(*GOLD_D); c.set_line_width(2.5); c.stroke()
c.rectangle(TX0, 250, TX1 - TX0, GROUND - 250); c.set_source_rgb(*INK); c.set_line_width(3); c.stroke()
# belfry: open arches in stone
rect(TX0 - 4, 168, TX1 + 4, 246, STONE, INK)
for cx in (408, 450, 492):
    c.new_path(); c.move_to(cx - 13, 238); c.line_to(cx - 13, 196); c.arc(cx, 196, 13, math.pi, 2 * math.pi); c.line_to(cx + 13, 238)
    c.close_path(); c.set_source_rgb(*GLASS); c.fill()
rect(TX0 - 12, 160, TX1 + 12, 172, STONE, INK, 2.5)                     # cornice
for x in (TX0 - 12, TX1 - 6):                                           # corner pinnacles
    rect(x, 128, x + 18, 160, STONE, INK, 2.5)
    poly([(x - 2, 128), (x + 9, 104), (x + 20, 128)], SLATE, lw=2.5)
# pyramid roof with a gold finial
poly([(TX0 - 2, 160), (450, 38), (TX1 + 2, 160)], SLATE)
poly([(450, 38), (TX1 + 2, 160), (480, 160)], SLATE_D, ink=None)
c.set_source_rgb(*INK); c.set_line_width(3); c.move_to(TX0 - 2, 160); c.line_to(450, 38); c.line_to(TX1 + 2, 160); c.stroke()
c.set_source_rgb(*GOLD); c.set_line_width(5); c.move_to(450, 40); c.line_to(450, 6); c.stroke()
c.arc(450, 22, 7, 0, 2 * math.pi); c.fill()
# ground line
rect(70, GROUND, 830, GROUND + 8, STONE_D)
S.write_to_png(sys.argv[1])
