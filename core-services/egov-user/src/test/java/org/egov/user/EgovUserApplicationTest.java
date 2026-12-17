package org.egov.user;

import org.junit.jupiter.api.Test;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import static org.junit.jupiter.api.Assertions.*;

class EgovUserApplicationTest {

    private EgovUserApplication app() {
        EgovUserApplication app = new EgovUserApplication();
        ReflectionTestUtils.setField(app, "timeZone", "UTC");
        ReflectionTestUtils.setField(app, "host", "127.0.0.1");
        app.initialize();
        return app;
    }

    @Test
    void beans() {
        EgovUserApplication app = app();
        assertNotNull(app.passwordEncoder());
        assertNotNull(app.objectMapper());
    }

    @Test
    void webMvcConfigurer() {
        WebMvcConfigurer configurer = app().webMvcConfigurerAdapter();
        assertNotNull(configurer);
    }

    @Test
    void jacksonConverter() {
        MappingJackson2HttpMessageConverter converter = app().jacksonConverter();
        assertNotNull(converter.getObjectMapper());
    }

    @Test
    void redisBeans() {
        EgovUserApplication app = app();
        RedisConnectionFactory factory = app.redisConnectionFactory();
        RedisTemplate<String, Object> template = app.redisTemplate(factory);
        assertNotNull(factory);
        assertNotNull(template.getConnectionFactory());
    }
}
