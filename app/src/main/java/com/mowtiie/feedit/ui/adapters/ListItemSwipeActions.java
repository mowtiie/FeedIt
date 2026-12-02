package com.mowtiie.feedit.ui.adapters;

import android.view.Gravity;
import android.view.View;

import com.google.android.material.listitem.ListItemCardView;
import com.google.android.material.listitem.ListItemLayout;
import com.google.android.material.listitem.RevealableListItem;
import com.google.android.material.listitem.SwipeableListItem;

import java.util.HashMap;
import java.util.Map;

/**
 * Wires an M3 swipeable list item: each reveal layout gets an action that runs when its button is
 * tapped or when the item is swiped all the way toward it. Actions get a callback that slides the
 * item back closed (call it when the action is cancelled or done).
 */
final class ListItemSwipeActions {

    interface Action {
        void run(Runnable close);
    }

    private final ListItemLayout layout;
    private final Map<View, Action> actionsByReveal = new HashMap<>();
    private final Map<View, Integer> gravityByReveal = new HashMap<>();

    ListItemSwipeActions(ListItemLayout layout, ListItemCardView card) {
        this.layout = layout;
        card.addSwipeCallback(new ListItemCardView.SwipeCallback() {
            @Override
            public void onSwipe(int swipeOffset) {
            }

            @Override
            public <T extends View & RevealableListItem> void onSwipeStateChanged(int newState, T revealableItem, int gravity) {
                if (newState == SwipeableListItem.STATE_SWIPE_PRIMARY_ACTION && revealableItem != null) {
                    run(revealableItem);
                }
            }
        });
    }

    /** @param gravity {@link Gravity#START} for the layout revealed by swiping right, END for left */
    void add(View reveal, View button, int gravity, Action action) {
        actionsByReveal.put(reveal, action);
        gravityByReveal.put(reveal, gravity);
        button.setOnClickListener(v -> run(reveal));
    }

    /** Snaps the item closed without animating; call when a recycled view is bound to a new item. */
    void resetClosed() {
        if (!gravityByReveal.isEmpty()) {
            int anyGravity = gravityByReveal.values().iterator().next();
            layout.setSwipeState(SwipeableListItem.STATE_CLOSED, anyGravity, false);
        }
    }

    private void run(View reveal) {
        Action action = actionsByReveal.get(reveal);
        Integer gravity = gravityByReveal.get(reveal);
        if (action == null || gravity == null) {
            return;
        }
        action.run(() -> layout.setSwipeState(SwipeableListItem.STATE_CLOSED, gravity, true));
    }
}
