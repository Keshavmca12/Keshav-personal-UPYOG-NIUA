package org.egov.nationaldashboardingest.utils;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.JsonNodeType;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class JsonProcessorUtil {

    public void enrichKeyNamesInList(JsonNode seedData, List<String> keyNames) {
        seedData.fieldNames().forEachRemaining(keyNames::add);
    }

    public Object convertJsonNodeToNativeType(JsonNode value) {
        if (value.getNodeType() == JsonNodeType.STRING) {
            return value.asText();
        }
        if (value.getNodeType() == JsonNodeType.NUMBER) {
            if (value.numberType() == JsonParser.NumberType.INT) {
                return value.asInt();
            }
            if (value.numberType() == JsonParser.NumberType.LONG) {
                return value.asLong();
            }
            if (value.numberType() == JsonParser.NumberType.DOUBLE) {
                return value.asDouble();
            }
        } else if (value.getNodeType() == JsonNodeType.BOOLEAN) {
            return value.asBoolean();
        }
        return null;
    }

    public void addAppropriateBoxedTypeValueToBaseDocument(ObjectNode baseDocumentStructure, String keyName,
            Object convertedValue) {
        if (convertedValue instanceof Integer intValue) {
            baseDocumentStructure.put(keyName, intValue);
        } else if (convertedValue instanceof Long longValue) {
            baseDocumentStructure.put(keyName, longValue);
        } else if (convertedValue instanceof Double doubleValue) {
            baseDocumentStructure.put(keyName, doubleValue);
        } else if (convertedValue instanceof String stringValue) {
            baseDocumentStructure.put(keyName, stringValue);
        }
    }
}