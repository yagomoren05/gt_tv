package com.fireframe.home;

import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.Outline;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.Typeface;
import android.net.Uri;
import android.provider.Settings;
import android.text.TextUtils;
import android.util.DisplayMetrics;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.view.animation.DecelerateInterpolator;
import android.widget.FrameLayout;
import android.widget.GridLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.view.WindowManager;
import android.widget.Toast;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

// The whole home screen as one view. MainActivity shows it as an app; HomeService shows the same view
// as an overlay the instant Amazon's home screen opens, because Fire OS holds app launches back for
// 5 seconds after the Home button.
public class HomeScreen extends FrameLayout {
    // The dock when nothing is saved yet: these, in order, if installed, topped up to six with other apps.
    static final String[] DEFAULT_DOCK = {
        "com.netflix.ninja",
        "com.amazon.firetv.youtube", "com.google.android.youtube.tv",
        "com.disney.disneyplus",
        "com.hulu.plus", "com.hulu.livingroomplus",
        "com.crunchyroll.crunchyroid",
        "com.amazon.firebat", "com.amazon.amazonvideo.livingroom",
        "com.wbd.stream", "com.hbo.hbonow",
        "com.apple.atve.amazon.appletv", "com.apple.atve.androidtv.appletv",
        "com.cbs.ott", "com.plexapp.android", "com.spotify.tv.android",
    };

    // White logos in assets/logos. Apps without one show their own icon in grey.
    static final Map<String, String> LOGOS = new HashMap<>();
    static {
        String[][] m = {
            {"com.netflix.ninja", "netflix"},
            {"com.amazon.firebat", "primevideo"}, {"com.amazon.amazonvideo.livingroom", "primevideo"},
            {"com.amazon.firetv.youtube", "youtube"}, {"com.google.android.youtube.tv", "youtube"},
            {"com.amazon.firetv.youtube.tv", "youtube"}, {"com.google.android.youtube.tvunplugged", "youtube"},
            {"com.crunchyroll.crunchyroid", "crunchyroll"},
            {"com.wbd.stream", "max"}, {"com.hbo.hbonow", "hbo"},
            {"com.apple.atve.amazon.appletv", "appletv"}, {"com.apple.atve.androidtv.appletv", "appletv"},
            {"com.cbs.ott", "paramountplus"}, {"com.plexapp.android", "plex"},
            {"com.spotify.tv.android", "spotify"},
            {"tv.twitch.android.viewer", "twitch"}, {"tv.twitch.android.app", "twitch"},
            {"com.tubitv", "tubi"}, {"com.tubitv.ott", "tubi"},
            {"org.jellyfin.androidtv", "jellyfin"}, {"org.xbmc.kodi", "kodi"},
            {"com.zdf.android.mediathek", "zdf"},
            {"de.swr.ard.avp.mobile.android.amazon", "ard"},
        };
        for (String[] e : m) LOGOS.put(e[0], e[1]);
    }

    // Other home screens, and Fire OS internals that list themselves as apps, never show up.
    static final Set<String> HIDDEN = new HashSet<>(Arrays.asList(
        HomeService.AMAZON_HOME, "com.google.android.tvlauncher", "com.google.android.apps.tv.launcherx",
        "com.google.android.leanbacklauncher",
        "com.amazon.ftv.profilepicker", "com.amazon.ftv.screensaver", "com.amazon.ssm",
        "com.amazon.vizzini.ftvcds", "com.android.providers.downloads.ui"));

    static final int DOCK = 0, DRAWER = 1, FOLDER = 2, PICK = 3; // where an app's tile is shown: the top row, the list under it, a folder, or a page to choose apps
    static final String HIDDEN_TOKEN = "hidden"; // the grid of hidden apps; OK on one shows it again

    final DecelerateInterpolator ease = new DecelerateInterpolator(2f);
    final Map<String, Bitmap> logoCache = new HashMap<>();
    final List<ViewGroup> layers = new ArrayList<>();

    SharedPreferences prefs;
    PackageManager pm;
    int screenW, screenH;
    float s;
    FrameLayout root, base;
    ImageView wallView, wallFade; // wallFade fades the next photo in over wallView
    GlassView glass, topBar, namePane; // the panes of glass: the dock, under the round buttons, under the name
    LinearLayout hero; // the date, the clock and the greeting
    GlassView datePane; // the glass under the date
    // The home screen is two screens. At rest: the wallpaper, the logo, the name, the date and the clock. Down opens the
    // apps, a gold page with the top row of apps (the dock), the list of all the others under it, and the round buttons.
    FrameLayout apps;
    boolean appsOpen;
    private final android.graphics.Path arrow = new android.graphics.Path();
    private final Paint line = new Paint(Paint.ANTI_ALIAS_FLAG);
    { line.setStyle(Paint.Style.STROKE); line.setStrokeCap(Paint.Cap.ROUND); line.setStrokeJoin(Paint.Join.ROUND); }
    View rest; // has the focus while there is nothing to choose, so that the keys arrive
    MenuScroll listScroll;
    GridLayout list;
    int heldKey; // the key that just switched screens: while it is held it does nothing else
    TextView greeting, topName;
    LinearLayout dockRow;
    HorizontalScrollView dockScroller;
    TextView arrowLeft, arrowRight; // with separate tiles: more apps off to that side
    TextView caption, clock, dateLine;
    final SettingsPages settings = new SettingsPages(this);
    final Look look = new Look(this);
    final Wallpapers wall = new Wallpapers(this);
    final MoveMode move = new MoveMode(this);
    final QuickMenu hud = new QuickMenu(this);
    final Folders folders = new Folders(this);
    final Welcome welcome = new Welcome(this);
    final List<ObjectAnimator> wiggles = new ArrayList<>(); // tiles wiggling while their menu is open
    final List<View> wiggling = new ArrayList<>();
    TextView moveHint;

    // TextClock stops ticking in an overlay window, so the time is kept here: updated on the minute.
    // The same minute tick also keeps the date and weather, and moves the slideshow on.
    final Runnable tick = new Runnable() {
        @Override public void run() {
            String clockPref = prefs.getString("clock", "auto");
            boolean h24 = "24".equals(clockPref) || ("auto".equals(clockPref) && android.text.format.DateFormat.is24HourFormat(ctx));
            clock.setText(android.text.format.DateFormat.format(h24 ? "H:mm" : "h:mm", new java.util.Date()));
            wall.maybeSlide();
            look.applyNight();
            wall.fetchDaily();
            look.updateDateLine();
            look.updateGreeting();
            Weather.refresh(prefs, look::updateDateLine);
            removeCallbacks(this);
            postDelayed(this, 60000 - System.currentTimeMillis() % 60000);
        }
    };
    List<String> dock = new ArrayList<>();
    boolean appsChanged;
    static int dockVersion;
    static int lastDock; // the dock app last focused, in either copy
    int seenDockVersion = -1;
    int builtTileW; // the dock tile width the dock was last built with
    String builtLook; // the dock style and icons it was built with: changed in the other copy, it is built again
    boolean dockBuilt;
    ValueAnimator dockAnim;

    final BroadcastReceiver timeChanged = new BroadcastReceiver() {
        @Override public void onReceive(Context c, Intent i) { tick.run(); }
    };

    final BroadcastReceiver packagesChanged = new BroadcastReceiver() {
        @Override public void onReceive(Context c, Intent i) {
            appsChanged = true;
            if (hasWindowFocus() && layers.isEmpty() && move.moving == null) buildDock();
        }
    };

    final Ui ui;
    final Brand brand;
    final BuzzGag buzz;
    final DownloadBar downloads;
    boolean campus() { return brand != null && brand.getVisibility() == VISIBLE; }
    final Context ctx;

