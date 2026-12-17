package org.egov.core.smoke;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@Tag("unit")
class SmokeUrlsTest {

    @Test
    void endpoint_blankBasePath_returnsSuffixOnly() {
        assertThat(SmokeUrls.endpoint("", "/health")).isEqualTo("/health");
        assertThat(SmokeUrls.endpoint(null, "health")).isEqualTo("/health");
    }

    @Test
    void endpoint_joinsBaseAndSuffix() {
        assertThat(SmokeUrls.endpoint("/egov-indexer", "/health")).isEqualTo("/egov-indexer/health");
        assertThat(SmokeUrls.endpoint("egov-indexer", "health")).isEqualTo("/egov-indexer/health");
    }

    @Test
    void endpoint_whenSuffixAlreadyIncludesBase_returnsSuffix() {
        assertThat(SmokeUrls.endpoint("/gateway", "/gateway/health")).isEqualTo("/gateway/health");
    }

    @Test
    void endpoint_trimsTrailingSlashFromBase() {
        assertThat(SmokeUrls.endpoint("/user/", "/v1/_search")).isEqualTo("/user/v1/_search");
    }

    @Test
    void endpoint_whenSuffixEqualsBase_returnsSuffixUnchanged() {
        assertThat(SmokeUrls.endpoint("/user", "/user")).isEqualTo("/user");
    }
}