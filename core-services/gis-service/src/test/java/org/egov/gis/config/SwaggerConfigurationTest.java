package org.egov.gis.config;

import org.junit.Test;
import springfox.documentation.spring.web.plugins.Docket;

import static org.assertj.core.api.Assertions.assertThat;

public class SwaggerConfigurationTest {

    @Test
    public void apiDocket_isConfigured() {
        SwaggerConfiguration configuration = new SwaggerConfiguration();
        Docket docket = configuration.api();
        assertThat(docket).isNotNull();
        assertThat(docket.isEnabled()).isTrue();
    }
}