    HomeScreen(Context c) {
        super(c);
        ctx = c;
        prefs = ctx.getSharedPreferences("fireframe", Context.MODE_PRIVATE);
        L.lang = prefs.getString("lang", "auto");
        pm = ctx.getPackageManager();
        DisplayMetrics dm = new DisplayMetrics();
        ((WindowManager) ctx.getSystemService(Context.WINDOW_SERVICE)).getDefaultDisplay().getRealMetrics(dm);
        screenW = Math.max(dm.widthPixels, dm.heightPixels);
        screenH = Math.min(dm.widthPixels, dm.heightPixels);
        s = screenW / 1920f; // laid out at 1920x1080, scaled to the real screen
        ui = new Ui(ctx);

        root = this;
        root.setBackgroundColor(0xFFF8F4EA); // the paper of the wallpaper, until it is there
        wallView = new ImageView(ctx);
        wallView.setScaleType(ImageView.ScaleType.CENTER_CROP);
        root.addView(wallView, new FrameLayout.LayoutParams(-1, -1));
        wallFade = new ImageView(ctx);
        wallFade.setScaleType(ImageView.ScaleType.CENTER_CROP);
        wallFade.setAlpha(0f);
        root.addView(wallFade, new FrameLayout.LayoutParams(-1, -1));
        root.setClipChildren(false);
        namePane = new GlassView(this, 44, look.glassTint());
        root.addView(namePane, at(96, 50, Math.round(Brand.paneWidth(ui)), 88));
        brand = new Brand(this);
        // It does not change, so it is kept as one GPU texture.
        brand.setLayerType(View.LAYER_TYPE_HARDWARE, null);
        root.addView(brand, new FrameLayout.LayoutParams(-1, -1));
        base = new FrameLayout(ctx);
        base.setClipChildren(false); // the shadows of the glass reach past it
        root.addView(base, new FrameLayout.LayoutParams(-1, -1));
        // Over the name and the dock, under the menus: the gag where Buzz borrows the T of Tech.
        buzz = new BuzzGag(this);
        root.addView(buzz, new FrameLayout.LayoutParams(-1, -1));
        // The card for a movie that is downloading, in the header band. It draws nothing while there is nothing to show.
        downloads = new DownloadBar(this);
        root.addView(downloads, new FrameLayout.LayoutParams(-1, -1));
        // Night mode: a dark, warm veil over everything, kept on top of the menus too.
        nightScrim = new View(ctx);
        nightScrim.setBackgroundColor(0xFF140A02);
        nightScrim.setAlpha(0f);
        root.addView(nightScrim, new FrameLayout.LayoutParams(-1, -1));

        // On the left, the date and the weather, the clock, and a greeting.
        hero = new LinearLayout(ctx);
        hero.setOrientation(LinearLayout.VERTICAL);
        dateLine = new TextView(ctx);
        style(dateLine, 36, ui.bold);
        dateLine.setVisibility(View.GONE);
        clock = new TextView(ctx);
        style(clock, 208, ui.bold);
        clock.setLetterSpacing(-.045f);
        clock.setFontFeatureSettings("tnum");
        greeting = new TextView(ctx);
        style(greeting, 32, ui.body);
        LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(-2, -2), klp = new LinearLayout.LayoutParams(-2, -2);
        dlp.leftMargin = px(4);
        klp.leftMargin = -px(6); // the numbers carry air on their left: this lines them up with the text
        klp.topMargin = klp.bottomMargin = -px(8);
        datePane = new GlassView(this, 40, look.glassTint());
        datePane.setPadding(px(26), px(10), px(26), px(12));
        datePane.addView(dateLine, new FrameLayout.LayoutParams(-2, -2));
        hero.setClipChildren(false);
        hero.addView(datePane, new LinearLayout.LayoutParams(-2, -2));
        hero.addView(clock, klp);
        hero.addView(greeting, new LinearLayout.LayoutParams(dlp));
        base.addView(hero, at(96, 160, 980, 600));

        rest = new View(ctx) {
            // The arrow at the bottom: press Down for the apps.
            @Override protected void onDraw(Canvas c) {
                c.save();
                c.scale(s, s);
                arrow.rewind();
                arrow.moveTo(926, 980);
                arrow.lineTo(960, 1012);
                arrow.lineTo(994, 980);
                if (Glass.onDark()) { // a bright spot of a dark photo can be under it
                    line.setStrokeWidth(13);
                    line.setColor(0x50000000);
                    c.drawPath(arrow, line);
                }
                line.setStrokeWidth(8);
                line.setColor(Glass.homeInk());
                c.drawPath(arrow, line);
                c.restore();
            }
        };
        rest.setFocusable(true);
        rest.setFocusableInTouchMode(true);
        rest.setContentDescription(L.t("Home"));
        if (android.os.Build.VERSION.SDK_INT >= 26) rest.setDefaultFocusHighlightEnabled(false);
        base.addView(rest, at(0, 0, 1920, 1080));

        apps = new FrameLayout(ctx);
        apps.setClipChildren(false);
        apps.setVisibility(View.GONE);
        base.addView(apps, new FrameLayout.LayoutParams(-1, -1));
        GlassView page = new GlassView(this, 0, 0);
        page.gold = true;
        apps.addView(page, new FrameLayout.LayoutParams(-1, -1));
        TextView appsTitle = new TextView(ctx) {
            @Override protected void onDraw(Canvas c) {
                c.save();
                c.scale(s, s);
                float w = ui.text(c, L.t("Apps"), 0, 62, 60, Glass.LABEL, ui.bold, android.graphics.Paint.Align.LEFT);
                ui.text(c, L.t("Hold OK for options"), w + 28, 62, 25, Glass.SECONDARY, ui.body, android.graphics.Paint.Align.LEFT);
                c.restore();
            }
        };
        apps.addView(appsTitle, at(96, 50, 800, 88));
        list = new GridLayout(ctx);
        list.setClipChildren(false);
        listScroll = new MenuScroll(this, 0, 20);
        listScroll.addView(list);
        apps.addView(listScroll, at(108, 424, 1712, 656));

        // Top right, on one pane of glass: night mode, movies and the VPN (when turned on in the settings), games,
        // party mode, wallpaper, settings. layoutTop puts them in their places.
        topBar = new GlassView(this, 44, look.glassTint());
        apps.addView(topBar, at(1400, 50, 424, 88));
        topName = new TextView(ctx);
        style(topName, 25, ui.body);
        topName.setAlpha(0);
        apps.addView(topName, at(0, 50, -2, 88));
        topName.setGravity(Gravity.CENTER_VERTICAL);
        moonBtn = topButton(QuickMenu.HUD_SLEEP, "Night mode", v -> look.toggleNight());
        moviesBtn = topButton(QuickMenu.HUD_MOVIES, "Movies", v -> openOwn(MoviesActivity.class));
        gamesBtn = topButton(QuickMenu.HUD_GAMES, "Games", v -> openOwn(GamesActivity.class));
        partyBtn = topButton(QuickMenu.HUD_PARTY, "Party", v -> openOwn(PartyActivity.class));
        vpnBtn = topButton(QuickMenu.HUD_VPN, "VPN", v -> toggleVpn());
        refreshVpn();
        imageBtn = topButton(QuickMenu.HUD_IMAGE, "Wallpaper", v -> wall.nextWallpaper());
        settingsBtn = topButton(QuickMenu.HUD_SETTINGS, "Settings", this::openSettingsMenu);
        applyServerFeatures();

        caption = new TextView(ctx);
        style(caption, 25, ui.body);
        caption.setBackground(Glass.panel(px(28), px(1.5f)));
        caption.setPadding(px(26), px(13), px(26), px(13));
        caption.setAlpha(0);
        FrameLayout.LayoutParams clp = new FrameLayout.LayoutParams(-2, -2, Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        clp.bottomMargin = px(130); // over the arrow
        base.addView(caption, clp);

        // MoveMode still owns the hint text and visibility, including the folder target.
        moveHint = new TextView(ctx) {
            @Override protected void onDraw(Canvas c) {
                c.save();
                Ui.fit(c, getWidth(), getHeight());
                String target = move.moving == null ? null : move.mergeTarget();
                Glass.movePage(c, ui, target == null ? null
                        : String.format(L.t(target.startsWith(Folders.FOLDER_PREFIX) ? "Into %s" : "Folder with %s"), move.labelOf(target)));
                c.restore();
            }
        };
        moveHint.setVisibility(View.GONE);
        apps.addView(moveHint, new FrameLayout.LayoutParams(-1, -1));

        // The dock: a pane of glass, its apps scrolling sideways inside it.
        glass = new GlassView(this, 54, look.glassTint());
        dockScroller = new HorizontalScrollView(ctx) {
            @Override
            protected int computeScrollDeltaToGetChildRectOnScreen(Rect r) {
                return tileScrollDelta(r);
            }

            @Override
            protected void onScrollChanged(int l, int t, int oldl, int oldt) {
                super.onScrollChanged(l, t, oldl, oldt);
                updateArrows();
            }
        };
        dockScroller.setHorizontalScrollBarEnabled(false);
        dockScroller.setOverScrollMode(View.OVER_SCROLL_NEVER);
        dockRow = new LinearLayout(ctx);
        dockRow.setClipToPadding(false);
        dockRow.setClipChildren(false); // focused tiles grow a little past the row
        dockRow.addOnLayoutChangeListener((rv, l1, t1, r1, b1, l0, t0, r0, b0) -> updateArrows());
        dockScroller.setClipChildren(false); // the glass around it does the clipping
        dockScroller.addView(dockRow, new FrameLayout.LayoutParams(-2, -1));
        glass.addView(dockScroller, new FrameLayout.LayoutParams(-1, -1));
        apps.addView(glass, at(96, 170, 1728, 236));
        arrowLeft = dockArrow("‹");
        arrowRight = dockArrow("›");

        wall.showWallpaper(wall.wallpaperKey());
        buildDock();
        look.applyNight();
        look.applyClockSize();
        look.applyTone();
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        IntentFilter f = new IntentFilter();
        f.addAction(Intent.ACTION_PACKAGE_ADDED);
        f.addAction(Intent.ACTION_PACKAGE_REMOVED);
        f.addAction(Intent.ACTION_PACKAGE_CHANGED);
        f.addDataScheme("package");
        ctx.registerReceiver(packagesChanged, f);
        IntentFilter time = new IntentFilter(Intent.ACTION_TIME_CHANGED); // the TV syncs its clock after boot
        time.addAction(Intent.ACTION_TIMEZONE_CHANGED);
        ctx.registerReceiver(timeChanged, time);
        vpnWatch = new VpnSwitch.Watch(ctx, new Runnable() { @Override public void run() { refreshVpn(); } });
        refreshVpn();
        tick.run();
    }

    @Override
    protected void onDetachedFromWindow() {
        ctx.unregisterReceiver(packagesChanged);
        ctx.unregisterReceiver(timeChanged);
        if (vpnWatch != null) vpnWatch.stop();
        removeCallbacks(tick);
        move.cancelMoveQuiet();
        super.onDetachedFromWindow();
    }

    // fireframe.sh wallpaper starts the app with --es wallpaper custom (or a bundled name), and
    // --es from <photo in /data/local/tmp>: since Android 11 adb can't write into the app's folder.
    // More extras, for fireframe.sh: --es fromdir <folder of photos in /data/local/tmp> for the slideshow,
    // --es slide <minutes>, --es weather_city <city or off>, and --es welcome run for the setup guide, and --es set key=value,key=value for any setting with a list of values.
    void applyExtras(Intent intent) {
        String w = intent == null ? null : intent.getStringExtra("wallpaper");
        if (intent != null && intent.hasExtra("buzzroll")) buzz.configure(intent.getLongExtra("buzzroll", 30000L), intent.getFloatExtra("buzzchance", .5f));
        if (intent != null && intent.getBooleanExtra("buzz", false)) { // adb: am start ... --ez buzz true [--ei buzzdir -1]
            final int d = intent.getIntExtra("buzzdir", 0);
            post(() -> buzz.startNow(d));
        }
        String from = intent == null ? null : intent.getStringExtra("from");
        String fromDir = intent == null ? null : intent.getStringExtra("fromdir");
        String slide = intent == null ? null : intent.getStringExtra("slide");
        String city = intent == null ? null : intent.getStringExtra("weather_city");
        if (intent != null && "run".equals(intent.getStringExtra("welcome"))) post(welcome::start); // from fireframe.sh setup
        if (intent != null && "apps".equals(intent.getStringExtra("open"))) { // from the quick menu
            post(() -> { if (layers.isEmpty()) openApps(true); });
        }
        String set = intent == null ? null : intent.getStringExtra("set"); // "night=manual,dock_size=compact"
        if (set != null) {
            for (String kv : set.split(",")) {
                String[] p = kv.split("=", 2);
                SettingsPages.Setting st = SettingsPages.find(p[0]);
                if (p.length == 2 && st != null && st.values != null && Arrays.asList(st.values).contains(p[1])) settings.set(st, p[1]);
            }
        }
        if (slide != null && Arrays.asList(SettingsPages.SLIDE_VALUES).contains(slide)) {
            prefs.edit().putString("slide", slide).putLong("slide_at", System.currentTimeMillis()).apply();
        }
        if (city != null) settings.setCity(city.trim(), null);
        if (fromDir != null && wall.copyPhotos(new File(fromDir))) {
            enablePersonalPhotos();
            if (w == null) {
                List<String> c = wall.choices();
                for (String k : c) if (k.startsWith(Wallpapers.PHOTO)) { w = k; break; }
            }
        }
        if (from != null && wall.customWallpaper() != null) {
            try (InputStream in = new FileInputStream(from); OutputStream out = new FileOutputStream(wall.customWallpaper())) {
                byte[] buf = new byte[65536];
                for (int n; (n = in.read(buf)) > 0; ) out.write(buf, 0, n);
            } catch (Exception e) {
                return;
            }
            enablePersonalPhotos();
        }
        if (w == null || !wall.choices().contains(w)) return;
        if (Wallpapers.CUSTOM.equals(w)) { Wallpapers.cachedKey = null; Wallpapers.photoVersion++; } // a new photo under the same name
        prefs.edit().putString("wallpaper", w).apply();
        wall.showWallpaper(w);
    }

    private void enablePersonalPhotos() {
        String source = prefs.getString("bg_source", Brand.KEY);
        if (!"all".equals(source) && !"photos".equals(source)) prefs.edit().putString("bg_source", "all").apply();
    }

    // Called whenever this screen comes to the front: catch up on changes made by the other copy
    // (the app or the overlay) or by installs and uninstalls. reset: Home was pressed, so close any
    // menus and go back to the dock.
    static long homeResetAt; // when the overlay last took a Home press
    boolean snap; // while set, a focus change shows at once instead of fading
    View nightScrim, moonBtn, imageBtn, settingsBtn, gamesBtn, partyBtn, moviesBtn, vpnBtn;
    VpnSwitch.Watch vpnWatch;

    // The overlay must not pass its focus on to the first button when it hides or shows: that button would be lit
    // for a moment and the focus would seem to jump from there to the dock. So focus is blocked until onShown
    // has put it on the dock.
    @Override
    public void setVisibility(int visibility) {
        setDescendantFocusability(FOCUS_BLOCK_DESCENDANTS);
        super.setVisibility(visibility);
    }

    void onShown(boolean reset) {
        armIdle();
        // Home opens the overlay first and the app a moment later. Both must end up the same, or the focus
        // would jump from the dock back to where it was: so the app does the overlay's reset too.
        setDescendantFocusability(FOCUS_AFTER_DESCENDANTS);
        long now = System.currentTimeMillis();
        if (reset) homeResetAt = now;
        else if (ctx instanceof Activity && now - homeResetAt < 15000) {
            reset = true;
            homeResetAt = 0;
        }
        if (move.moving != null) move.endMove(false); // Home pressed mid-move: put the tile back
        // Settings changed in the other copy (the app or the overlay) show up here too.
        L.lang = prefs.getString("lang", "auto");
        look.applyGlass();
        look.applyNight();
        look.applyClockSize();
        tick.run();
        Updater.check(ctx, () -> showCaption(String.format(L.t("FireFrame %s is out. Update it from Settings, top right."), Updater.available(ctx))));
        if (reset) {
            while (!layers.isEmpty()) closeLayer();
            closeApps(false);
        }
        if (!wall.wallpaperKey().equals(wall.shownWallpaper) || wall.seenPhotoVersion != Wallpapers.photoVersion) wall.showWallpaper(wall.wallpaperKey());
        if ((appsChanged || seenDockVersion != dockVersion || builtTileW != tileW() || !dockLook().equals(builtLook)) && layers.isEmpty()) buildDock();
        if (!layers.isEmpty()) return;
        View f = findFocus();
        // Both copies keep focus on the same dock app, so swapping one for the other can't be seen.
        if (reset || f == null || f.getParent() == dockRow) {
            snap = true;
            focusHome();
            snap = false;
        }
    }

    // Where the focus belongs when nothing else has it: the last app of the top row, or nowhere to be seen at rest.
    void focusHome() {
        if (!appsOpen) rest.requestFocus();
        else if (dockRow.getChildCount() > 0) dockRow.getChildAt(Math.min(lastDock, dockRow.getChildCount() - 1)).requestFocus();
    }

    // Down: the gold page rises over the home screen.
    void openApps(boolean animate) {
        if (appsOpen) return;
        appsOpen = true;
        apps.setVisibility(View.VISIBLE);
        rest.setFocusable(false);
        apps.animate().cancel();
        if (animate) {
            apps.setAlpha(0);
            apps.setTranslationY(px(70));
            apps.animate().alpha(1).translationY(0).setDuration(260).setInterpolator(ease).withLayer().withEndAction(null).start();
        } else {
            apps.setAlpha(1);
            apps.setTranslationY(0);
        }
        listScroll.scrollTo(0, 0);
        lastDock = 0;
        buzz.setVisibility(View.INVISIBLE);
        downloads.setVisibility(View.INVISIBLE);
        boolean was = snap;
        snap = true;
        focusHome();
        snap = was;
    }

    // Back, Up from the top, or Home: back to the clock.
    void closeApps(boolean animate) {
        if (!appsOpen) return;
        if (move.moving != null) move.endMove(false);
        appsOpen = false;
        rest.setFocusable(true);
        rest.setFocusableInTouchMode(true);
        rest.requestFocus();
        buzz.setVisibility(View.VISIBLE);
        downloads.setVisibility(View.VISIBLE);
        apps.animate().cancel();
        if (animate) apps.animate().alpha(0).translationY(px(70)).setDuration(200).setInterpolator(ease).withLayer()
                .withEndAction(() -> { if (!appsOpen) apps.setVisibility(View.GONE); }).start();
        else apps.setVisibility(View.GONE);
    }

    private boolean atTop(View f) {
        if (f != null) for (View v : topButtons()) if (v == f) return true;
        return false;
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent e) {
        armIdle();
        if (move.moving != null) return move.moveKey(e);
        int key = e.getKeyCode();
        boolean down = e.getAction() == KeyEvent.ACTION_DOWN;
        if (heldKey != 0 && key == heldKey) {
            if (!down || e.getRepeatCount() == 0) heldKey = 0;
            if (!down || e.getRepeatCount() > 0) return true;
        }
        if (layers.isEmpty() && !appsOpen) { // the clock: Down opens the apps, and so does OK
            if (key == KeyEvent.KEYCODE_DPAD_DOWN && down || (key == KeyEvent.KEYCODE_DPAD_CENTER || key == KeyEvent.KEYCODE_ENTER) && !down) {
                if (down) heldKey = key;
                openApps(true);
                return true;
            }
        }
        if (layers.isEmpty() && appsOpen && down && key == KeyEvent.KEYCODE_DPAD_UP && e.getRepeatCount() == 0 && atTop(findFocus())) {
            heldKey = key;
            closeApps(true);
            return true;
        }
        // A held OK that arrives as a long-press event (adb, some remotes) picks up the dock tile too.
        if ((e.getKeyCode() == KeyEvent.KEYCODE_DPAD_CENTER || e.getKeyCode() == KeyEvent.KEYCODE_ENTER)
                && e.getAction() == KeyEvent.ACTION_DOWN && (e.getFlags() & KeyEvent.FLAG_LONG_PRESS) != 0 && layers.isEmpty()) {
            View f = findFocus();
            if (f != null && f.getParent() == dockRow) {
                move.startMove(f);
                return true;
            }
        }
        if (e.getKeyCode() == KeyEvent.KEYCODE_BACK) {
            if (e.getAction() == KeyEvent.ACTION_UP) {
                if (!layers.isEmpty()) closeLayer();
                else closeApps(true);
            }
            return true; // home screen: nothing behind it
        }
        return super.dispatchKeyEvent(e);
    }

    // ---- Idle screen: after a while with no key and no music, the show starts ----

    private final Runnable idleStart = new Runnable() {
        @Override public void run() {
            if (!(ctx instanceof Activity) || !hasWindowFocus() || !layers.isEmpty() || move.moving != null) return;
            android.media.AudioManager am = (android.media.AudioManager) ctx.getSystemService(Context.AUDIO_SERVICE);
            if (am != null && am.isMusicActive()) { armIdle(); return; } // music is playing: Party Mode's job, not this
            ctx.startActivity(new Intent(ctx, IdleActivity.class));
        }
    };

    void armIdle() {
        removeCallbacks(idleStart);
        if (!(ctx instanceof Activity)) return;
        int min;
        try { min = Integer.parseInt(prefs.getString("idle", "5")); } catch (NumberFormatException x) { min = 5; }
        if (min > 0) postDelayed(idleStart, min * 60000L);
    }

    void disarmIdle() { removeCallbacks(idleStart); }

    // Game Night and Party Mode are apps of their own, started from the buttons at the top.
    // The shield is green with a check while the VPN is up.
    void refreshVpn() {
        if (vpnBtn == null) return;
        boolean on = VpnSwitch.up(ctx);
        ((HudIcon) ((FrameLayout) vpnBtn).getChildAt(0)).setFilled(on);
        vpnBtn.setContentDescription(on ? "VPN on. Press to turn it off" : "VPN off. Press to turn it on");
    }

    // Switches the VPN without Tailscale's own screen ever showing: a picture of this screen goes over it.
    void toggleVpn() {
        android.graphics.Bitmap snap = null;
        try {
            snap = android.graphics.Bitmap.createBitmap(Math.max(1, getWidth() / 2), Math.max(1, getHeight() / 2), android.graphics.Bitmap.Config.ARGB_8888);
            android.graphics.Canvas cv = new android.graphics.Canvas(snap);
            cv.scale(.5f, .5f);
            draw(cv);
        } catch (RuntimeException | OutOfMemoryError e) {
            snap = null;
        }
        if (!HomeService.toggleVpn(snap)) { // the accessibility service is off: the best left is Tailscale itself
            Intent i = ctx.getPackageManager().getLaunchIntentForPackage(VpnSwitch.TAILSCALE);
            if (i != null) ctx.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            else android.widget.Toast.makeText(ctx, "Tailscale is not installed", android.widget.Toast.LENGTH_SHORT).show();
        }
    }

    void openOwn(Class<?> cls) {
        disarmIdle();
        ctx.startActivity(new Intent(ctx, cls).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
    }

    // The keys a move does not take come here, to the usual handling.
    boolean superDispatchKeyEvent(KeyEvent e) { return super.dispatchKeyEvent(e); }

    // ---- Apps ----

    // Every app that can be opened, by name, except the ones the user hid.
    Map<String, String> installed() {
        Map<String, String> all = installedAll(), shown = new LinkedHashMap<>();
        String hidden = prefs.getString("hidden_apps", "");
        for (Map.Entry<String, String> a : all.entrySet()) if (!CsvList.has(hidden, a.getKey())) shown.put(a.getKey(), a.getValue());
        return shown;
    }

    // Every app that can be opened, hidden ones too.
    Map<String, String> installedAll() {
        final Map<String, String> labels = new HashMap<>();
        for (String cat : new String[] {Intent.CATEGORY_LEANBACK_LAUNCHER, Intent.CATEGORY_LAUNCHER}) {
            for (ResolveInfo r : pm.queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(cat), 0)) {
                String p = r.activityInfo.packageName;
                if (!p.equals(ctx.getPackageName()) && !HIDDEN.contains(p) && !labels.containsKey(p))
                    labels.put(p, r.activityInfo.applicationInfo.loadLabel(pm).toString());
            }
        }
        List<String> names = new ArrayList<>(labels.keySet());
        Collections.sort(names, (a, b) -> labels.get(a).compareToIgnoreCase(labels.get(b)));
        Map<String, String> sorted = new LinkedHashMap<>();
        for (String p : names) sorted.put(p, labels.get(p));
        return sorted;
    }

    List<String> dockApps(Map<String, String> apps) {
        List<String> out = new ArrayList<>();
        String saved = prefs.getString("dock", null);
        if (saved != null) {
            for (String p : saved.split(",")) {
                if (p.startsWith(Folders.FOLDER_PREFIX) ? !folders.folderApps(p, apps).isEmpty() : apps.containsKey(p)) out.add(p); // empty folders go
            }
            return out;
        }
        for (String p : DEFAULT_DOCK) if (apps.containsKey(p) && !out.contains(p)) out.add(p);
        for (String p : apps.keySet()) {
            if (out.size() >= 6) break;
            if (!out.contains(p) && !isSystem(p)) out.add(p);
        }
        return out;
    }

    boolean isSystem(String p) {
        try {
            return (pm.getApplicationInfo(p, 0).flags & ApplicationInfo.FLAG_SYSTEM) != 0;
        } catch (PackageManager.NameNotFoundException e) {
            return true;
        }
    }

    // Dock size, in the 1920x1080 layout. Compact fits a seventh app on the dock. A tile is the app's card and,
    // under it, the room for its name.
    boolean compact() { return "compact".equals(prefs.getString("dock_size", "normal")); }
    int tileW() { return compact() ? 211 : 252; }
    int tileH() { return (compact() ? 126 : 150) + dockUnder(); }
    int dockUnder() { return look.labelsNever() ? 0 : GRID_NAME; }

    // Dock style "Separate tiles": the same dock without the glass under it. Only whole tiles are in view: the dock
    // scrolls one tile at a time and arrows show that more apps are off to the side.
    boolean dockTiles() { return "tiles".equals(prefs.getString("dock_style", "glass")); }
    boolean colorIcons() { return "color".equals(prefs.getString("icons", "color")); }
    String dockLook() { return prefs.getString("dock_style", "glass") + "," + prefs.getString("icons", "color"); }
    int dockGapPx() { return px(16); } // on each side of a tile
    int dockStepPx() { return px(tileW()) + 2 * dockGapPx(); }
    int dockVisible() { return compact() ? 7 : 6; }

    LinearLayout.LayoutParams dockTileParams() {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(px(tileW()), px(tileH()));
        lp.setMargins(dockGapPx(), 0, dockGapPx(), 0);
        return lp;
    }

    // Separate tiles: scroll just far enough to bring the selected tile into view, always by whole tiles.
    int tileScrollDelta(Rect r) {
        int step = dockStepPx(), x = dockScroller.getScrollX(), n = dockVisible();
        int maxFirst = Math.max(0, dockRow.getChildCount() - n);
        int i = (r.centerX() - dockScroller.getPaddingLeft()) / step;
        int first = Math.min(maxFirst, Math.round((float) x / step));
        if (i < first) first = i;
        else if (i >= first + n) first = i - n + 1;
        return Math.max(0, Math.min(maxFirst, first)) * step - x;
    }

    TextView dockArrow(String symbol) {
        TextView a = new TextView(ctx);
        style(a, 40, ui.body);
        a.setText(symbol);
        a.setGravity(Gravity.CENTER);
        a.setVisibility(View.GONE);
        apps.addView(a, at(0, 0, 50, 50));
        return a;
    }

    void updateArrows() {
        if (arrowLeft == null) return;
        int x = dockScroller.getScrollX();
        int max = dockRow.getWidth() - (dockScroller.getWidth() - dockScroller.getPaddingLeft() - dockScroller.getPaddingRight());
        arrowLeft.setVisibility(x > 0 ? View.VISIBLE : View.GONE);
        arrowRight.setVisibility(x < max ? View.VISIBLE : View.GONE);
    }

    void saveDock() {
        // Hidden apps aren't in the shown dock, but they keep a place in the saved one: shown again, they are back on the dock.
        List<String> saved = new ArrayList<>(dock);
        for (String p : prefs.getString("dock", "").split(",")) {
            if (!p.isEmpty() && !saved.contains(p) && CsvList.has(prefs.getString("hidden_apps", ""), p)) saved.add(p);
        }
        prefs.edit().putString("dock", TextUtils.join(",", saved)).apply();
        dockVersion++;
    }

    void buildDock() {
        move.cancelMoveQuiet(); // the tiles are about to be replaced
        appsChanged = false;
        seenDockVersion = dockVersion;
        Map<String, String> apps = installed();
        View focused = findFocus();
        int keep = focused != null && focused.getParent() == dockRow ? dockRow.indexOfChild(focused) : 0;
        int keepInList = focused != null && focused.getParent() == list ? list.indexOfChild(focused) : -1;
        dock = dockApps(apps);
        builtTileW = tileW();
        builtLook = dockLook();
        layoutDock(dockBuilt);
        dockBuilt = true;
        dockRow.removeAllViews();
        for (String p : dock) {
            View t = p.startsWith(Folders.FOLDER_PREFIX) ? folders.folderTile(p, tileW(), tileH()) : tile(p, apps.get(p), tileW(), tileH(), DOCK, null);
            dockRow.addView(t, dockTileParams());
        }
        if (dock.isEmpty()) {
            View add = plusTile(DOCK_TILE);
            add.setOnClickListener(folders::openDockPicker);
            dockRow.addView(add, dockTileParams());
        }
        fixDockEdges();
        buildList(apps);
        if (!layers.isEmpty() || !appsOpen) return;
        if (keepInList >= 0 && list.getChildCount() > 0) list.getChildAt(Math.min(keepInList, list.getChildCount() - 1)).requestFocus();
        else if (!atTop(findFocus())) dockRow.getChildAt(Math.min(keep, dockRow.getChildCount() - 1)).requestFocus();
    }

    // The list under the top row: every other app, by name. One in the top row or in a folder there is not repeated.
    void buildList(Map<String, String> all) {
        list.removeAllViews();
        int cols = dockVisible(), w = tileW() + 16, h = (compact() ? 126 : 150) + 16 + GRID_NAME; // level with the top row
        list.setColumnCount(cols);
        Set<String> above = new HashSet<>(dock);
        for (String d : dock) if (d.startsWith(Folders.FOLDER_PREFIX)) above.addAll(folders.folderMembers(d));
        for (Map.Entry<String, String> a : all.entrySet()) {
            if (above.contains(a.getKey())) continue;
            View t = tile(a.getKey(), a.getValue(), w, h, DRAWER, null);
            t.setId(View.generateViewId());
            GridLayout.LayoutParams lp = new GridLayout.LayoutParams();
            lp.width = px(w);
            lp.height = px(h);
            lp.leftMargin = lp.rightMargin = dockGapPx() - px(8);
            lp.topMargin = lp.bottomMargin = px(4);
            list.addView(t, lp);
        }
        int n = list.getChildCount();
        for (int i = 0; i < n; i++) { // the sides of the list are the end of it
            View t = list.getChildAt(i);
            if (i % cols == 0) t.setNextFocusLeftId(t.getId());
            if (i % cols == cols - 1 || i == n - 1) t.setNextFocusRightId(t.getId());
        }
        listScroll.setVisibility(n == 0 ? View.GONE : View.VISIBLE);
    }

    boolean dockFit() { return "on".equals(prefs.getString("dock_fit", "off")); }

    // The dock's place. A change of width glides smoothly, always around the centre.
    void layoutDock(boolean animate) {
        boolean tiles = dockTiles();
        int count = dockFit() && !tiles ? Math.min(dockVisible(), Math.max(1, dock.size())) : dockVisible();
        int height = tileH() + 28 + (dockUnder() > 0 ? 14 : 28); // the same margin above the cards as beside them
        int[] box = {96, 170, 1728, height};
        glass.transparent = tiles;
        glass.invalidate();
        int viewport = count * dockStepPx();
        int width = count == dockVisible() ? px(1728) : viewport + px(24);
        int side = (width - viewport) / 2;
        dockScroller.setPadding(side, 0, width - viewport - side, 0);
        dockScroller.setClipToPadding(false); // what peeks out there is a shadow: the gap between tiles is wider
        dockRow.setPadding(0, px(28), 0, 0);
        int arrowY = box[1] + 28, arrowH = tileH() - dockUnder(); // level with the card, not the name
        ((FrameLayout.LayoutParams) listScroll.getLayoutParams()).topMargin = px(box[1] + height + 18);
        ((FrameLayout.LayoutParams) listScroll.getLayoutParams()).height = px(1080 - box[1] - height - 18);
        listScroll.requestLayout();
        arrowLeft.setLayoutParams(at(93, arrowY, 24, arrowH));
        arrowRight.setLayoutParams(at(1803, arrowY, 24, arrowH));
        updateArrows();
        final FrameLayout.LayoutParams to = at(0, box[1], 1, height);
        to.width = width;
        to.leftMargin = (screenW - width) / 2;
        if (dockAnim != null) dockAnim.cancel();
        final FrameLayout.LayoutParams now = (FrameLayout.LayoutParams) glass.getLayoutParams();
        if (!animate || glass.getWidth() == 0 || (now.width == to.width && now.leftMargin == to.leftMargin && now.height == to.height)) {
            glass.setLayoutParams(to);
            return;
        }
        final int fromWidth = now.width;
        dockAnim = ValueAnimator.ofFloat(0f, 1f);
        dockAnim.setDuration(260);
        dockAnim.setInterpolator(move.smooth);
        dockAnim.addUpdateListener(a -> {
            float f = (float) a.getAnimatedValue();
            FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) glass.getLayoutParams();
            int animatedWidth = Math.round(fromWidth + (to.width - fromWidth) * f);
            lp.width = animatedWidth;
            lp.leftMargin = Math.round((px(1920) - animatedWidth) / 2f); // width is in real pixels, so the centre is too
            lp.topMargin = to.topMargin;
            lp.height = to.height;
            glass.setLayoutParams(lp);
        });
        dockAnim.start();
    }

