package com.mowtiie.feedit.util;

import android.annotation.SuppressLint;
import android.content.Context;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.ViewConfiguration;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

/**
 * Pull-to-refresh that stays out of the way of sideways row swipes. The first movement past the
 * touch slop decides the gesture: mostly horizontal means the list rows own it, anything else is
 * left to the normal pull. It also needs a longer pull than the default before it refreshes, so a
 * slightly downward drift during a row swipe can't start a sync.
 */
public class DirectionAwareSwipeRefreshLayout extends SwipeRefreshLayout {

    private static final int TRIGGER_DISTANCE_DP = 96;

    private final int touchSlop;
    private float downX;
    private float downY;
    private boolean directionDecided;
    private boolean horizontalGesture;

    public DirectionAwareSwipeRefreshLayout(@NonNull Context context) {
        this(context, null);
    }

    public DirectionAwareSwipeRefreshLayout(@NonNull Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        touchSlop = ViewConfiguration.get(context).getScaledTouchSlop();
        setDistanceToTriggerSync((int) (TRIGGER_DISTANCE_DP * context.getResources().getDisplayMetrics().density));
    }

    @Override
    public boolean onInterceptTouchEvent(MotionEvent ev) {
        switch (ev.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                downX = ev.getX();
                downY = ev.getY();
                directionDecided = false;
                horizontalGesture = false;
                break;
            case MotionEvent.ACTION_MOVE:
                decideDirection(ev);
                if (horizontalGesture) {
                    return false;
                }
                break;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                resetDirection();
                break;
            default:
                break;
        }
        return super.onInterceptTouchEvent(ev);
    }

    @SuppressLint("ClickableViewAccessibility") // only filters gestures; the view itself isn't clickable
    @Override
    public boolean onTouchEvent(MotionEvent ev) {
        int action = ev.getActionMasked();
        if (action == MotionEvent.ACTION_MOVE) {
            decideDirection(ev);
            if (horizontalGesture) {
                return false;
            }
        }
        boolean handled = super.onTouchEvent(ev);
        if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
            resetDirection();
        }
        return handled;
    }

    private void decideDirection(MotionEvent ev) {
        if (directionDecided) {
            return;
        }
        float dx = Math.abs(ev.getX() - downX);
        float dy = Math.abs(ev.getY() - downY);
        if (dx > touchSlop || dy > touchSlop) {
            directionDecided = true;
            horizontalGesture = dx > dy;
        }
    }

    private void resetDirection() {
        directionDecided = false;
        horizontalGesture = false;
    }
}
