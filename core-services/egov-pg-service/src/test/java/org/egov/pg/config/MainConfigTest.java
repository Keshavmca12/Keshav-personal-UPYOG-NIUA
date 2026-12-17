package org.egov.pg.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.client.RestTemplate;

import javax.sql.DataSource;

import static org.junit.Assert.assertNotNull;
import static org.mockito.Mockito.mock;

public class MainConfigTest {

    @Test
    public void testInstantiation() {
        assertNotNull(new MainConfig());
    }

    @Test
    public void beansProduceUsableInstances() {
        MainConfig config = new MainConfig();
        ObjectMapper mapper = config.objectMapper();
        RestTemplate restTemplate = config.restTemplate();
        JdbcTemplate jdbcTemplate = config.template(mock(DataSource.class));
        assertNotNull(mapper);
        assertNotNull(restTemplate);
        assertNotNull(jdbcTemplate);
    }
}
