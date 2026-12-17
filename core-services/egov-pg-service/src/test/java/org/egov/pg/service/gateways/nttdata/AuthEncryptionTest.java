package org.egov.pg.service.gateways.nttdata;

import org.junit.Test;

import static junit.framework.TestCase.assertEquals;
import static junit.framework.TestCase.assertNotNull;
import static junit.framework.TestCase.assertNull;

public class AuthEncryptionTest {

    private static final String KEY = "A4476C2062FFA58980DC8F79EB6A799E";

    @Test
    public void roundTripViaStaticHelpersTest() {
        String plain = "{\"atomTokenId\":\"TOKEN1\"}";
        String encrypted = AuthEncryption.getAuthEncrypted(plain, KEY);
        assertNotNull(encrypted);
        assertEquals(plain, AuthEncryption.getAuthDecrypted(encrypted, KEY));
    }

    @Test
    public void getAuthDecryptedInvalidReturnsNullTest() {
        assertNull(AuthEncryption.getAuthDecrypted("not-valid-hex-data", KEY));
    }

    @Test
    public void instanceEncryptDecryptTest() throws Exception {
        AuthEncryption authEncryption = new AuthEncryption();
        String salt = AuthEncryption.random(16);
        String iv = AuthEncryption.random(16);
        String encrypted = authEncryption.encrypt(salt, iv, "payload");
        assertEquals("payload", authEncryption.decrypt(salt, iv, encrypted));
    }

    @Test
    public void getDecryptedDataReplacesSpacesTest() throws Exception {
        AuthEncryption authEncryption = new AuthEncryption();
        String salt = AuthEncryption.random(16);
        String iv = AuthEncryption.random(16);
        String encrypted = authEncryption.encrypt(salt, iv, "x");
        String withSpaces = encrypted.replace("+", " ");
        assertEquals("x", authEncryption.getDecryptedData(withSpaces, salt, iv));
    }

    @Test
    public void utilityMethodsTest() {
        byte[] raw = new byte[]{1, 2, 3};
        String b64 = AuthEncryption.base64(raw);
        assertNotNull(AuthEncryption.base64(b64));
        String hex = AuthEncryption.hex(raw);
        assertEquals(3, AuthEncryption.hex(hex).length);
        assertNotNull(AuthEncryption.random(8));
    }
}