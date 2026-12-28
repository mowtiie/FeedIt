package com.mowtiie.feedit.util;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class BadgeTextTest {

    @Test
    public void format_showsCountsUpToThreeDigits() {
        assertEquals("1", BadgeText.format(1));
        assertEquals("999", BadgeText.format(999));
    }

    @Test
    public void format_capsLargerCounts() {
        assertEquals("999+", BadgeText.format(1000));
        assertEquals("999+", BadgeText.format(12345));
    }
}
