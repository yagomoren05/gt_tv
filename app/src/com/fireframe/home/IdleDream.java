package com.fireframe.home;

import android.service.dreams.DreamService;

// The system screensaver. Android starts this on its own when the TV has sat idle, in place of Amazon's
// photo slideshow, and any key ends it. It plays your videos if there are any (see Videos), otherwise the
// same show as the idle screen, entered at a random point.
public class IdleDream extends DreamService {
    @Override public void onAttachedToWindow() {
        super.onAttachedToWindow();
        setInteractive(false);
        setFullscreen(true);
        setScreenBright(true);
        final IdleActivity.Show show = new IdleActivity.Show(this, (float) (Math.random() * IdleActivity.LOOP));
        // your own videos, when "fireframe.sh videos" has put some on the TV; the drawn show otherwise
        if (Videos.list().length > 0) setContentView(Videos.player(this, () -> setContentView(show)));
        else setContentView(show);
    }
}
