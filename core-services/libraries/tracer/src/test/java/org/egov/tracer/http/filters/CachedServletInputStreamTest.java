package org.egov.tracer.http.filters;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

class CachedServletInputStreamTest {

    @Test
    void readListenerAndReadState() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setContent("abc".getBytes(StandardCharsets.UTF_8));
        MultiReadRequestWrapper wrapper = new MultiReadRequestWrapper(request);
        MultiReadRequestWrapper.CachedServletInputStream stream =
                (MultiReadRequestWrapper.CachedServletInputStream) wrapper.getInputStream();
        assertTrue(stream.isReady());
        assertEquals('a', stream.read());
        stream.setReadListener(null);
        assertEquals('b', stream.read());
    }
}