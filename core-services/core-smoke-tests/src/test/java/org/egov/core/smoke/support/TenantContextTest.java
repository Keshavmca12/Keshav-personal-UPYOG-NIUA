package org.egov.core.smoke.support;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@Tag("unit")
class TenantContextTest {

    @Test
    void fromConfig_usesSmokeTenantAndSyntheticPeer() {
        SmokeConfig config = SmokeConfig.create(
                "dev", "https://gw", "tenant-smoke", "tok", "", "", null, "all");
        TenantContext ctx = TenantContext.from(config);
        assertThat(ctx.smokeTenant()).isEqualTo("tenant-smoke");
        assertThat(ctx.otherTenant()).isEqualTo("SMOKE_ISOLATION");
        assertThat(ctx.otherTenant()).isNotEqualTo(ctx.smokeTenant());
    }
}