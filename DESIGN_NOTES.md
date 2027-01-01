# White and gold

The home screen and every menu, redrawn from nothing on 2027-01-01. Apple's Liquid Glass in Georgia Tech's white and gold. The games and Party Mode keep their printed look (`Chrome`).

- **Two screens.** At rest the home screen shows the wallpaper, the logo, the name, the date, the clock, the greeting and an arrow pointing down, and nothing to choose. Down opens the apps on a page of gold silk: the top row, then every other app by name, with the round buttons top right. Back, or Up from those buttons, goes back to the clock.
- **Two layers.** Glass is for what floats: the top row and the round buttons over the apps, and the name and the date over the photo, because they have to read on any of them.
- **Gold means focus.** Surfaces are white and text is navy ink. The one thing filled with gold is where the remote is (`Glass.platter`). On the gold page it is the other way round: clear glass, and solid white where the remote is.
- **The glass** (`Liquid.java`). Android 11 cannot blur a view, but the wallpaper does not move. Each pane is worked out once from it: out of focus, bent at the rim, the colours parting slightly where it bends most. It is redone when the wallpaper, its size or the setting changes, and costs one bitmap per frame.
- **Any wallpaper.** If the photo is dark where the clock sits, the text on it turns white and the glass turns smoky. The menus stay white over any photo.
- **App icons** are in their own colours. The setting for one colour is still there.
- **Artwork.** `tools/whitegold.py` draws the silk wallpaper, the gold page and the glass logo.
- **Intro.** `IntroActivity` and `private/intro.mp4` are as they were. The build now says so if the video is missing.

| Use | Color |
| --- | --- |
| Text | #0A1F33 |
| Gold text on white | #695518 |
| Focus, top to bottom | #F2E2B4 to #CFB062 |

Seen on a simulated Android 11 TV (Robolectric), not on the Xiaomi yet: frame rate, shadows and overscan still need a look there.

What follows is the history of the earlier looks.

# North Avenue

The home screen pairs custom block lettering with a chapter pennant. The bottom ticks borrow from a football field. Brand.java draws the artwork directly in Canvas and holds the palette.

| Use | Color |
| --- | --- |
| NAVY (now the deep purple band) and GOLD | #3B1853 and #E0B034, recolored on 2026-12-12 to lean Lambda Chi purple, green and gold |
| PAPER and INK | #FFF8E5 and #051F37 |
| PURPLE, GREEN and YELLOW | #532268, #007448 and #FFCB50 |
| PANEL and SELECTED | #103953 and #174A6B |

Georgia Tech uses original cut corner letterforms. Android serif bold sets the Greek letters, system condensed bold sets the clock and page titles, and bundled Inter Medium and SemiBold handle controls and captions. No font was added.

The lettering stands in for optional official artwork. See app/assets/brand/README.md for PNG names and sizes. No official marks are bundled.

Fresh installs start on North Avenue with the date enabled. Existing wallpaper choices are respected. Under Settings > Background > Wallpaper source, choose North Avenue to keep the pennant or Built-in photos for the original glass look. All lets the picture button cycle through both.

Checked on emulator-5554 with sh dev.sh and D-pad input. The plain Java tests passed. No physical Fire TV, memory profiling, official PNG substitution, folder changes, service takeover, update installation or crash recovery tests were performed.
