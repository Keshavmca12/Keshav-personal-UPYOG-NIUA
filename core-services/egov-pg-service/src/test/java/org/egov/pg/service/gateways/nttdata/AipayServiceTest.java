package org.egov.pg.service.gateways.nttdata;

import org.junit.Test;

import static junit.framework.TestCase.assertEquals;
import static junit.framework.TestCase.assertNotNull;

public class AipayServiceTest {

    @Test
    public void getAtomTokenIdHandlesUnreachableHostTest() {
        String result = AipayService.getAtomTokenId("317156", "enc", "http://127.0.0.1:1/");
        assertEquals("", result);
    }

    @Test
    public void getTransactionStatusHandlesUnreachableHostTest() {
        String result = AipayService.getTransactionStatus("317156", "enc", "http://127.0.0.1:1/");
        assertEquals("", result);
    }

    @Test
    public void getCertificateSkippedRestObjectTest() throws Exception {
        assertNotNull(AipayService.getCertificateSkippedRestObject());
    }
}