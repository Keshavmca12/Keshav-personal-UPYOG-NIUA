package org.egov.core.smoke.support;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junitpioneer.jupiter.SetEnvironmentVariable;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@Tag("unit")
class SmokeConfigTest {

    @AfterEach
    void clearProperties() {
        for (String name : List.of(
                "ENVIRONMENT", "BASE_URL", "SMOKE_TENANT_ID", "SMOKE_TOKEN",
                "SMOKE_USER", "SMOKE_PASSWORD", "EXPECTED_VERSION", "SERVICE", "service")) {
            System.clearProperty(name);
        }
    }

    @Test
    void create_exposesOptionalFields() {
        SmokeConfig config = SmokeConfig.create(
                "qa", "https://gw.example", "tenant", "tok", "", "", "1.0.0", "egov-user");
        assertThat(config.environment()).isEqualTo("qa");
        assertThat(config.baseUrl()).isEqualTo("https://gw.example");
        assertThat(config.hasStaticToken()).isTrue();
        assertThat(config.expectedVersion()).contains("1.0.0");
        assertThat(config.matchesService("egov-user")).isTrue();
        assertThat(config.matchesService("other")).isFalse();
        assertThat(config.matchesService("egov-USER")).isTrue();
        SmokeConfig all = SmokeConfig.create("dev", "https://x", "t", "tok", "", "", null, "all");
        assertThat(all.matchesService("any-service")).isTrue();
        assertThat(SmokeConfig.normalizeService(null)).isEqualTo(SmokeConfig.ALL_SERVICES);
        assertThat(SmokeConfig.normalizeService("  EGOV ")).isEqualTo("egov");
    }

    @Test
    void load_treatsBlankExpectedVersionAndServicePropertyAsAbsent() {
        System.setProperty("ENVIRONMENT", "dev");
        System.setProperty("BASE_URL", "https://example.com");
        System.setProperty("SMOKE_TENANT_ID", "t1");
        System.setProperty("SMOKE_TOKEN", "static");
        System.setProperty("EXPECTED_VERSION", "   ");
        System.setProperty("service", "   ");

        SmokeConfig config = SmokeConfig.load();
        assertThat(config.expectedVersion()).isEmpty();
        assertThat(config.service()).isEqualTo(SmokeConfig.ALL_SERVICES);
    }

    @Test
    void load_readsSystemPropertiesAndStripsBaseUrlSlash() {
        System.setProperty("ENVIRONMENT", "dev");
        System.setProperty("BASE_URL", "https://example.com///");
        System.setProperty("SMOKE_TENANT_ID", "t1");
        System.setProperty("SMOKE_TOKEN", "static");
        System.setProperty("service", "gateway");

        SmokeConfig config = SmokeConfig.load();
        assertThat(config.baseUrl()).isEqualTo("https://example.com");
        assertThat(config.service()).isEqualTo("gateway");
        assertThat(config.token()).contains("static");
    }

    @Test
    void load_requiresCredentialsWhenTokenAbsent() {
        System.setProperty("ENVIRONMENT", "dev");
        System.setProperty("BASE_URL", "https://example.com");
        System.setProperty("SMOKE_TENANT_ID", "t1");
        System.setProperty("SMOKE_USER", "u");

        assertThatThrownBy(SmokeConfig::load)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Missing credentials");
    }

    @Test
    void load_missingRequiredVariableFailsFast() {
        assertThatThrownBy(SmokeConfig::load)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("ENVIRONMENT");
    }

    @Test
    void load_rejectsBlankRequiredValues() {
        System.setProperty("ENVIRONMENT", "   ");
        System.setProperty("BASE_URL", "https://example.com");
        System.setProperty("SMOKE_TENANT_ID", "t1");
        System.setProperty("SMOKE_TOKEN", "tok");
        assertThatThrownBy(SmokeConfig::load)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("ENVIRONMENT");
    }

    @Test
  @SetEnvironmentVariable(key = "ENVIRONMENT", value = "uat")
  @SetEnvironmentVariable(key = "BASE_URL", value = "https://env.example")
  @SetEnvironmentVariable(key = "SMOKE_TENANT_ID", value = "t-env")
  @SetEnvironmentVariable(key = "SMOKE_USER", value = "smoke")
  @SetEnvironmentVariable(key = "SMOKE_PASSWORD", value = "secret")
  @SetEnvironmentVariable(key = "EXPECTED_VERSION", value = "  ")
  @SetEnvironmentVariable(key = "SERVICE", value = "ALL")
    void load_readsEnvironmentAndPasswordGrantFields() {
        System.clearProperty("ENVIRONMENT");
        SmokeConfig config = SmokeConfig.load();
        assertThat(config.environment()).isEqualTo("uat");
        assertThat(config.hasStaticToken()).isFalse();
        assertThat(config.user()).contains("smoke");
        assertThat(config.password()).contains("secret");
        assertThat(config.expectedVersion()).isEmpty();
        assertThat(config.matchesService("anything")).isTrue();
        assertThat(SmokeConfig.normalizeService("  ")).isEqualTo(SmokeConfig.ALL_SERVICES);
    }

    @Test
    void create_blankOptionalAccessorsAreEmpty() {
        SmokeConfig config = SmokeConfig.create("d", "https://x", "t", "", "", "", "", "all");
        assertThat(config.token()).isEmpty();
        assertThat(config.user()).isEmpty();
        assertThat(config.password()).isEmpty();
        assertThat(config.expectedVersion()).isEmpty();
    }
}