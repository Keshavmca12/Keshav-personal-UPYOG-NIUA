package org.egov.pg.service.gateways.paygov;

import org.egov.tracer.model.CustomException;
import org.junit.Test;

import java.util.List;
import java.util.Map;

import static junit.framework.TestCase.assertEquals;
import static junit.framework.TestCase.assertFalse;

public class PayGovUtilsTest {

    @Test
    public void generateAndValidateChecksumTest() {
        String message = "0100|MERCHANT|SERVICE|ORDER1";
        String secret = "secretKey";
        String checksum = PayGovUtils.generateCRC32Checksum(message, secret);
        String payload = message + "|" + checksum;
        PayGovUtils.validateTransaction(payload, secret);
    }

    @Test(expected = CustomException.class)
    public void validateTransactionFailsForTamperedChecksumTest() {
        PayGovUtils.validateTransaction("0100|MERCHANT|12345", "secretKey");
    }

    @Test
    public void splitQueryTest() {
        Map<String, List<String>> query = PayGovUtils.splitQuery("orderId=1&status=ok");
        assertFalse(query.isEmpty());
        assertEquals("1", query.get("orderId").get(0));
    }
}