#!/usr/bin/env python3
# Side view of a 1930 Ford Model A sport coupe in old gold, drawn for the launcher.
# Transparent PNG, 1000 x 760. Usage: wreck.py out.png [bg]
import sys, math
import cairocffi as cairo

W, H = 1000, 760
GOLD = (0xB3/255, 0xA3/255, 0x69/255)
GOLD_HI = (0xD9/255, 0xCB/255, 0x93/255)
GOLD_LO = (0x85/255, 0x74/255, 0x37/255)
INK = (0x0A/255, 0x1F/255, 0x33/255)
BLACK = (0.07, 0.07, 0.08)
WHITE = (1, 1, 1)
NAVY = (0, 0x30/255, 0x57/255)
CHROME = (0.82, 0.84, 0.86)

out = sys.argv[1]
s = cairo.ImageSurface(cairo.FORMAT_ARGB32, W, H)
c = cairo.Context(s)
if len(sys.argv) > 2:
    c.set_source_rgb(*[int(sys.argv[2][i:i+2], 16)/255 for i in (0, 2, 4)]); c.paint()

LW = 9  # ink outline

def fill_stroke(col, lw=LW):
    c.set_source_rgb(*col); c.fill_preserve()
    c.set_source_rgb(*INK); c.set_line_width(lw); c.set_line_join(cairo.LINE_JOIN_ROUND); c.stroke()

GROUND = 640
RW, FW = 240, 770  # rear and front wheel centres
R = 118

# shadow
c.save(); c.translate(W/2, GROUND + 18); c.scale(430, 22); c.arc(0, 0, 1, 0, 2*math.pi); c.restore()
c.set_source_rgba(0, 0, 0, .22); c.fill()

# body: trunk, cab, cowl and hood
body = [(110, 470), (112, 330), (160, 300), (300, 292)]
c.move_to(118, 478)
c.line_to(112, 330)
c.curve_to(118, 300, 140, 292, 175, 290)   # rear deck top
c.line_to(300, 288)
c.line_to(318, 150)                          # cab rear pillar
c.curve_to(322, 128, 335, 120, 360, 118)     # roof
c.line_to(560, 118)
c.curve_to(585, 120, 592, 135, 594, 150)
c.line_to(606, 288)                          # windshield post
c.line_to(640, 292)                          # cowl
c.line_to(860, 316)                          # hood top
c.curve_to(880, 318, 888, 330, 888, 350)
c.line_to(890, 478)                          # grille front
c.line_to(118, 478)
c.close_path()
fill_stroke(GOLD)

# roof and pillars in black, like the car's top
c.move_to(318, 150); c.curve_to(322, 128, 335, 120, 360, 118); c.line_to(560, 118)
c.curve_to(585, 120, 592, 135, 594, 150); c.line_to(596, 172); c.line_to(316, 172); c.close_path()
fill_stroke(BLACK, 6)

# windows
c.move_to(338, 190); c.line_to(442, 190); c.line_to(442, 272); c.line_to(328, 272); c.close_path()
fill_stroke((0.78, 0.86, 0.92), 7)
c.move_to(462, 190); c.line_to(578, 190); c.line_to(588, 272); c.line_to(462, 272); c.close_path()
fill_stroke((0.78, 0.86, 0.92), 7)

# door seam, handle, hood louvres and belt line
c.set_source_rgb(*INK); c.set_line_width(5)
c.move_to(452, 182); c.line_to(452, 474); c.stroke()
c.move_to(600, 300); c.line_to(600, 474); c.stroke()
c.set_line_width(6); c.move_to(470, 330); c.line_to(510, 330); c.stroke()
c.set_source_rgb(*GOLD_LO); c.set_line_width(7)
for x in range(680, 860, 26):
    c.move_to(x, 345); c.line_to(x, 440); c.stroke()
c.set_source_rgb(*WHITE); c.set_line_width(8)
c.move_to(130, 308); c.line_to(300, 304); c.line_to(640, 308); c.line_to(870, 332); c.stroke()
c.set_source_rgb(*GOLD_HI); c.set_line_width(6)
c.move_to(330, 140); c.line_to(560, 140)

# radiator shell and grille
c.move_to(862, 318); c.line_to(902, 322); c.curve_to(915, 324, 918, 336, 918, 350)
c.line_to(920, 482); c.line_to(888, 484); c.close_path(); fill_stroke(CHROME, 7)

# headlamp on its bar
c.set_source_rgb(*INK); c.set_line_width(8); c.move_to(860, 470); c.line_to(940, 430); c.stroke()
c.arc(950, 410, 34, 0, 2*math.pi); fill_stroke(CHROME, 7)
c.arc(956, 410, 20, 0, 2*math.pi); c.set_source_rgb(1, 0.97, 0.8); c.fill()

# bumpers
c.rectangle(925, 545, 30, 50); fill_stroke(CHROME, 6)
c.rectangle(45, 520, 34, 54); fill_stroke(CHROME, 6)

# spare wheel hint at the back and tail light
c.arc(96, 420, 20, 0, 2*math.pi); fill_stroke((0.75, 0.1, 0.1), 6)

def wheel(cx):
    cy = GROUND - R
    c.arc(cx, cy, R, 0, 2*math.pi); fill_stroke(BLACK, 8)
    c.arc(cx, cy, R*.78, 0, 2*math.pi); c.set_source_rgb(*WHITE); c.fill()     # whitewall
    c.arc(cx, cy, R*.62, 0, 2*math.pi); c.set_source_rgb(*GOLD); c.fill()      # gold rim
    c.set_source_rgb(*INK); c.set_line_width(4.5)
    for k in range(24):                                                       # wire spokes
        a = k * math.pi / 12
        c.move_to(cx + math.cos(a)*R*.16, cy + math.sin(a)*R*.16)
        c.line_to(cx + math.cos(a + .25)*R*.6, cy + math.sin(a + .25)*R*.6); c.stroke()
    c.arc(cx, cy, R*.62, 0, 2*math.pi); c.set_line_width(5); c.stroke()
    c.arc(cx, cy, R*.2, 0, 2*math.pi); fill_stroke(CHROME, 5)
    c.arc(cx, cy, R*.08, 0, 2*math.pi); c.set_source_rgb(*NAVY); c.fill()

wheel(RW); wheel(FW)

def fender(cx, front):
    cy = GROUND - R
    ro, ri = R + 26, R + 4
    c.new_sub_path()
    c.arc(cx, cy, ro, math.pi, 2*math.pi)
    if front:
        c.curve_to(cx + ro, cy + 10, cx + ro + 20, cy + 40, cx + ro + 26, cy + 58)
        c.line_to(cx + ri + 8, cy + 58)
    else:
        c.line_to(cx + ro, cy + 46); c.line_to(cx + ri, cy + 46)
    c.arc_negative(cx, cy, ri, 2*math.pi, math.pi)
    if front:
        c.line_to(cx - ro, cy + 36)
    else:
        c.line_to(cx - ri - 18, cy + 40); c.line_to(cx - ro - 14, cy + 40)
    c.close_path(); fill_stroke(BLACK, 7)

fender(RW, False); fender(FW, True)
c.rectangle(RW + R + 28, 472, FW - RW - 2*R - 56, 80); fill_stroke(GOLD, 7)
# running board between the fenders
c.rectangle(RW + R + 20, GROUND - R + 26, FW - RW - 2*R - 40, 22); fill_stroke(BLACK, 7)
s.write_to_png(out)