    // Left of the first tile and right of the last one stay on the dock. Only Up leads to the buttons above.
    void fixDockEdges() {
        int n = dockRow.getChildCount();
        for (int i = 0; i < n; i++) {
            View v = dockRow.getChildAt(i);
            if (v.getId() == View.NO_ID) v.setId(View.generateViewId());
            v.setNextFocusLeftId(i == 0 ? v.getId() : View.NO_ID);
            v.setNextFocusRightId(i == n - 1 ? v.getId() : View.NO_ID);
        }
    }

    void launch(final String p, String label) {
        // The Appstore's screens are Amazon's launcher on Fire OS 7: leave them alone until Home.
        if (p.equals(HomeService.APPSTORE)) {
            HomeService.pause(false);
            startApp(p);
            return;
        }
        // On the overlay, in the 5 seconds after Home, only Amazon's launcher can open apps right away.
        if (ctx instanceof HomeService) ((HomeService) ctx).launchThroughAmazon(label, () -> startApp(p), 0);
        else startApp(p);
    }

    void startApp(String p) {
        Intent i = pm.getLeanbackLaunchIntentForPackage(p);
        if (i == null) i = pm.getLaunchIntentForPackage(p);
        try {
            ctx.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        } catch (Exception e) {
            showCaption(L.t("Couldn't open that app"));
        }
    }

