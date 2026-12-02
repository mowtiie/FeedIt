package com.mowtiie.feedit.sync;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import androidx.core.app.NotificationManagerCompat;

import com.mowtiie.feedit.data.FeedRepository;

/** Handles the notification's Mark read action. Open goes through NotificationOpenActivity. */
public class NotificationActionReceiver extends BroadcastReceiver {

    public static final String ACTION_MARK_READ = "com.mowtiie.feedit.action.MARK_READ";

    public static final String EXTRA_ARTICLE_ID = "extra_article_id";
    public static final String EXTRA_NOTIFICATION_ID = "extra_notification_id";

    @Override
    public void onReceive(Context context, Intent intent) {
        long articleId = intent.getLongExtra(EXTRA_ARTICLE_ID, -1L);
        if (articleId == -1L) {
            return;
        }

        FeedRepository.getInstance(context).setArticleRead(articleId, true);

        int notificationId = intent.getIntExtra(EXTRA_NOTIFICATION_ID, -1);
        if (notificationId != -1) {
            NotificationManagerCompat.from(context).cancel(notificationId);
        }
    }
}
