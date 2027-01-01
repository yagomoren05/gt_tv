package com.fireframe.home;

import android.graphics.Rect;
import android.widget.ScrollView;

// The list of a menu page. What is focused stays clear of the edges, so the next row always shows,
// and the rows fade out at the edges instead of being cut.
final class MenuScroll extends ScrollView {
    private final int clear;

    MenuScroll(HomeScreen s, int side, int end) {
        super(s.ctx);
        clear = s.px(96);
        setVerticalScrollBarEnabled(false);
        setOverScrollMode(OVER_SCROLL_NEVER);
        setClipToPadding(false);
        setClipChildren(false); // a focused surface and its shadow reach past its row
        setVerticalFadingEdgeEnabled(true);
        setFadingEdgeLength(s.px(48));
        setPadding(s.px(side), s.px(end), s.px(side), s.px(end));
    }

    @Override protected int computeScrollDeltaToGetChildRectOnScreen(Rect r) {
        if (getChildCount() == 0) return 0;
        int y = getScrollY(), h = getHeight(), to = y;
        if (r.bottom > y + h - clear) to = r.bottom - h + clear;
        if (r.top < to + clear) to = r.top - clear;
        int max = Math.max(0, getChildAt(0).getHeight() + getPaddingTop() + getPaddingBottom() - h);
        return Math.max(0, Math.min(max, to)) - y;
    }

    // The fade belongs at the edge of the view: the padding scrolls with the rows.
    @Override protected boolean isPaddingOffsetRequired() { return true; }
    @Override protected int getLeftPaddingOffset() { return -getPaddingLeft(); }
    @Override protected int getRightPaddingOffset() { return getPaddingRight(); }
    @Override protected int getTopPaddingOffset() { return -getPaddingTop(); }
    @Override protected int getBottomPaddingOffset() { return getPaddingBottom(); }
}
