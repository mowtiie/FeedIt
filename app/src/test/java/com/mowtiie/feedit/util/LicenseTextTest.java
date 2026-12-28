package com.mowtiie.feedit.util;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class LicenseTextTest {

    @Test
    public void reflow_joinsWrappedParagraphLines() {
        String text = "  The GNU General Public License is a free, copyleft license for\n"
                + "software and other kinds of works.\n"
                + "\n"
                + "  The licenses for most software and other practical works are designed\n"
                + "to take away your freedom.";

        assertEquals("The GNU General Public License is a free, copyleft license for "
                        + "software and other kinds of works.\n"
                        + "\n"
                        + "The licenses for most software and other practical works are designed "
                        + "to take away your freedom.",
                LicenseText.reflow(text));
    }

    @Test
    public void reflow_doesNotJoinAfterABracketedAddress() {
        String text = " Copyright (C) 2007 Free Software Foundation, Inc. <https://fsf.org/>\n"
                + " Everyone is permitted to copy and distribute verbatim copies";

        assertEquals("Copyright (C) 2007 Free Software Foundation, Inc. <https://fsf.org/>\n"
                        + "Everyone is permitted to copy and distribute verbatim copies",
                LicenseText.reflow(text));
    }

    @Test
    public void reflow_keepsHeadingsAndShortLinesApart() {
        String text = "                    GNU GENERAL PUBLIC LICENSE\r\n"
                + "                       Version 3, 29 June 2007\r\n"
                + "\r\n"
                + "    <one line to give the program's name>\r\n"
                + "    Copyright (C) <year>  <name of author>\r\n";

        assertEquals("GNU GENERAL PUBLIC LICENSE\n"
                        + "Version 3, 29 June 2007\n"
                        + "\n"
                        + "<one line to give the program's name>\n"
                        + "Copyright (C) <year>  <name of author>",
                LicenseText.reflow(text));
    }
}
