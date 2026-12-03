package com.mowtiie.feedit.ui.viewmodel;

import static org.junit.Assert.assertEquals;

import android.text.Spanned;
import android.text.style.BulletSpan;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

@RunWith(RobolectricTestRunner.class)
@Config(application = android.app.Application.class)
public class ArticleHtmlTest {

    private static String text(String html) {
        return ArticleViewModel.toSpanned(html, null, 20).toString();
    }

    @Test
    public void blocksAreSeparatedByABlankLine() {
        assertEquals("Heading\n\nFirst\n\nSecond", text("<h2>Heading</h2><p>First</p><p>Second</p>"));
    }

    @Test
    public void bulletsGetTheWiderGap() {
        Spanned list = ArticleViewModel.toSpanned("<ul><li>one</li><li>two</li></ul>", null, 20);
        BulletSpan[] bullets = list.getSpans(0, list.length(), BulletSpan.class);

        assertEquals(2, bullets.length);
        assertEquals(20, bullets[0].getGapWidth());
        assertEquals(20, bullets[1].getGapWidth());
    }

    @Test
    public void listItemsStayTogether() {
        assertEquals("Intro\n\none\ntwo\n\nAfter",
                text("<p>Intro</p><ul><li>one</li><li>two</li></ul><p>After</p>"));
    }
}
