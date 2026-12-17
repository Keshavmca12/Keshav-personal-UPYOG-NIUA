package org.upyog.family.util;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AadhaarNumberUtilsTest {

    @Test
    @DisplayName("isValidVerhoeff should reject non-digit characters")
    void isValidVerhoeff_RejectsNonDigits() {
        assertFalse(AadhaarNumberUtils.isValidVerhoeff("23456789012X"));
        assertFalse(AadhaarNumberUtils.isValidVerhoeff(""));
        assertFalse(AadhaarNumberUtils.isValidVerhoeff(null));
    }

    @Test
    @DisplayName("normalizeToTwelveDigits should reject masked 12-char values")
    void normalize_RejectsMaskedPrefix() {
        assertNull(AadhaarNumberUtils.normalizeToTwelveDigits("XXXXXXXX1458"));
    }

    @Test
    @DisplayName("normalizeToTwelveDigits should accept separator-formatted valid UIDAI numbers")
    void normalize_AcceptsFormattedValidNumber() {
        assertTrue(AadhaarNumberUtils.isValidUidaiAadhaar("9551-3224-9459"));
        assertTrue(AadhaarNumberUtils.isValidUidaiAadhaar("955132249459"));
    }
}