package com.mowtiie.feedit.util;

import static org.junit.Assert.assertEquals;

import android.view.MotionEvent;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

@RunWith(RobolectricTestRunner.class)
@Config(application = android.app.Application.class)
public class HorizontalSwipeDetectorTest {

    private final HorizontalSwipeDetector detector = new HorizontalSwipeDetector(1f);

    private int gesture(float toX, float toY, long durationMs) {
        detector.onTouchEvent(MotionEvent.obtain(0, 0, MotionEvent.ACTION_DOWN, 300, 300, 0));
        return detector.onTouchEvent(MotionEvent.obtain(0, durationMs, MotionEvent.ACTION_UP, toX, toY, 0));
    }

    @Test
    public void quickSidewaysSwipesReportTheirDirection() {
        assertEquals(-1, gesture(100, 330, 150));
        assertEquals(1, gesture(500, 270, 150));
    }

    @Test
    public void shortSlantedAndSlowGesturesDoNotCount() {
        assertEquals(0, gesture(250, 300, 150));
        assertEquals(0, gesture(150, 450, 150));
        assertEquals(0, gesture(100, 300, 900));
    }

    @Test
    public void aSecondFingerCancelsTheSwipe() {
        detector.onTouchEvent(MotionEvent.obtain(0, 0, MotionEvent.ACTION_DOWN, 300, 300, 0));
        detector.onTouchEvent(MotionEvent.obtain(0, 20, MotionEvent.ACTION_POINTER_DOWN, 300, 300, 0));

        assertEquals(0, detector.onTouchEvent(MotionEvent.obtain(0, 150, MotionEvent.ACTION_UP, 100, 300, 0)));
    }
}
