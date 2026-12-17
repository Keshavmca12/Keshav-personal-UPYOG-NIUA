package org.egov.pg.service.gateways.nttdata;

import org.junit.Test;

import static junit.framework.TestCase.assertEquals;
import static junit.framework.TestCase.assertNotNull;

public class AtomSignatureTest {

    @Test
    public void generateSignatureTest() {
        String signature = AtomSignature.generateSignature("KEY123", "317156Test@123PG_TXN_001100INRTXNVERIFICATION");
        assertNotNull(signature);
        assertEquals(signature, AtomSignature.generateSignature("KEY123", "317156Test@123PG_TXN_001100INRTXNVERIFICATION"));
    }

    @Test
    public void byteToHexStringTest() {
        assertEquals("00ff", AtomSignature.byteToHexString(new byte[]{0, (byte) 255}));
    }
}