<div align="center">

<img src="docs/icon.svg" width="128" alt="FireFrame">

# GT TV

### A Georgia Tech home screen for Android TV, Google TV and Fire TV.

Your apps, a Georgia Tech home screen, a clock and optional wallpapers, intro and screensaver videos.
This repository customizes FireFrame; its Android package remains `com.fireframe.home`.

<img src="docs/home.jpg" alt="GT TV home screen with the Georgia Tech theme" width="100%">

</div>

| Amazon's home screen (example) | GT TV |
| --- | --- |
| ![Stock Fire TV home screen with a sports betting ad and autoplaying trailers](docs/before.jpg) | ![FireFrame home screen with a glass dock of apps](docs/home.jpg) |

The stock Fire TV image above is an example from upstream FireFrame, not a Xiaomi TV screenshot. The app screenshot beside it and the screenshots below also show the inherited launcher layout, not captures of the current Georgia Tech artwork.

**Device report:** the repository owner reports this build installed on a Xiaomi `MiTV-MOOR2` running Android TV 11. The exact firmware and a full feature-by-feature test record have not been added yet. Other Xiaomi models and firmware versions may behave differently.

## What you get

- **A Georgia Tech home screen by default.** The home screen uses GT colours and branding, with Tech Tower and Ramblin' Reck artwork, plus the app dock and wallpaper choices.
- **The Home button opens GT TV** when Android TV has it selected as the home app. The install script sets the preferred home app and saves the previous one for undo.
- **GT intro and screensaver videos.** The optional intro video is local/private and is not included in Git. Personal screensaver videos can be supplied from a folder or USB; see `./fireframe.sh videos`.
- **An app drawer** with everything installed, and a row of recently used apps. Hold OK on any app to put it on the dock, put it in a folder, hide it or uninstall it.
- **Folders** on the dock, with their own names. See [Folders](#folders).
- **Move mode.** Hold OK on a dock app: it lifts, the others wiggle, and Left and Right move it. See [Moving apps on the dock](#moving-apps-on-the-dock).
- **Settings on the TV.** Clock style and size, date, weather, dock size and style, a dynamic dock that's only as wide as its apps, white or colour icons, Down to open all apps, labels, glass darkness, and English or German. All off or automatic until you change them. See [Settings](#settings).
- **A setup guide** on the TV on a fresh install, and `./fireframe.sh setup` on your computer. Amazon package groups are offered only on Fire OS; Android TV setups skip them.
- **Wallpapers.** Five public domain NASA photos of Earth at night, your own photo, a folder of photos as a slideshow, or the Wikimedia or NASA picture of the day. Wallpapers fade into each other.
- **Night mode.** A warm dark veil, on with the moon button or on a schedule, optionally over other apps too (Beta).
- **Quick menu (Beta, Fire TV).** On Fire OS, a long press on Home can show FireFrame's version of Amazon's menu. It does not replace Android TV's system Home menu.
- **Crash guard.** If FireFrame crashes three times in five minutes, it steps aside for an hour so you are never stuck.
- **A Fire TV-only debloat script** for Amazon package names. It refuses to run on Android TV or Google TV; this is not a Xiaomi debloat list.
- **Updates itself** from this repo's releases. One OK on the remote, no computer needed.
- **Small and fast.** A compact app written in plain Java without third-party runtime libraries.

- **Server features, off by default.** The Movies screen with its download card and the Tailscale VPN button need a home server, so they are switches in Settings > Server features. See [docs/server-features.md](docs/server-features.md).

## Screenshots

All taken on a Fire TV Stick HD.

| App drawer | Moving an app on the dock |
| --- | --- |
| ![FireFrame app drawer listing every installed Fire TV app](docs/drawer.jpg) | ![FireFrame dock menu with Move left, Move right and Remove from Home](docs/menu.jpg) |

The built-in wallpapers, all public domain photos from NASA:

![Four FireFrame wallpapers: city lights from the ISS, Earthrise from Apollo 17, an aurora over the South Pacific, and sunrise over Earth](docs/wallpapers.jpg)

## Results on a Fire TV Stick HD (upstream FireFrame measurement)

Measured on a Fire TV Stick HD (AFTSS), Fire OS 7.7.1.4, which has 900 MB of usable memory.

| | Before | After |
| --- | --- | --- |
| Free memory, idle on the home screen | 222 MB | 284 MB, with YouTube playing |
| Amazon's home screen in memory | 140 MB | 34 MB, sitting in the background |
| Prime Video in memory, never opened | 192 MB | off |
| Alexa in memory | 95 MB | off (optional) |
| Apps Amazon wakes up in the background | Tubi, Fubo, Netflix | none |
| Ads on the home screen | sports betting, trailers | none |

## Compatibility

| Device | Status |
| --- | --- | --- |
| Xiaomi MiTV-MOOR2 | Android TV 11 | Reported installed by the repository owner. Exact firmware and tested features are not recorded here yet. |
| Android TV, Google TV and Chromecast with Google TV | Android | Runs as a regular launcher. Select it as the default home app. Behaviour depends on device and firmware. |
| Fire TV Stick HD, Lite, 3rd gen, 4K (1st gen), 4K Max (1st gen), Cube | Fire OS 7 | Upstream FireFrame testing: Fire TV Stick HD, Fire OS 7.7.1.4; reports on other devices in the README history. |
| Fire TV Stick 4K (1st gen) and some older devices | Fire OS 6 | Upstream testing reported, with the Home overlay differences described below. |
| Fire TV Stick 4K (2nd gen), 4K Max (2nd gen), 4K Plus (2025), newer Cubes | Fire OS 8 / Android 11 | Upstream testing on Fire TV Stick 4K Plus 2025, AFTMA08C15, Fire OS 8.1.5.8 and 8.1.8.6. This is separate from Xiaomi Android TV 11. |
| Fire TV Stick 4K Select and other Vega OS devices | Vega OS | No. Vega OS does not install Android apps. |

For Xiaomi, check the exact model and build under **Settings > Device Preferences > About**. A model name alone does not establish compatibility with every firmware revision.

## Install on Android TV / Google TV

This is the relevant path for the Xiaomi MiTV-MOOR2. The TV and computer must be on the same local network.

**1. Enable developer options and ADB over the network.** On Xiaomi Android TV, open **Settings > Device Preferences > About**, highlight the build and press OK seven times. Open **Developer options** and enable the setting that exposes ADB on the network (often called **Network debugging** or **ADB debugging**). The script connects to the TV's IP on port 5555. Find the IP address under Network/About.

**2. Build and install from this repository.** Requirements: `adb`, Java 17 and Android SDK platform/build tools 34. On macOS:

```sh
brew install --cask android-platform-tools android-commandlinetools
brew install openjdk@17
sdkmanager "platforms;android-34" "build-tools;34.0.0"
git clone https://github.com/yagomoren05/gt_tv.git
cd gt_tv
./fireframe.sh install <tv-ip>
```

Accept the TV's ADB prompt. If Android asks which home app to use, choose **FireFrame** (this repo's GT TV build) and select **Always**. `install` changes the preferred home app but does not disable or remove Xiaomi's stock launcher.

**Keep the original signing key.** `key.jks` is ignored by Git and must stay private. Android accepts an in-place update only when it is signed with the same key as the installed app. When building from a fresh clone, copy the existing key into the repository first; otherwise installation may fail with a signature mismatch. Never commit or share the key.

## Guided setup

```sh
./fireframe.sh setup 192.168.1.50
```

The computer guide sets launcher preferences. On Fire OS it also offers Amazon package groups; on Android TV/Google TV it skips that section. Press Enter to leave a choice unchanged. The on-TV guide appears after a fresh install and is available under **Settings > Setup guide**.

## Build manually

You need `adb` and, to build it yourself, Java 17 and the Android SDK. On a Mac:

```sh
brew install --cask android-platform-tools android-commandlinetools
brew install openjdk@17
sdkmanager "platforms;android-34" "build-tools;34.0.0"
```

On Linux, install a JDK 17 and the SDK with `sdkmanager`, then set `ANDROID_HOME`. `build.sh` also looks in `~/Android/Sdk` and `~/jdk/jdk-17*`.

Then, from this repository:

```sh
git clone https://github.com/yagomoren05/gt_tv.git
cd gt_tv
./fireframe.sh install 192.168.1.50        # your TV's IP address
```

The first time, the TV asks to allow debugging from your computer. Pick "Always allow" and press OK. Keep the existing signing key when updating an existing install.

Prefer not to build? Download an APK from [this repository's Releases](https://github.com/yagomoren05/gt_tv/releases/latest), copy it to `out/fireframe.apk` in your clone, and run `./fireframe.sh install <ip>`. It must have the same signing key as the app already on the TV.

## Debloat (Fire TV only)

```sh
./fireframe.sh debloat 192.168.1.50 --dry-run          # see what would change
./fireframe.sh debloat 192.168.1.50                    # ads, tracking and junk
./fireframe.sh debloat 192.168.1.50 --also alexa,primevideo,livetv
./fireframe.sh debloat 192.168.1.50 --all              # every group
./fireframe.sh debloat 192.168.1.50 --list             # what's on and off right now
```

**This feature is only for Amazon Fire TV. Do not use the package list for Xiaomi or other Android TV devices.** `fireframe.sh debloat` refuses to run unless the connected system identifies itself as Fire OS. `debloat.txt` lists Amazon package names, not Xiaomi packages. On Fire OS, apps are disabled rather than deleted and `undo` can re-enable them. Fire OS may refuse some packages. The measurements below are Fire TV results and do not predict Xiaomi performance; see [docs/measurements](docs/measurements/README.md).

| Group | What turns off | What you lose |
| --- | --- | --- |
| `safe` (always) | ads, automatic content recognition, recommendations, shopping, News, telemetry, demo mode, tutorials, Amazon Kids, Luna, Wi-Fi password sync, coral reef and jellyfish screensaver apps that ship a proxy SDK | nothing you'd use |
| `alexa` | Alexa and its media, calling, smart home and multi-room audio services | voice search on the mic button. Other users report an "Unable to detect your remote" message and the package switching itself on again on some devices; not tested here (the group was switched on briefly in a measurement, not used day to day) |
| `primevideo` | Prime Video | Prime Video |
| `youtube` | Amazon's YouTube app (about 87 MB in memory) | YouTube on this TV, and casting to it from the YouTube phone app |
| `livetv` | Amazon's Live TV guide | the guide. Channel apps like Tubi and Fubo still work on their own. |
| `amazonapps` | Amazon Music, Amazon Photos, Silk Browser, IMDb TV | those apps |
| `telemetry` | more analytics and tracking: event pipelines, usage statistics, advertising ID, surveys, promotions | nothing you'd use. Goes deeper than `safe`, so Fire OS may refuse some, and they are skipped |
| `screensaver` | Amazon's screensaver and Ambient-TV, which fetch pictures from Amazon on an idle stick | Amazon's screensaver. The TV goes dark or to sleep instead |
| `casting` | Fire TV's screen mirroring and Amazon's cast receiver | mirroring a phone or PC. Casting from the Netflix and YouTube apps keeps working. |
| `updates` | Amazon's forced updater | forced updates. Regular updates are protected and stay on. |

Fire OS protects some packages, like crash reporting and the main metrics service. The script says "Fire OS refused" for those and moves on. Restart the TV afterwards to free the memory.

## How the Home button works

On Android TV and Google TV, the app declares the standard Android `HOME` activity. The install script saves the current home activity and asks Android to make this app the preferred home. It leaves the stock launcher installed and enabled. `./fireframe.sh undo <tv-ip>` restores the saved home activity.

On Fire OS, the vendor does not honour the normal default-home setting, so FireFrame uses the overlay approach below. This Fire TV behaviour is separate from the Android TV path.

Fire OS won't let you change the home screen, and it refuses to disable, uninstall, hide or suspend Amazon's launcher without root. I tried all four.

So FireFrame works around it. A small accessibility service keeps a hidden, ready-to-show copy of the home screen in an overlay window. It covers Amazon's launcher the instant that launcher starts to open, before it paints. Two signals trigger it: Amazon's own launcher sends an unguarded `com.amazon.tv.launcher.HOME_PRESSED` broadcast that FireFrame listens for, which lands about half a second sooner than the accessibility window event that acts as the backup. Behind the overlay, FireFrame opens as a normal app, which Fire OS holds back for 5 seconds after Home, and once it has drawn its first frame the overlay steps aside. It's the same screen, so you can't see the handoff.

If you pick an app in those 5 seconds, FireFrame can't start it directly (Fire OS holds it), so it presses that app's tile on Amazon's launcher behind the overlay instead. Amazon's own launches aren't held, so the app opens right away. At boot, FireFrame opens itself as soon as the TV has started.

This reliably keeps Amazon's home screen off the screen in testing, but it's a reaction, not a block: on a slow frame you might catch a flicker. The only way to remove Amazon's launcher outright is root, which this project does not do.

### On Fire OS 6

Fire OS 6 never starts a third-party accessibility service, and keeps Home's broadcasts to Amazon's own apps. So there FireFrame watches the system log instead (`fireframe.sh install` grants it `READ_LOGS` and the overlay permission): Amazon's launcher coming to the front, and the new intent it gets on every Home press. It covers it with the same overlay and opens FireFrame behind it.

Two differences from Fire OS 7:
- An app picked on the overlay in the 5 seconds after Home opens when those 5 seconds are up, since pressing Amazon's tiles needs the accessibility service.
- Back on Amazon's home screen brings FireFrame back. Many TV remotes, which reach the stick over HDMI-CEC, keep Home for the TV and never pass it on, so Back is the way out of Amazon's home screen there.

Amazon's launcher still runs in the background, using about 35 MB instead of 140 MB. To get to it, open Settings on FireFrame's top right and pick "Amazon home screen".

## Quick menu (Beta, Fire TV)

Off by default: turn it on in the settings. Amazon's own menu then stays as it is.

A long press on the Home button opens Amazon's menu with profiles, apps, sleep, display mirroring and settings. FireFrame spots it opening and puts its own version in front: the wallpaper dimmed, the clock, the date and the weather top left, and the five choices on a glass dock. Back closes it and Amazon's menu under it.

Each choice does what Amazon's does: **Profiles** presses Amazon's profile tile (Amazon only lets its own apps open the picker), **Apps** opens FireFrame's app drawer, **Sleep** puts the TV in standby, **Mirror display** opens the mirroring screen and **Settings** opens Amazon's settings. Sleep needs Android 9 or newer, so Fire OS 6 doesn't show it, and on Fire OS 6 Amazon's own menu stays, as FireFrame has no accessibility service there. Amazon's menu can flash for a moment before FireFrame's covers it. Turn it off in the settings if you prefer Amazon's. Nothing is stored or sent.

## Folders

Hold OK on a dock app (or press Menu), press Up, and pick **Create folder**: a folder with that app takes its place on the dock. In the app drawer, the same menu entry puts the app in a new folder on the dock. OK on a folder opens it. To put more apps in, use the **+** at the end of the open folder. In the dock's move mode (below), the Menu key makes a folder with the app you just moved past, or puts the app in the folder it is next to. Hold OK on an app inside a folder to take it out again. A folder with no apps left goes away by itself. Renaming needs the keyboard, so open FireFrame from the app list rather than straight after Home.

**Hide app** in an app's menu (drawer, folder or dock) removes it from FireFrame's lists without touching the system, which is useful for Amazon apps that can't be uninstalled. To really switch them off, use `./fireframe.sh debloat`. **Dock and apps > Hidden apps** lists the hidden ones, and OK on one shows it again in its old place.

## Moving apps on the dock

Hold OK on a dock app. It lifts, the other tiles wiggle, and two pulsing arrows show it can move. **Left** and **Right** move it, **OK** puts it down, **Back** puts it back where it was. **Up** and **Down** reach a small menu above it (remove it from the dock, make a folder), and **Menu** makes a folder with the app you just passed. Pressing the Menu key on a dock app does the same as holding OK.

## Settings

Settings at the top right, then **FireFrame settings**. Press OK on a row to go to its next value.

| Setting | Choices |
| --- | --- |
| Language | Auto (follows the TV), English, Deutsch |
| Clock | Auto (follows the TV), 12-hour, 24-hour |
| Clock size | Small, Normal (default), Large |
| Date | Off, On. Shows e.g. "Mon, 23 Nov" under the clock |
| Weather > Weather | Off, On. Shows e.g. "Cloudy 12°C" next to the date |
| Weather > Weather city | Type a city. Needs FireFrame opened from the app list, since the overlay after Home can't show the keyboard. Or from the computer: `./fireframe.sh weather <ip> "Berlin"` |
| Weather > Temperature | Auto (°F in the US), °C, °F |
| Background > Wallpaper source | Georgia Tech (default), All, Built-in, My photos, Wikimedia daily, NASA daily. The daily pictures download one new picture a day |
| Background > Slideshow | Off, 1 min, 5 min, 15 min, 1 hour. Cycles through the pictures of the chosen source |
| Night mode > Night mode | Off (default), Manual, Schedule. Not Off adds a moon button to the top row; Manual: the moon turns it on and off, Schedule: on between the hours below |
| Night mode > Night strength | Light, Medium (default), Strong |
| Night mode > Night from / until | 20:00 to 23:00 (default 22:00), 5:00 to 8:00 (default 6:00) |
| Night mode > Also in other apps (Beta) | Off, On. On: dims everything with a window above all apps while it is night. Off by default because it uses extra resources; may not dim protected video on every device. |
| Dock and apps > Dock size | Normal, Compact. Compact tiles are smaller, so more fit on the dock |
| Dock and apps > Dynamic dock | Off, On. On: the dock is centred and only as wide as its apps, so one app gives a one-tile dock. It changes size like a drop of liquid |
| Dock and apps > Dock style | Glass bar (default), Separate tiles. Separate tiles: no glass bar, the tiles sit a little lower with a gap between them, and only whole tiles are in view (five, or six when compact). The dock scrolls one tile at a time, and arrows at the screen edges show that more apps are off to that side. Dynamic dock has no effect here |
| Dock and apps > App icons | White (default), In colour. In colour: every app shows its own icon in colour instead of the white logo or grey icon, on the dock, in folders and in the app drawer |
| Dock and apps > Down opens all apps | Off (default), On. On: Down on a dock tile opens the app drawer, like the grid button at the top |
| Dock and apps > Labels | Always (default), Only when selected, Never. The name under each dock app |
| Dock and apps > App names in the drawer | On (default), Off |
| Dock and apps > Glass | Light, Normal, Dark. How dark the dock is |
| Dock and apps > Recently used apps | On (default), Off. A row of the last apps at the top of the app drawer |
| Dock and apps > Hidden apps | The number of apps hidden from FireFrame (see Folders). OK opens them, and OK on one shows it again |
| Block Amazon home screen (Fire OS) | On, Off. This setting controls the Fire TV overlay only; it has no role in Android TV's standard home-app selection. |
| Updates > | Check for updates (checks right away; the row shows the result). Automatic update check (On = once a day, Off = never). Install update (appears when a newer release is known; Android asks for one OK on the TV) |
| Quick menu (Beta) | Off, On. On: a long press on Home shows FireFrame's own menu instead of Amazon's (see below). Off by default |
| Setup guide | Opens the setup guide again (see Guided setup) |

Weather comes from [Open-Meteo](https://open-meteo.com), a free service with no account. It is off until you turn it on and pick a city. Then the TV sends that city's coordinates to Open-Meteo about every 30 minutes, and Open-Meteo sees the TV's IP address as it would for any request. The only other network use is the daily update check on GitHub, and the Wikimedia or NASA picture of the day if you choose it as the wallpaper source (about one request a day, up to 12 MB; they see the TV's IP address too).

**Crash guard.** If FireFrame crashes three times within five minutes, it pauses itself for an hour: it stops covering Amazon's home screen and the quick menu, with a one-time message on the TV, so you are never stuck. Opening FireFrame from the app list resumes it at once.

**Uninstall.** An app's menu (long OK in the drawer or on the dock) has **Uninstall** for apps you installed yourself; Android shows its usual confirmation. System apps can't be uninstalled, so use **Hide app** for those.

## Your own wallpaper

```sh
./fireframe.sh wallpaper 192.168.1.50 ~/Pictures/beach.jpg
```

The photo is resized to 1080p and becomes the wallpaper. The picture button on FireFrame cycles through it and the built-in ones.

## Personal screensaver videos

The optional Georgia Tech intro uses `app/assets/private/intro.mp4` when present; this local file is intentionally ignored by Git. To set screensaver videos from a folder, use `./fireframe.sh videos <tv-ip> <folder>`. To play videos from a USB drive without copying them to the TV, put them in a top-level folder named `GT salvapantallas` and run `./fireframe.sh videos <tv-ip> usb`. Restore the TV's previous screensaver with `./fireframe.sh videos <tv-ip> --clear`.

For a slideshow, give it a folder. Photos are resized, copied to the TV and added to the wallpapers, and a slideshow is set with the minutes between photos:

```sh
./fireframe.sh wallpaper 192.168.1.50 ~/Pictures/holiday/ --slideshow 15
```

Sending a folder replaces the photos sent before. USB sticks aren't read directly: Android 11 and newer, which includes Fire OS 8, doesn't let apps browse them.

## Updating

The app checks this repo for a new release once a day. When there is one, it tells you on the home screen, and **Update to FireFrame x.y.z** shows up in Settings at the top right. Pick it, then choose Install when Android asks. The launcher may briefly close while Android replaces the app, then returns with your settings intact.

Android may ask you to confirm an update installed outside the store. On Android 11, expect to approve it on the TV.

Settings > Updates > "Check for updates" checks right away, and Settings > Updates > "Automatic update check" (on or off) controls the daily check.

**Forks.** The updater follows the releases of the repo named in `app/res/values/config.xml` (`update_repo`). A fork that publishes its own releases changes it to its own `owner/name`. Releases must be signed with the same `key.jks` as the build on the TV, or Android refuses the update, so keep that file safe and never commit it.

On FireFrame 1.0.0 or 1.0.1, which came before the updater, update by hand once:

```sh
git pull
./fireframe.sh install 192.168.1.50
```

## Undo

```sh
./fireframe.sh undo 192.168.1.50               # restore the previous home app and re-enable recorded packages
./fireframe.sh undo 192.168.1.50 --uninstall   # and remove the app
./fireframe.sh memory 192.168.1.50              # free memory right now
```

The list of what was turned off is saved on the TV as well as in this folder, so undo works from any computer. On Android TV, undo restores the previous home app; on Fire OS it restores Amazon's home screen. When you're done, turn ADB debugging off in Developer Options.

## Using it

| Remote | Does |
| --- | --- |
| Left, Right | move along the dock |
| Up | reach the wallpaper, apps and settings buttons |
| OK | open an app |
| Hold OK, or press Menu (☰) | move an app, take it off the dock, or add one from the app drawer |
| Back | close a menu or the app drawer |

## FAQ

**Can I change the Fire TV launcher without root?**
Not officially. Since 2023 Fire OS ignores the default home setting and blocks disabling Amazon's launcher. FireFrame gets the same result with an accessibility overlay, explained above.

**How do I remove ads from the Fire TV home screen?**
Replace the home screen. Ads live in Amazon's launcher, so with FireFrame in front you don't see them. `./fireframe.sh debloat` also turns off the ad services themselves.

**Why is my Fire TV Stick so slow?**
Memory. A Fire TV Stick HD has under 1 GB, and out of the box Amazon keeps Prime Video, Alexa, a recommendation service and a content tracker loaded, and wakes streaming apps in the background for the Live tab. On the test stick that took free memory down to about 220 MB.

**What does installation change on Android TV?**
It installs the launcher app and changes Android's preferred home app. The Xiaomi launcher remains installed and enabled. `./fireframe.sh undo <tv-ip>` restores the previous home app. The Amazon debloat commands are blocked on Android TV.

**Does voice search still work?**
Yes, unless you turn off the `alexa` group.

**Could a TV update affect Home?**
It could. If Home stops opening the launcher after a system update, check the selected default home app and then reinstall using the existing signing key. Include the TV model and full firmware in a report.

## Inside

| File | What it is |
| --- | --- |
| `app/src/.../HomeScreen.java` | the home screen and Georgia Tech theme, in plain Java |
| `app/src/.../Brand.java` | the Georgia Tech card artwork and layout |
| `app/src/.../HomeService.java` | the Home button: overlay plus redirect |
| `app/src/.../MainActivity.java` | FireFrame as an app, and the boot receiver |
| `app/src/.../Updater.java` | checks GitHub releases and installs updates |
| `app/src/.../Weather.java`, `L.java` | the weather, and the English and German texts |
| `test.sh` | checks the plain Java parts (version compare, weather codes, translations) with just a JDK |
| `build.sh` | builds the APK with the SDK's own tools, no Gradle, in about ten seconds |
| `fireframe.sh` | guided setup, install, debloat, wallpaper, weather, memory and undo |
| `debloat.txt` | every package the debloat can turn off, with notes |

## Credits

GT TV is based on [FireFrame](https://github.com/dyascj/FireFrame). FireFrame borrows ideas from two projects. [CleanFrame](https://github.com/nthnclrk/CleanFrame) by @nthnclrk did the look, a photo with a glass dock, for Samsung's The Frame. [TV Detox](https://github.com/Ansub/tv-detox) by @Ansub did an agent-run cleanup for Android TV, and the build script follows its approach.

Fonts, icons, logos and photos keep their own licenses, listed in [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md). App logos are trademarks of their owners. GT TV isn't affiliated with Amazon or any streaming service.

MIT licensed. See [LICENSE](LICENSE). Georgia Tech names and marks belong to their owners; this project is unofficial and is not affiliated with or endorsed by Georgia Tech.
