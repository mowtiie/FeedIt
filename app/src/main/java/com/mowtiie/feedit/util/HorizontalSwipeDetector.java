package com.mowtiie.feedit.util;

import android.view.MotionEvent;

/**
 * Recognises a quick, mostly sideways swipe from a stream of touch events. It is strict on purpose,
 * so that scrolling at a slant, slow drags and two-finger gestures don't count.
 */
public class HorizontalSwipeDetector {

    private static final int MIN_DISTANCE_DP = 96;
    private static final long MAX_DURATION_MS = 500L;
    /** How many times further sideways than up or down the finger has to travel. */
    private static final float MIN_SLOPE = 2f;

    private final float minDistancePx;
    private float downX;
    private float downY;
    private boolean tracking;

    public HorizontalSwipeDetector(float density) {
        minDistancePx = MIN_DISTANCE_DP * density;
    }

    /**
     * Feed it every event. On the lift that completes a swipe it returns -1 (finger moved left)
     * or 1 (moved right); otherwise 0.
     */
    public int onTouchEvent(MotionEvent event) {
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                downX = event.getX();
                downY = event.getY();
                tracking = true;
                return 0;
            case MotionEvent.ACTION_POINTER_DOWN:
            case MotionEvent.ACTION_CANCEL:
                tracking = false;
                return 0;
            case MotionEvent.ACTION_UP:
                if (!tracking) {
                    return 0;
                }
                tracking = false;
                float dx = event.getX() - downX;
                float dy = event.getY() - downY;
                if (event.getEventTime() - event.getDownTime() > MAX_DURATION_MS
                        || Math.abs(dx) < minDistancePx
                        || Math.abs(dx) < MIN_SLOPE * Math.abs(dy)) {
                    return 0;
                }
                return dx < 0 ? -1 : 1;
            default:
                return 0;
        }
    }
}