    // ---- Tiles ----

    View tile(final String p, String label, int w, int h, final int where, final String folder) {
        TicketTile t = gridApp(p, label, w, h, where == DOCK);
        t.setOnClickListener(v -> {
            if (where == PICK) { // choosing apps for a folder: this one goes in
                folders.pickApp(p, folder);
                return;
            }
            if (where == FOLDER) closeLayer(); // the folder closes as the app opens
            launch(p, label);
        });
        t.setOnLongClickListener(v -> {
            if (where == DOCK) move.startMove(v); // holding a dock tile picks it up
            else if (where != PICK) appMenu(v, p, where, folder);
            return true;
        });
        t.setOnKeyListener((v, k, e) -> {
            if (k != KeyEvent.KEYCODE_MENU) return false;
            if (e.getAction() == KeyEvent.ACTION_UP && where == DOCK) move.startMove(v); // Menu does what holding OK does
            else if (e.getAction() == KeyEvent.ACTION_UP && where != PICK) appMenu(v, p, where, folder);
            return true;
        });
        return t;
    }

    static final int GRID_NAME = 46; // the room under a card for the app's name

    // An app on the dock, in the drawer, a folder or a picker: a card with the icon, and the name under it.
    TicketTile gridApp(String p, String label, int w, int h, boolean onDock) {
        TicketTile t = focusTile(onDock ? DOCK_TILE : CARD, onDock ? DOCK_LIFT : 1.07f);
        boolean named = onDock ? !look.labelsNever() : !"off".equals(prefs.getString("drawer_labels", "on"));
        t.under = named ? GRID_NAME : 0;
        int face = h - t.under;
        FrameLayout inside = new FrameLayout(ctx); // one view, so that icon and name wiggle together
        ImageView icon = new ImageView(ctx);
        String logo = colorIcons() ? null : LOGOS.get(p);
        int iw, ih;
        if (logo != null) {
            icon.setImageBitmap(logo(logo));
            icon.setScaleType(ImageView.ScaleType.FIT_CENTER);
            t.mark = icon;
            icon.setColorFilter(Chrome.PURPLE3);
            iw = onDock ? w - 84 : 150;
            ih = onDock ? face - 66 : 78;
        } else {
            appIcon(icon, p, 20);
            iw = colorIcons() ? w - 64 : 88;
            ih = colorIcons() ? face - (onDock ? 50 : 66) : 88; // a card has 8 of air on each side
        }
        FrameLayout.LayoutParams ilp = new FrameLayout.LayoutParams(px(iw), px(ih), Gravity.TOP | Gravity.CENTER_HORIZONTAL);
        ilp.topMargin = px((face - ih) / 2f);
        inside.addView(icon, ilp);
        if (named) {
            TextView name = tileName(t, label, onDock);
            FrameLayout.LayoutParams nlp = new FrameLayout.LayoutParams(-1, -2, Gravity.TOP);
            nlp.topMargin = px(face + (onDock ? 12 : 6));
            nlp.leftMargin = nlp.rightMargin = px(onDock ? 2 : 10);
            inside.addView(name, nlp);
            if (onDock && look.labelsOnFocus()) t.setTag(new Reveal(name));
        }
        t.addView(inside, new FrameLayout.LayoutParams(-1, -1));
        return t;
    }

