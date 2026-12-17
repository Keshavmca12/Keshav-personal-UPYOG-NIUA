package org.upyog.family.util;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FamilyJsonConverterTest {

    private final FamilyJsonConverter converter = new FamilyJsonConverter(new ObjectMapper());

    @Test
    @DisplayName("convertToJsonString should serialize objects and pass through strings")
    void convertToJsonString() {
        assertNull(converter.convertToJsonString(null));
        assertEquals("already-json", converter.convertToJsonString("already-json"));
        String json = converter.convertToJsonString(Map.of("a", 1));
        assertTrue(json.contains("\"a\":1"));
    }

    @Test
    @DisplayName("parseJson should parse valid JSON and tolerate blank or invalid input")
    void parseJson() {
        assertNull(converter.parseJson(null));
        assertNull(converter.parseJson("   "));
        Object tree = converter.parseJson("{\"x\":true}");
        assertTrue(tree.toString().contains("x"));
        assertNull(converter.parseJson("{not-json"));
    }
}