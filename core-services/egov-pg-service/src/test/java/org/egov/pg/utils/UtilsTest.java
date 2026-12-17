package org.egov.pg.utils;

import org.junit.Test;

import static junit.framework.TestCase.assertEquals;

public class UtilsTest {

    @Test
    public void formatAmtAsRupeeTest() {
        assertEquals("100.00", Utils.formatAmtAsRupee("100"));
        assertEquals("0.50", Utils.formatAmtAsRupee("0.5"));
    }

    @Test
    public void formatAmtAsPaiseTest() {
        assertEquals("10000", Utils.formatAmtAsPaise("100"));
        assertEquals("50", Utils.formatAmtAsPaise("0.5"));
    }

    @Test
    public void convertPaiseToRupeeTest() {
        assertEquals("100.00", Utils.convertPaiseToRupee("10000"));
        assertEquals("1.23", Utils.convertPaiseToRupee("123"));
    }
}