    // The name under a card. It is on the page or on the glass, not on the card, so it stays ink with the focus.
    TextView tileName(TicketTile t, String label, boolean onDock) {
        TextView name = new TextView(ctx);
        style(name, 25, ui.body);
        name.setSingleLine();
        name.setEllipsize(TextUtils.TruncateAt.END);
        name.setText(label);
        name.setGravity(Gravity.CENTER);
        t.ink(name, Glass.SECONDARY, Glass.LABEL);
        return name;
    }

    // The app's own icon: in colour and whole, or grey and cropped to a rounded square.
    void appIcon(ImageView icon, String p, int radius) {
        try { icon.setImageDrawable(pm.getApplicationIcon(p)); } catch (PackageManager.NameNotFoundException ignored) {}
        if (colorIcons()) {
            icon.setScaleType(ImageView.ScaleType.FIT_CENTER);
            return;
        }
        icon.setColorFilter(grey());
        icon.setScaleType(ImageView.ScaleType.CENTER_CROP);
        rounded(icon, radius);
    }

    // "Labels: Only when selected": the name fades in with the focus.
    static final class Reveal {
        final View name;

        Reveal(View name) {
            this.name = name;
            set(false, false);
        }

        void set(boolean selected, boolean animate) {
            name.animate().cancel();
            if (animate) name.animate().alpha(selected ? 1f : 0f).setDuration(selected ? 220 : 120).start();
            else name.setAlpha(selected ? 1f : 0f);
        }
    }

