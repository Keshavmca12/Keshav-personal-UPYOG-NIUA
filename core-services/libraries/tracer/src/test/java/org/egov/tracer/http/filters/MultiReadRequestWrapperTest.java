package org.egov.tracer.http.filters;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

class MultiReadRequestWrapperTest {

    @Test
    void allowsMultipleReadsOfBody() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setContent("hello".getBytes(StandardCharsets.UTF_8));
        MultiReadRequestWrapper wrapper = new MultiReadRequestWrapper(request);

        String first = new String(wrapper.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        String second = new String(wrapper.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        assertEquals("hello", first);
        assertEquals("hello", second);
    }

    @Test
    void readerReturnsSameContent() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setContent("abc".getBytes(StandardCharsets.UTF_8));
        MultiReadRequestWrapper wrapper = new MultiReadRequestWrapper(request);
        BufferedReader reader = wrapper.getReader();
        assertEquals("abc", reader.readLine());
    }

    @Test
    void updateReplacesCachedBytes() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setContent("old".getBytes(StandardCharsets.UTF_8));
        MultiReadRequestWrapper wrapper = new MultiReadRequestWrapper(request);
        wrapper.getInputStream();

        ByteArrayOutputStream updated = new ByteArrayOutputStream();
        updated.write("new".getBytes(StandardCharsets.UTF_8));
        wrapper.update(updated);
        assertEquals("new", new String(wrapper.getInputStream().readAllBytes(), StandardCharsets.UTF_8));
    }
}