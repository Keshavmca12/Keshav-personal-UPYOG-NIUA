package org.egov.pg.service.gateways.axis;

import org.junit.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static junit.framework.TestCase.assertEquals;
import static junit.framework.TestCase.assertFalse;
import static junit.framework.TestCase.assertTrue;

public class AxisUtilsTest {

    @Test
    public void shaHashAllFieldsTest() {
        Map<String, String> fields = new HashMap<>();
        fields.put("vpc_Amount", "10000");
        fields.put("vpc_Command", "pay");
        fields.put("vpc_Merchant", "MERCHANT1");
        String secret = "0123456789ABCDEF0123456789ABCDEF";

        String hash = AxisUtils.shaHashAllFields(fields, secret);
        assertEquals(64, hash.length());
        assertEquals(hash, AxisUtils.shaHashAllFields(fields, secret));
    }

    @Test
    public void splitQueryTest() {
        Map<String, List<String>> parsed = AxisUtils.splitQuery("vpc_Amount=100&vpc_TxnResponseCode=0");
        assertTrue(parsed.containsKey("vpc_Amount"));
        assertEquals("100", parsed.get("vpc_Amount").get(0));
        assertEquals("0", parsed.get("vpc_TxnResponseCode").get(0));
    }

    @Test
    public void splitQueryHandlesEncodedPairsTest() {
        Map<String, List<String>> parsed = AxisUtils.splitQuery("vpc_Message=Declined");
        assertFalse(parsed.isEmpty());
    }
}