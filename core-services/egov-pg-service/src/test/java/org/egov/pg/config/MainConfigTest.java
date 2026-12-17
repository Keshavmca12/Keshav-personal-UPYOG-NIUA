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
    public void definesCoreBeans() {
        MainConfig mainConfig = new MainConfig();
        DataSource dataSource = mock(DataSource.class);

        JdbcTemplate jdbcTemplate = mainConfig.template(dataSource);
        ObjectMapper objectMapper = mainConfig.objectMapper();
        RestTemplate restTemplate = mainConfig.restTemplate();

        assertNotNull(jdbcTemplate);
        assertNotNull(objectMapper);
        assertNotNull(restTemplate);
    }
}