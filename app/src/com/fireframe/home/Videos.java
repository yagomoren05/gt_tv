package com.fireframe.home;

import android.content.Context;
import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.VideoView;

import java.io.File;
import java.util.Arrays;

// Your own videos as the screensaver, played one after the other, round and round, starting with a random one.
// They come from a "GT salvapantallas" folder at the top of a USB stick in the TV (nothing is copied, so they take
// no room on the TV), and from what "fireframe.sh videos" copied to the TV. Without any, the drawn show plays.
final class Videos {
    static final String DIR = "/data/local/tmp/fireframe-videos";

    static final String USB_DIR = "GT salvapantallas";

    static File[] list() {
        java.util.ArrayList<File> all = new java.util.ArrayList<>();
        File[] sticks = new File("/storage").listFiles();
        if (sticks != null) {
            Arrays.sort(sticks);
            for (File s : sticks) if (!s.getName().equals("emulated") && !s.getName().equals("self")) add(all, new File(s, USB_DIR));
        }
        add(all, new File(DIR));
        return all.toArray(new File[0]);
    }

    private static void add(java.util.List<File> to, File dir) {
        File[] fs = dir.listFiles(f -> {
            String n = f.getName().toLowerCase();
            return f.isFile() && f.canRead() && !n.startsWith(".") && (n.endsWith(".mp4") || n.endsWith(".m4v") || n.endsWith(".mov") || n.endsWith(".webm"));
        });
        if (fs == null) return;
        Arrays.sort(fs);
        to.addAll(Arrays.asList(fs));
    }

    // A black screen playing them in turn. If none of them will play, `none` runs (the drawn show takes over).
    static View player(Context c, Runnable none) {
        final File[] fs = list();
        FrameLayout root = new FrameLayout(c);
        root.setBackgroundColor(Color.BLACK);
        final VideoView v = new VideoView(c);
        root.addView(v, new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT, Gravity.CENTER));
        if (fs.length == 0) { if (none != null) none.run(); return root; }
        final int[] at = { (int) (Math.random() * fs.length) }, failed = { 0 };
        final Runnable play = () -> { v.setVideoPath(fs[at[0]].getAbsolutePath()); v.start(); };
        v.setOnCompletionListener(mp -> { failed[0] = 0; at[0] = (at[0] + 1) % fs.length; play.run(); });
        v.setOnErrorListener((mp, what, extra) -> {
            if (++failed[0] >= fs.length) { if (none != null) none.run(); }
            else { at[0] = (at[0] + 1) % fs.length; play.run(); }
            return true;
        });
        play.run();
        return root;
    }
}
