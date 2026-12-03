package com.mowtiie.feedit.ui.viewmodel;

import static org.junit.Assert.assertEquals;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

@RunWith(RobolectricTestRunner.class)
@Config(application = android.app.Application.class)
public class ArticleHtmlTest {

    private static String text(String html) {
        return ArticleViewModel.toSpanned(html, null).toString();
    }

    @Test
    public void blocksAreSeparatedByABlankLine() {
        assertEquals("Heading\n\nFirst\n\nSecond", text("<h2>Heading</h2><p>First</p><p>Second</p>"));
    }

    @Test
    public void listItemsStayTogether() {
        assertEquals("Intro\n\none\ntwo\n\nAfter",
                text("<p>Intro</p><ul><li>one</li><li>two</li></ul><p>After</p>"));
    }
}
