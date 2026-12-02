package com.mowtiie.feedit.ui.activities;

import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.Toast;

import androidx.core.app.NotificationManagerCompat;
import androidx.core.app.TaskStackBuilder;
import androidx.lifecycle.ViewModelProvider;

import com.mowtiie.feedit.R;
import com.mowtiie.feedit.model.Feed;
import com.mowtiie.feedit.ui.viewmodel.NotificationOpenViewModel;

/**
 * Invisible entry point for the notification's Open action and body tap. Android 12+ blocks
 * activity launches from a broadcast receiver started by a notification, so the PendingIntent
 * targets this activity instead; it opens the article and finishes straight away.
 */
public class NotificationOpenActivity extends FeedItActivity {

    private static final String EXTRA_ARTICLE_ID = "extra_article_id";
    private static final String EXTRA_ARTICLE_LINK = "extra_article_link";
    private static final String EXTRA_OPEN_MODE = "extra_open_mode";
    private static final String EXTRA_NOTIFICATION_ID = "extra_notification_id";

    public static Intent newIntent(Context context, long articleId, String link, int openMode, int notificationId) {
        Intent intent = new Intent(context, NotificationOpenActivity.class);
        intent.putExtra(EXTRA_ARTICLE_ID, articleId);
        intent.putExtra(EXTRA_ARTICLE_LINK, link);
        intent.putExtra(EXTRA_OPEN_MODE, openMode);
        intent.putExtra(EXTRA_NOTIFICATION_ID, notificationId);
        return intent;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        Intent source = getIntent();
        long articleId = source.getLongExtra(EXTRA_ARTICLE_ID, -1L);
        if (articleId != -1L && open(source, articleId)) {
            new ViewModelProvider(this).get(NotificationOpenViewModel.class).markRead(articleId);
            int notificationId = source.getIntExtra(EXTRA_NOTIFICATION_ID, -1);
            if (notificationId != -1) {
                NotificationManagerCompat.from(this).cancel(notificationId);
            }
        }
        finish();
    }

    private boolean open(Intent source, long articleId) {
        int openMode = source.getIntExtra(EXTRA_OPEN_MODE, Feed.OPEN_MODE_IN_APP);
        String link = source.getStringExtra(EXTRA_ARTICLE_LINK);
        try {
            if (openMode == Feed.OPEN_MODE_BROWSER && link != null) {
                startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(link)));
            } else {
                Intent detail = new Intent(this, ArticleDetailActivity.class);
                detail.putExtra(ArticleDetailActivity.EXTRA_ARTICLE_ID, articleId);
                TaskStackBuilder.create(this).addNextIntentWithParentStack(detail).startActivities();
            }
            return true;
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, R.string.toast_no_browser, Toast.LENGTH_SHORT).show();
            return false;
        }
    }
}
