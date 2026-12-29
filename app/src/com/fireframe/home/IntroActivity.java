package com.fireframe.home;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.media.MediaPlayer;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.KeyEvent;
import android.view.SurfaceHolder;
import android.view.SurfaceView;
import android.view.WindowManager;
import android.widget.FrameLayout;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;

// The Georgia Tech logo building itself, with the steam whistle, each time the TV comes on (from standby or a
// full start). It plays private/intro.mp4, which stays out of git like the Reck render: without that file
// the TV just goes to the GT home screen. Any key skips it. Turned off with the "intro" setting set to anything but "on".
public class IntroActivity extends Activity implements SurfaceHolder.Callback {
    static final String ASSET = "private/intro.mp4";
    static long lastShown;

    static boolean available(Context c) {
        try {
            String[] l = c.getAssets().list("private");
            if (l != null) for (String s : l) if (s.equals("intro.mp4")) return true;
        } catch (Exception e) { /* no folder */ }
        return false;
    }

    static void show(Context c) {
        long now = SystemClock.elapsedRealtime();
        if (now - lastShown < 8000) return;                    // the boot and the screen coming on can both ask
        lastShown = now;
        boolean intro = "on".equals(Updater.prefs(c).getString("intro", "on")) && available(c);
        try {
            c.startActivity(new Intent(c, intro ? IntroActivity.class : MainActivity.class)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_NO_ANIMATION));
        } catch (RuntimeException e) { /* the TV would not let it open: no intro this time */ }
    }

    // MediaPlayer reads the clip from a plain file: assets can be stored compressed, which it cannot play.
    static File file(Context c) throws Exception {
        File f = new File(c.getCacheDir(), "intro.mp4");
        long size;
        try (InputStream in = c.getAssets().open(ASSET)) { size = in.available(); }
        if (f.exists() && f.length() > 0 && (size <= 0 || f.length() == size)) return f;
        try (InputStream in = c.getAssets().open(ASSET); OutputStream out = new FileOutputStream(f)) {
            byte[] buf = new byte[1 << 16];
            for (int n; (n = in.read(buf)) > 0; ) out.write(buf, 0, n);
        }
        return f;
    }

    MediaPlayer mp;
    final Handler h = new Handler(Looper.getMainLooper());
    final Runnable done = this::home;
    boolean leaving;

    // Off to the GT home screen once the logo has played (or was skipped).
    void home() {
        if (leaving) return;
        leaving = true;
        try {
            startActivity(new Intent(this, MainActivity.class)
                    .putExtra(MainActivity.EXTRA_SKIP_INTRO_ONCE, true)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_NO_ANIMATION));
        } catch (RuntimeException e) { /* stays on whatever was open */ }
        finish();
    }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(0xFF000000);
        SurfaceView sv = new SurfaceView(this);
        root.addView(sv, new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        setContentView(root);
        sv.getHolder().addCallback(this);
        h.postDelayed(done, 12000); // never stays longer than this, whatever happens
    }

    @Override
    public void surfaceCreated(SurfaceHolder holder) {
        try {
            mp = new MediaPlayer();
            mp.setDataSource(file(this).getAbsolutePath());
            mp.setDisplay(holder);
            mp.setOnCompletionListener(m -> h.postDelayed(done, 400));
            mp.setOnErrorListener((m, what, extra) -> { home(); return true; });
            mp.prepare();
            mp.start();
        } catch (Exception e) {
            home();
        }
    }

    @Override public void surfaceChanged(SurfaceHolder holder, int format, int w, int hgt) { }
    @Override public void surfaceDestroyed(SurfaceHolder holder) { release(); }

    void release() {
        if (mp == null) return;
        try { mp.release(); } catch (RuntimeException e) { /* already gone */ }
        mp = null;
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent e) {
        home(); // any key skips it
        return true;
    }

    @Override
    protected void onPause() {
        super.onPause();
        release();
        finish();
    }

    @Override
    protected void onDestroy() {
        h.removeCallbacks(done);
        release();
        super.onDestroy();
    }
}
