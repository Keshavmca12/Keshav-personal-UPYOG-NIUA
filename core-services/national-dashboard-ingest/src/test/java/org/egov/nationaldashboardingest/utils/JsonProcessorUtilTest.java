package org.egov.nationaldashboardingest.utils;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.BooleanNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(MockitoExtension.class)
class JsonProcessorUtilTest {

    @InjectMocks
    private JsonProcessorUtil jsonProcessorUtil;

  private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void enrichKeyNamesInList() {
        ObjectNode node = objectMapper.createObjectNode();
        node.put("a", 1);
        node.put("b", "x");
        List<String> keys = new ArrayList<>();
        jsonProcessorUtil.enrichKeyNamesInList(node, keys);
        assertEquals(2, keys.size());
        assertTrue(keys.contains("a"));
    }

    @Test
    void convertJsonNodeToNativeTypes() {
        assertEquals("t", jsonProcessorUtil.convertJsonNodeToNativeType(objectMapper.getNodeFactory().textNode("t")));
        assertEquals(5, jsonProcessorUtil.convertJsonNodeToNativeType(objectMapper.getNodeFactory().numberNode(5)));
        assertEquals(5L, jsonProcessorUtil.convertJsonNodeToNativeType(objectMapper.getNodeFactory().numberNode(5L)));
        assertEquals(1.5, jsonProcessorUtil.convertJsonNodeToNativeType(objectMapper.getNodeFactory().numberNode(1.5)));
        assertEquals(true, jsonProcessorUtil.convertJsonNodeToNativeType(BooleanNode.TRUE));
        assertNull(jsonProcessorUtil.convertJsonNodeToNativeType(objectMapper.createObjectNode()));
    }

    @Test
    void addAppropriateBoxedTypeValueToBaseDocument() {
        ObjectNode doc = objectMapper.createObjectNode();
        jsonProcessorUtil.addAppropriateBoxedTypeValueToBaseDocument(doc, "i", 1);
        jsonProcessorUtil.addAppropriateBoxedTypeValueToBaseDocument(doc, "l", 2L);
        jsonProcessorUtil.addAppropriateBoxedTypeValueToBaseDocument(doc, "d", 3.3);
        jsonProcessorUtil.addAppropriateBoxedTypeValueToBaseDocument(doc, "s", "v");
        assertEquals(1, doc.get("i").asInt());
        assertEquals("v", doc.get("s").asText());
    }
}