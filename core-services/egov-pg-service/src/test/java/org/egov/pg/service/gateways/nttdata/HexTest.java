package org.egov.pg.service.gateways.nttdata;

import org.junit.Test;

import static junit.framework.TestCase.assertEquals;
import static junit.framework.TestCase.assertNotNull;

public class HexTest {

    @Test
    public void encodeAndDecodeHexTest() {
        byte[] original = new byte[]{1, 2, (byte) 255};
        char[] encoded = Hex.encodeHex(original);
        byte[] decoded = Hex.decodeHex(encoded);
        assertEquals(3, decoded.length);
        assertEquals(1, decoded[0]);
    }

    @Test
    public void encodeHexStringTest() {
        assertEquals("6869", Hex.encodeHexString("hi".getBytes()));
    }

    @Test
    public void instanceMethodsTest() throws Exception {
        Hex hex = new Hex();
        assertNotNull(hex.encode("ab".getBytes()));
        assertNotNull(hex.decode("ab".getBytes()));
        assertEquals(Hex.DEFAULT_CHARSET_NAME, hex.getCharsetName());
    }
}