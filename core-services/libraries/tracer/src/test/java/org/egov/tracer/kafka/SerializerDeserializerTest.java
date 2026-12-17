package org.egov.tracer.kafka;

import org.apache.kafka.common.serialization.Serializer;
import org.egov.tracer.kafka.deserializer.HashMapDeserializer;
import org.egov.tracer.kafka.deserializer.ISTTimeZoneHashMapDeserializer;
import org.egov.tracer.kafka.serializer.ISTTimeZoneJsonSerializer;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class SerializerDeserializerTest {

    @Test
    void hashMapDeserializerRoundTrip() {
        HashMapDeserializer deserializer = new HashMapDeserializer();
        byte[] bytes = "{\"a\":1}".getBytes(StandardCharsets.UTF_8);
        Map<String, Object> map = deserializer.deserialize("topic", bytes);
        assertEquals(1, ((Number) map.get("a")).intValue());
    }

    @Test
    void istTimeZoneSerializerProducesBytes() {
        Serializer<HashMap<String, Object>> serializer = new ISTTimeZoneJsonSerializer();
        HashMap<String, Object> map = new HashMap<>();
        map.put("x", "y");
        byte[] bytes = serializer.serialize("topic", map);
        assertTrue(bytes.length > 0);
    }

    @Test
    void istTimeZoneHashMapDeserializerReadsPayload() {
        ISTTimeZoneHashMapDeserializer deserializer = new ISTTimeZoneHashMapDeserializer();
        byte[] bytes = "{\"z\":2}".getBytes(StandardCharsets.UTF_8);
        Map<String, Object> map = deserializer.deserialize("topic", bytes);
        assertEquals(2, ((Number) map.get("z")).intValue());
    }
}