    ColorMatrixColorFilter grey() {
        ColorMatrix m = new ColorMatrix();
        m.setSaturation(0);
        return new ColorMatrixColorFilter(m);
    }

    // A thin plus, centred in its tile: the way to add apps to an open folder.
    class PlusView extends View {
        final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);

        PlusView(Context c) {
            super(c);
            stroke.setStyle(Paint.Style.STROKE);
            stroke.setStrokeWidth(Math.max(2, px(4)));
            stroke.setStrokeCap(Paint.Cap.ROUND);
            stroke.setColor(Glass.LABEL);
        }

        @Override
        protected void onDraw(Canvas c) {
            float cx = getWidth() / 2f, cy = getHeight() / 2f, r = Math.min(getWidth(), getHeight()) * 0.4f;
            c.drawLine(cx - r, cy, cx + r, cy, stroke);
            c.drawLine(cx, cy - r, cx, cy + r, stroke);
        }

    }

    View plusTile(int style) {
        TicketTile t = focusTile(style, 1.07f);
        PlusView plus = new PlusView(ctx);
        t.under = style == DOCK_TILE ? dockUnder() : "off".equals(prefs.getString("drawer_labels", "on")) ? 0 : GRID_NAME; // level with the cards beside it
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(px(56), px(56), Gravity.CENTER);
        lp.bottomMargin = px(t.under / 2f); // the centre of the card, not of card and name
        t.addView(plus, lp);
        return t;
    }

    interface Glow { void at(float f); }

    // The styles of focusTile (see Glass.platter).
    static final int CARD = 20, LINE = 22, ROW = 24, BUTTON = 28, CHOICE = 30, DOCK_TILE = 32, TOP = 38;
    static final float DOCK_LIFT = 1.08f; // how much an app on the dock grows with the focus

    // Lift without changing the layout bounds used by the scroll containers.
    final class TicketTile extends FrameLayout {
        ImageView mark;  // a one colour logo
        String hint;     // what a button at the top does, shown under it with the focus
        float glow;
        ValueAnimator glowAnim;
        int glass;       // the Glass surface it is
        int under;       // room under a card that is not part of it
        Glow onGlow;     // anything else that changes with the focus
        final List<TextView> texts = new ArrayList<>();
        final List<int[]> inks = new ArrayList<>();

        // A text that changes colour as the tile under it turns white.
        void ink(TextView t, int rest, int focused) {
            texts.add(t);
            inks.add(new int[] {rest, focused});
            t.setTextColor(rest);
        }

        TicketTile() {
            super(HomeScreen.this.ctx);
            setWillNotDraw(false);
        }

        @Override protected void onDraw(Canvas c) {
            c.save();
            c.scale(s, s);
            Glass.platter(c, ui, getWidth() / s, getHeight() / s - under, glow, glass);
            c.restore();
        }

        void highlight(boolean focused) { highlight(focused, false); }

        // The face, the label colour and the mark all glide to their new look together, over the same time as the lift.
        void highlight(boolean focused, boolean animate) {
            if (glowAnim != null) glowAnim.cancel();
            float to = focused ? 1f : 0f;
            if (!animate) { glow = to; applyGlow(); invalidate(); return; }
            glowAnim = ValueAnimator.ofFloat(glow, to);
            glowAnim.setDuration(focused ? 160 : 130);
            glowAnim.setInterpolator(ease);
            glowAnim.addUpdateListener(a -> { glow = (float) a.getAnimatedValue(); applyGlow(); invalidate(); });
            glowAnim.start();
        }

        private void applyGlow() {
            for (int i = 0; i < texts.size(); i++) texts.get(i).setTextColor(Ui.mix(inks.get(i)[0], inks.get(i)[1], glow));
            if (onGlow != null) onGlow.at(glow);
            if (mark != null) mark.setColorFilter(Chrome.PURPLE3);
        }
    }

    TicketTile focusTile(int style, final float lift) {
        TicketTile t = new TicketTile();
        t.glass = style == CARD ? Glass.CARD : style == LINE ? Glass.LINE : style == DOCK_TILE ? Glass.DOCK : style == CHOICE ? Glass.CHOICE : style == TOP ? Glass.ROUND : Glass.ROW;
        t.setFocusable(true);
        t.setFocusableInTouchMode(true);
        t.setClickable(true);
        t.setOnFocusChangeListener((v, has) -> {
            if (has && t.getParent() == dockRow) lastDock = dockRow.indexOfChild(t);
            Object nm = t.getTag();
            if (nm instanceof Reveal) ((Reveal) nm).set(has, !(snap || !isShown()));
            t.highlight(has, !(snap || !isShown()));
            if (t.hint != null) showTopName(t, has);
            float scale = has ? lift : 1;
            if (snap || !isShown()) {
                t.animate().cancel();
                t.setScaleX(scale);
                t.setScaleY(scale);
            } else {
                t.animate().scaleX(scale).scaleY(scale)
                        .setDuration(has ? 150 : 100).setInterpolator(ease).start();
            }
        });
        return t;
    }

    View topButton(int kind, String name, View.OnClickListener click) {
        TicketTile b = focusTile(TOP, 1.1f);
        HudIcon icon = new HudIcon(this, kind);
        b.hint = name;
        b.onGlow = f -> icon.setColor(Ui.mix(Glass.LABEL, Glass.ON_FOCUS, f));
        b.setContentDescription(L.t(name));
        b.setId(View.generateViewId());
        b.addView(icon, new FrameLayout.LayoutParams(px(44), px(44), Gravity.CENTER));
        b.setOnClickListener(click);
        apps.addView(b, at(1400, 58, 72, 72));
        return b;
    }

    // The name of the button the remote is on, left of them all: the top row is right under them.
    void showTopName(View button, boolean has) {
        topName.animate().cancel();
        if (!has) { topName.animate().alpha(0).setDuration(100).start(); return; }
        topName.setText(L.t(((TicketTile) button).hint));
        topName.measure(View.MeasureSpec.UNSPECIFIED, View.MeasureSpec.UNSPECIFIED);
        topName.setTranslationX(((FrameLayout.LayoutParams) topBar.getLayoutParams()).leftMargin - px(24) - topName.getMeasuredWidth());
        topName.animate().alpha(1).setDuration(160).start();
    }

    View[] topButtons() { return new View[] {moonBtn, moviesBtn, gamesBtn, partyBtn, vpnBtn, imageBtn, settingsBtn}; }

    // Movies and VPN are for people with a home server. Off by default (Settings > Server features).
    boolean serverOn(String key) { return "on".equals(prefs.getString(key, "off")); }

    void applyServerFeatures() {
        if (settingsBtn == null) return;
        moviesBtn.setVisibility(serverOn("srv_movies") ? View.VISIBLE : View.GONE);
        vpnBtn.setVisibility(serverOn("srv_vpn") ? View.VISIBLE : View.GONE);
        if (downloads != null) downloads.invalidate();
        fixTopFocus();
    }

    // Packs the round buttons against the right, and makes the glass under them as wide as they need.
    void layoutTop() {
        View[] all = topButtons();
        int x = 1824 - 8 - 72;
        for (int i = all.length - 1; i >= 0; i--) {
            ((FrameLayout.LayoutParams) all[i].getLayoutParams()).leftMargin = px(x);
            all[i].requestLayout();
            if (all[i].getVisibility() == View.VISIBLE) x -= 80;
        }
        topBar.setLayoutParams(at(x + 72, 50, 1824 - x - 72, 88));
    }

    // Left of the first button and right of the last one (the night mode button comes and goes) stay in the row.
    void fixTopFocus() {
        layoutTop();
        View first = null, last = null;
        for (View v : topButtons()) {
            v.setNextFocusLeftId(View.NO_ID);
            v.setNextFocusRightId(View.NO_ID);
            if (v.getVisibility() == View.VISIBLE) {
                if (first == null) first = v;
                last = v;
            }
        }
        if (first != null) first.setNextFocusLeftId(first.getId());
        if (last != null) last.setNextFocusRightId(last.getId());
    }

    Bitmap logo(String name) {
        Bitmap b = logoCache.get(name);
        if (b == null) logoCache.put(name, b = bitmap("logos/" + name + ".png"));
        return b;
    }

    // ---- Menus and the app drawer ----

    interface Pick { void pick(int i); }

    void appMenu(final View anchor, final String p, int where, final String folder) {
        final List<String> items = new ArrayList<>();
        final List<Runnable> actions = new ArrayList<>();
        final int i = dock.indexOf(p);
        if (where == DOCK) {
            items.add(L.t("Remove from top row"));
            actions.add(() -> removeFromDock(i));
        } else if (where == FOLDER) {
            items.add(L.t("Take out of folder"));
            actions.add(() -> folders.takeOut(p, folder));
        } else {
            items.add(L.t(i >= 0 ? "Remove from top row" : "Add to top row"));
            actions.add(() -> {
                if (i >= 0) {
                    dock.remove(p);
                    saveDock();
                    buildDock();
                    showCaption(L.t("Removed from top row"));
                    return;
                }
                folders.addToDockAndMove(p);
            });
        }
        if (where != FOLDER) {
            items.add(L.t("Create folder"));
            actions.add(() -> folders.createFolder(p));
        }
        if (where != DOCK) {
            items.add(L.t("App info"));
            actions.add(() -> start(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + p))));
        }
        if (canUninstall(p)) {
            items.add(L.t("Uninstall"));
            actions.add(() -> uninstall(p));
        }
        items.add(L.t("Hide app"));
        actions.add(() -> hideApp(p));
        startWiggle(anchor);
        menu(anchor, items.toArray(new String[0]), which -> actions.get(which).run());
    }

    // ---- Dock and folders ----

    // Like the iPhone's home screen when you hold an icon: the tiles around it wiggle while its menu is open.
    void startWiggle(View anchor) {
        startWiggle(anchor, null);
    }

    void startWiggle(View anchor, View skip) {
        stopWiggle();
        if (!(anchor.getParent() instanceof ViewGroup)) return;
        ViewGroup row = (ViewGroup) anchor.getParent();
        java.util.Random random = new java.util.Random();
        for (int i = 0; i < row.getChildCount(); i++) {
            View tile = row.getChildAt(i);
            if (tile == skip || !(tile instanceof FrameLayout)) continue; // headers like "Recently used" stay still
            // The icon and the name wiggle, not the ticket behind them.
            View target = tile instanceof FrameLayout && ((FrameLayout) tile).getChildCount() > 0 ? ((FrameLayout) tile).getChildAt(0) : tile;
            ObjectAnimator a = ObjectAnimator.ofFloat(target, View.ROTATION, -2.0f, 2.0f);
            a.setDuration(110 + random.nextInt(50));
            a.setRepeatCount(ObjectAnimator.INFINITE);
            a.setRepeatMode(ObjectAnimator.REVERSE);
            a.setInterpolator(new android.view.animation.AccelerateDecelerateInterpolator());
            a.setCurrentPlayTime(random.nextInt(110)); // so they don't all swing together
            a.start();
            wiggles.add(a);
            wiggling.add(target);
        }
    }

    void stopWiggle() {
        for (ObjectAnimator a : wiggles) a.cancel();
        for (View v : wiggling) v.setRotation(0);
        wiggles.clear();
        wiggling.clear();
    }

    void focusDock(int at) {
        if (at >= 0 && at < dockRow.getChildCount()) dockRow.getChildAt(at).requestFocus();
    }

    boolean canUninstall(String p) {
        return !p.equals(ctx.getPackageName()) && !p.equals(HomeService.AMAZON_HOME) && !isSystem(p);
    }

    // The standard Android dialog asks for the OK.
    void uninstall(String p) {
        if (!start(new Intent(Intent.ACTION_DELETE, Uri.parse("package:" + p)))) showCaption(L.t("Couldn't open that app"));
    }

    // Takes the app out of FireFrame's lists only. Its dock and folder places stay saved, so it comes back there.
    void hideApp(String p) {
        prefs.edit().putString("hidden_apps", CsvList.add(prefs.getString("hidden_apps", ""), p)).apply();
        while (!layers.isEmpty()) closeLayer(); // the drawer or folder it was opened from
        buildDock();
        showCaption(L.t("App hidden"));
    }

    // The hidden apps, as the grid of them shows: the installed ones only.
    Map<String, String> hiddenMap() {
        Map<String, String> all = installedAll(), out = new LinkedHashMap<>();
        String hidden = prefs.getString("hidden_apps", "");
        for (Map.Entry<String, String> a : all.entrySet()) if (CsvList.has(hidden, a.getKey())) out.put(a.getKey(), a.getValue());
        return out;
    }

    void openHidden(View anchor) {
        Map<String, String> hidden = hiddenMap();
        if (hidden.isEmpty()) { // checked before anything opens, so the toast shows over the settings
            Toast.makeText(ctx, L.t("No hidden apps"), Toast.LENGTH_SHORT).show();
            return;
        }
        showGrid(L.t("Hidden apps"), L.t("Press OK on an app to show it again"), hidden, PICK, HIDDEN_TOKEN, anchor);
    }

    void removeFromDock(int i) {
        if (i < 0 || i >= dock.size()) return;
        dock.remove(i);
        saveDock();
        buildDock();
        focusDock(Math.min(i, dock.size() - 1));
    }

    void openSettingsMenu(final View anchor) {
        boolean amazon = isInstalled(HomeService.AMAZON_HOME);
        final List<String> items = new ArrayList<>();
        final List<Runnable> actions = new ArrayList<>();
        items.add(L.t("FireFrame settings"));
        actions.add(() -> settings.openSettings(anchor));
        items.add(L.t(amazon ? "Fire TV settings" : "TV settings"));
        actions.add(() -> {
            HomeService.pause(true);
            // Amazon's own settings screen. Settings.ACTION_SETTINGS goes through Amazon's home screen on Fire OS 7 and 8.
            if (!start(new Intent(Intent.ACTION_MAIN).addCategory("android.intent.category.LEANBACK_SETTINGS")
                    .setPackage(HomeService.AMAZON_HOME))) start(new Intent(Settings.ACTION_SETTINGS));
        });
        if (amazon) {
            items.add(L.t("Amazon home screen"));
            actions.add(() -> {
                HomeService.pause(false);
                Intent home = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
                        .setPackage(HomeService.AMAZON_HOME).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                if (!start(home)) showCaption(L.t("Amazon's home screen isn't available"));
                else if (ctx instanceof Activity) ((Activity) ctx).finish();
            });
        }
        final String update = Updater.available(ctx);
        if (update != null) {
            items.add(String.format(L.t("Update to FireFrame %s"), update));
            actions.add(() -> {
                showCaption(String.format(L.t("Downloading FireFrame %s…"), update));
                Updater.install(ctx, () -> showCaption(L.t("Couldn't download the update. Check the Wi-Fi and try again.")));
            });
        }
        menu(anchor, items.toArray(new String[0]), which -> actions.get(which).run());
    }

    boolean start(Intent i) {
        try {
            ctx.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    boolean isInstalled(String p) {
        try { pm.getPackageInfo(p, 0); return true; } catch (PackageManager.NameNotFoundException e) { return false; }
    }

    // A small menu by the anchor. Back closes it.
    void menu(View anchor, String[] items, final Pick pick) {
        FrameLayout layer = new FrameLayout(ctx);
        LinearLayout box = new LinearLayout(ctx);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setBackground(Glass.panel(px(30), px(1.5f)));
        box.setElevation(px(24));
        box.setPadding(px(12), px(12), px(12), px(12));
        box.setMinimumWidth(px(380));
        View first = null;
        for (int i = 0; i < items.length; i++) {
            final int which = i;
            TicketTile row = focusTile(LINE, 1f);
            TextView t = new TextView(ctx);
            style(t, 29, ui.body);
            row.ink(t, Glass.LABEL, Glass.ON_FOCUS);
            t.setText(items[i]);
            t.setPadding(px(24), px(18), px(48), px(18));
            row.addView(t, new FrameLayout.LayoutParams(-2, -2));
            row.setOnClickListener(v -> { closeLayer(); pick.pick(which); });
            box.addView(row, new LinearLayout.LayoutParams(-1, -2));
            if (first == null) first = row;
        }
        box.measure(View.MeasureSpec.UNSPECIFIED, View.MeasureSpec.UNSPECIFIED);
        int[] loc = new int[2];
        anchor.getLocationInWindow(loc);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(-2, -2);
        lp.leftMargin = Math.max(px(96), Math.min(loc[0], screenW - box.getMeasuredWidth() - px(96)));
        int below = loc[1] + anchor.getHeight() + px(16);
        lp.topMargin = below + box.getMeasuredHeight() < screenH - px(40) ? below : loc[1] - box.getMeasuredHeight() - px(16);
        layer.addView(box, lp);
        openLayer(layer, anchor, first);
    }

    View gridTile(GridLayout grid, String p, String label, int where, String folder) {
        View t = tile(p, label, 270, 196, where, folder);
        GridLayout.LayoutParams lp = new GridLayout.LayoutParams();
        lp.width = px(270);
        lp.height = px(196);
        lp.setMargins(px(5), px(5), px(5), px(5));
        grid.addView(t, lp);
        return t;
    }

    // A full screen grid of apps: the inside of a folder, or a page to choose from.
    void showGrid(String titleText, String hintText, Map<String, String> apps, int where, String folder, View anchor) {
        FrameLayout layer = new FrameLayout(ctx);
        GlassView page = new GlassView(this, 0, 0);
        page.gold = true;
        layer.addView(page, new FrameLayout.LayoutParams(-1, -1));
        TextView title = pageTitle(layer, where == PICK ? "OK  SELECT      BACK  RETURN"
                : "OK  OPEN      MENU  OPTIONS      BACK  RETURN");
        title.setText(titleText);
        TextView hint = new TextView(ctx);
        style(hint, 26, ui.body);
        hint.setTextColor(Glass.SECONDARY);
        hint.setText(hintText);
        layer.addView(hint, at(132, 152, -2, -2));

        MenuScroll sv = new MenuScroll(this, 120, 20);
        GridLayout grid = new GridLayout(ctx);
        grid.setClipChildren(false);
        grid.setColumnCount(6);
        View first = null;
        for (Map.Entry<String, String> a : apps.entrySet()) {
            View t = gridTile(grid, a.getKey(), a.getValue(), where, folder);
            if (first == null) first = t;
        }
        if (where == FOLDER) { // the way to put more apps in
            View add = plusTile(CARD);
            add.setOnClickListener(v -> folders.openPicker(folder, v));
            GridLayout.LayoutParams lp = new GridLayout.LayoutParams();
            lp.width = px(270);
            lp.height = px(196);
            lp.setMargins(px(5), px(5), px(5), px(5));
            grid.addView(add, lp);
            if (first == null) first = add;
        }
        sv.addView(grid);
        FrameLayout.LayoutParams slp = new FrameLayout.LayoutParams(-1, -1);
        slp.topMargin = px(200);
        slp.bottomMargin = px(132);
        layer.addView(sv, slp);
        openLayer(layer, anchor, first);
    }

    // Layers stack over the home screen; only the top one can take focus.
    void openLayer(ViewGroup layer, View returnFocus, View focus) {
        layer.setTag(returnFocus);
        layer.setClickable(true);
        top().setDescendantFocusability(ViewGroup.FOCUS_BLOCK_DESCENDANTS);
        layers.add(layer);
        root.addView(layer, new FrameLayout.LayoutParams(-1, -1));
        nightScrim.bringToFront();
        layer.setAlpha(0);
        layer.animate().alpha(1).setDuration(140).start();
        if (focus != null) focus.requestFocus();
    }

    void closeLayer() {
        stopWiggle();
        ViewGroup layer = layers.remove(layers.size() - 1);
        if (layer == hud.hudLayer) { // the quick menu was closed (Back, or Home): Amazon's menu under it goes too
            hud.hudLayer = null;
            if (ctx instanceof HomeService) HomeService.hudClosed(-1);
        }
        root.removeView(layer);
        top().setDescendantFocusability(ViewGroup.FOCUS_AFTER_DESCENDANTS);
        View back = (View) layer.getTag();
        if (back != null && back.isAttachedToWindow()) back.requestFocus();
        else if (layers.isEmpty()) focusHome();
        if (layers.isEmpty()) { // the settings are closed: the update rows start again from the version
            settings.pageRedraws.clear();
            settings.checkStatus = settings.installStatus = null;
        }
        if (layers.isEmpty() && appsChanged) buildDock();
        if (layers.isEmpty() && (ctx instanceof HomeService || ctx instanceof HomeWatcher)) HomeService.menusClosed();
    }

    // A new wallpaper shows through the menu pages that are open.
    void refreshPages() {
        for (ViewGroup layer : layers) if (layer.getChildAt(0) instanceof GlassView) layer.getChildAt(0).invalidate();
    }

    ViewGroup top() {
        return layers.isEmpty() ? base : layers.get(layers.size() - 1);
    }

    // ---- Helpers ----

    void showCaption(String text) {
        caption.setText(text);
        caption.animate().cancel();
        caption.animate().alpha(1).setDuration(160).withEndAction(() ->
                caption.animate().alpha(0).setStartDelay(2600).setDuration(400).start()).start();
    }

    Bitmap bitmap(String asset) {
        try (InputStream in = ctx.getAssets().open(asset)) {
            return BitmapFactory.decodeStream(in);
        } catch (Exception e) {
            return null;
        }
    }

    void rounded(View v, final int radius) {
        v.setOutlineProvider(new ViewOutlineProvider() {
            @Override public void getOutline(View view, Outline o) {
                o.setRoundRect(0, 0, view.getWidth(), view.getHeight(), px(radius));
            }
        });
        v.setClipToOutline(true);
    }

    TextView pageTitle(FrameLayout layer, String hints) {
        TextView title = new TextView(ctx) {
            @Override protected void onDraw(Canvas c) {
                c.save();
                Ui.fit(c, getWidth(), getHeight());
                String label = TextUtils.ellipsize(getText(), getPaint(), px(1480),
                        TextUtils.TruncateAt.END).toString();
                Glass.title(c, ui, label);
                Glass.hints(c, ui, hints, 960, 1004);
                c.restore();
            }
        };
        style(title, 60, ui.bold);
        layer.addView(title, new FrameLayout.LayoutParams(-1, -1));
        return title;
    }

    void style(TextView t, float size, Typeface face) {
        t.setTextSize(TypedValue.COMPLEX_UNIT_PX, px(size));
        t.setTypeface(face);
        t.setTextColor(Glass.LABEL);
        t.setIncludeFontPadding(false);
    }

    FrameLayout.LayoutParams at(int x, int y, int w, int h) {
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(w < 0 ? w : px(w), h < 0 ? h : px(h));
        lp.gravity = Gravity.TOP | Gravity.LEFT;
        lp.leftMargin = px(x);
        lp.topMargin = px(y);
        return lp;
    }

    int px(float v) {
        return Math.round(v * s);
    }
}
