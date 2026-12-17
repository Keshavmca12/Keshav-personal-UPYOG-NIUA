package org.egov.core.smoke.support;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@Tag("unit")
class TestDataFactoryTest {

    @Test
    void markerUsesSmokePrefixAndTenantFromConfig() {
        SmokeConfig config = SmokeConfig.create(
                "dev", "https://gw", "tenant-a", "tok", "", "", null, "all");
        TestDataFactory factory = TestDataFactory.from(config);
        assertThat(factory.tenantId()).isEqualTo("tenant-a");
        assertThat(factory.marker()).startsWith("SMOKE_");
    }
}