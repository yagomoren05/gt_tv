package com.fireframe.home;

import android.content.Context;
import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.VideoView;

import java.io.File;
import java.util.Arrays;

// Your own videos as the screensaver: "fireframe.sh videos" copies them to the TV, and here they play one after
// the other, round and round, starting with a random one. Without any, the drawn show plays as before.
final class Videos {
    static final String DIR = "/data/local/tmp/fireframe-videos";

    static File[] list() {
        File[] fs = new File(DIR).listFiles(f -> {
            String n = f.getName().toLowerCase();
            return f.isFile() && f.canRead() && (n.endsWith(".mp4") || n.endsWith(".m4v") || n.endsWith(".mov") || n.endsWith(".webm"));
        });
        if (fs == null) return new File[0];
        Arrays.sort(fs);
        return fs;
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
