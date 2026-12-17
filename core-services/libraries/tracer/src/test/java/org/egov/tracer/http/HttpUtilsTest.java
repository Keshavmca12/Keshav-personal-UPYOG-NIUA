package org.egov.tracer.http;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;

import static org.junit.jupiter.api.Assertions.*;

class HttpUtilsTest {

    @Test
    void treatsMissingHeaderAsInterServiceCall() {
        assertTrue(HttpUtils.isInterServiceCall(new HttpHeaders()));
    }

    @Test
    void treatsPassThroughTrueAsNotInterServiceCall() {
        HttpHeaders headers = new HttpHeaders();
        headers.add("x-pass-through-gateway", "true");
        assertFalse(HttpUtils.isInterServiceCall(headers));
    }

    @Test
    void treatsPassThroughFalseAsInterServiceCall() {
        HttpHeaders headers = new HttpHeaders();
        headers.add("x-pass-through-gateway", "false");
        assertTrue(HttpUtils.isInterServiceCall(headers));
    }
}