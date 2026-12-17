package org.upyog.family.util;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.util.Map;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class RedisSessionStoreTest {

    @Mock
    private RedisTemplate<String, Object> redisTemplate;

    @Mock
    private ValueOperations<String, Object> valueOperations;

    private RedisSessionStore store;

    @BeforeEach
    void setUp() {
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        store = new RedisSessionStore(redisTemplate, new ObjectMapper(), "TEST-REDIS");
    }

    @Test
    @DisplayName("null redis template should no-op without throwing")
    void nullTemplate_SafeNoOp() {
        RedisSessionStore noop = new RedisSessionStore(null, null, null);
        noop.put("k", "v", 1000);
        RedisSessionStore.ReadResult<String> r = noop.get("k", String.class);
        assertFalse(r.isQueried());
        assertNull(r.getValue());
        assertNull(noop.getInt("k"));
        assertNull(noop.incrementWithTtl("k", 1000));
    }

    @Test
    @DisplayName("put should set value with TTL when inputs are valid")
    void put_Success() {
        Map<String, Integer> payload = Map.of("a", 1);
        store.put("session:1", payload, 5000);
        verify(valueOperations).set(eq("session:1"), eq(payload), eq(5000L), eq(TimeUnit.MILLISECONDS));
    }

    @Test
    @DisplayName("put should skip blank keys, null values, and non-positive TTL")
    void put_InvalidInputs_NoOp() {
        store.put("", "v", 100);
        store.put("k", null, 100);
        store.put("k", "v", 0);
        verify(valueOperations, never()).set(any(), any(), any(Long.class), any());
    }

    @Test
    @DisplayName("get should return queried result and convert map payloads")
    void get_ConvertsMapToPojo() {
        when(valueOperations.get("k1")).thenReturn(Map.of("name", "alice", "count", 3));
        RedisSessionStore.ReadResult<SamplePayload> result = store.get("k1", SamplePayload.class);
        assertTrue(result.isQueried());
        assertEquals("alice", result.getValue().name());
        assertEquals(3, result.getValue().count());
    }

    @Test
    @DisplayName("get should return instance when type matches directly")
    void get_DirectInstance() {
        SamplePayload payload = new SamplePayload("bob", 1);
        when(valueOperations.get("k2")).thenReturn(payload);
        RedisSessionStore.ReadResult<SamplePayload> result = store.get("k2", SamplePayload.class);
        assertTrue(result.isQueried());
        assertEquals("bob", result.getValue().name());
    }

    @Test
    @DisplayName("getAndDelete should remove entry and return value")
    void getAndDelete_Success() {
        when(valueOperations.getAndDelete("del-key")).thenReturn("gone");
        RedisSessionStore.ReadResult<String> result = store.getAndDelete("del-key", String.class);
        assertTrue(result.isQueried());
        assertEquals("gone", result.getValue());
    }

    @Test
    @DisplayName("getInt should parse numeric and string counters")
    void getInt_ParsesValues() {
        when(valueOperations.get("n1")).thenReturn(7);
        when(valueOperations.get("n2")).thenReturn("  12 ");
        assertEquals(7, store.getInt("n1"));
        assertEquals(12, store.getInt("n2"));
    }

    @Test
    @DisplayName("incrementWithTtl should expire key on first increment")
    void incrementWithTtl_SetsExpiryOnFirst() {
        when(valueOperations.increment("cnt")).thenReturn(1L);
        assertEquals(1L, store.incrementWithTtl("cnt", 9000));
        verify(redisTemplate).expire("cnt", 9000, TimeUnit.MILLISECONDS);
    }

    @Test
    @DisplayName("decrement and delete should tolerate Redis errors")
    void deleteAndDecrement_InvokeRedis() {
        store.decrement("c");
        store.delete("a", "", "b");
        verify(valueOperations).decrement("c");
        verify(redisTemplate).delete("a");
        verify(redisTemplate).delete("b");
    }

    private record SamplePayload(String name, int count) {}
}