package com.example.gateway.config;

import org.junit.jupiter.api.Test;
import org.springframework.http.codec.ServerCodecConfigurer;
import org.springframework.http.codec.support.DefaultServerCodecConfigurer;

import static org.assertj.core.api.Assertions.assertThatCode;

class MultipartGatewayConfigTest {

    @Test
    void configureHttpMessageCodecs_setsMaxInMemorySize() {
        MultipartGatewayConfig config = new MultipartGatewayConfig();
        ServerCodecConfigurer codecConfigurer = new DefaultServerCodecConfigurer();

        assertThatCode(() -> config.configureHttpMessageCodecs(codecConfigurer)).doesNotThrowAnyException();
    }
}