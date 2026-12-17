package org.egov.gis.config;

import org.junit.Test;

import static org.assertj.core.api.Assertions.assertThat;

public class GisConfigurationTest {

    @Test
    public void lombokBuilder_andGettersSetters() {
        GisConfiguration config = GisConfiguration.builder()
                .propertyHost("http://prop/")
                .propertySearchEndpoint("property/_search")
                .assetHost("http://asset/")
                .assetSearchEndpoint("asset/_search")
                .build();

        assertThat(config.getPropertyHost()).isEqualTo("http://prop/");
        assertThat(config.getAssetSearchEndpoint()).isEqualTo("asset/_search");

        config.setAssetHost("http://new-asset/");
        assertThat(config.getAssetHost()).isEqualTo("http://new-asset/");
    }
}