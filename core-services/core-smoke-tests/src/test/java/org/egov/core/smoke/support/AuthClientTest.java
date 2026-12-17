package org.egov.core.smoke.support;

import com.github.tomakehurst.wiremock.junit5.WireMockRuntimeInfo;
import com.github.tomakehurst.wiremock.junit5.WireMockTest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junitpioneer.jupiter.SetEnvironmentVariable;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.containing;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.stubFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static com.github.tomakehurst.wiremock.client.WireMock.verify;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@Tag("unit")
@WireMockTest
class AuthClientTest {

    @AfterEach
    void clearProps() {
        System.clearProperty("SMOKE_AUTH_PATH");
        System.clearProperty("SMOKE_USER_TYPE");
    }

    @Test
    void accessToken_returnsStaticTokenWithoutHttpCall(WireMockRuntimeInfo wm) {
        SmokeConfig config = SmokeConfig.create(
                "dev", wm.getHttpBaseUrl(), "tenant", "static-token", "", "", null, "all");
        assertThat(AuthClient.from(config).accessToken()).isEqualTo("static-token");
        verify(0, postRequestedFor(urlEqualTo("/oauth/token")));
    }

    @Test
    void accessToken_passwordGrant_normalizesAuthPathWithoutLeadingSlash(WireMockRuntimeInfo wm) {
        stubFor(post("/token").willReturn(aResponse()
                .withStatus(200)
                .withHeader("Content-Type", "application/json")
                .withBody("{\"access_token\":\"jwt\"}")));
        SmokeConfig config = SmokeConfig.create(
                "dev", wm.getHttpBaseUrl(), "tenant", "", "user", "pass", null, "all");
        System.setProperty("SMOKE_AUTH_PATH", "token");
        System.setProperty("SMOKE_USER_TYPE", "CITIZEN");
        assertThat(AuthClient.from(config).accessToken()).isEqualTo("jwt");
    }

    @Test
    void accessToken_passwordGrant_returnsAccessToken(WireMockRuntimeInfo wm) {
        stubFor(post("/oauth/token").willReturn(aResponse()
                .withStatus(200)
                .withHeader("Content-Type", "application/json")
                .withBody("{\"access_token\":\"jwt-here\"}")));

        SmokeConfig config = SmokeConfig.create(
                "dev", wm.getHttpBaseUrl(), "tenant", "", "user", "pass", null, "all");
        System.setProperty("SMOKE_AUTH_PATH", "/oauth/token");
        System.setProperty("SMOKE_USER_TYPE", "EMPLOYEE");

        assertThat(AuthClient.from(config).accessToken()).isEqualTo("jwt-here");
        verify(postRequestedFor(urlEqualTo("/oauth/token")).withRequestBody(containing("grant_type=password")));
    }

    @Test
    void accessToken_passwordGrant_requiresAuthPathAndUserType(WireMockRuntimeInfo wm) {
        SmokeConfig config = SmokeConfig.create(
                "dev", wm.getHttpBaseUrl(), "tenant", "", "user", "pass", null, "all");

        assertThatThrownBy(() -> AuthClient.from(config).accessToken())
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("SMOKE_AUTH_PATH");

        System.setProperty("SMOKE_AUTH_PATH", "/oauth/token");
        assertThatThrownBy(() -> AuthClient.from(config).accessToken())
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("SMOKE_USER_TYPE");
    }

    @Test
    @SetEnvironmentVariable(key = "SMOKE_AUTH_PATH", value = "/env-token")
    @SetEnvironmentVariable(key = "SMOKE_USER_TYPE", value = "EMPLOYEE")
    void accessToken_passwordGrant_readsAuthPathFromEnvironment(WireMockRuntimeInfo wm) {
        stubFor(post("/env-token").willReturn(aResponse()
                .withStatus(200)
                .withHeader("Content-Type", "application/json")
                .withBody("{\"access_token\":\"from-env\"}")));
        System.clearProperty("SMOKE_AUTH_PATH");
        System.clearProperty("SMOKE_USER_TYPE");
        SmokeConfig config = SmokeConfig.create(
                "dev", wm.getHttpBaseUrl(), "tenant", "", "user", "pass", null, "all");
        assertThat(AuthClient.from(config).accessToken()).isEqualTo("from-env");
    }

    @Test
    void accessToken_passwordGrant_validatesStatusAndBody(WireMockRuntimeInfo wm) {
        System.setProperty("SMOKE_AUTH_PATH", "/oauth/token");
        System.setProperty("SMOKE_USER_TYPE", "EMPLOYEE");
        SmokeConfig config = SmokeConfig.create(
                "dev", wm.getHttpBaseUrl(), "tenant", "", "user", "pass", null, "all");

        stubFor(post("/oauth/token").willReturn(aResponse().withStatus(401)));
        assertThatThrownBy(() -> AuthClient.from(config).accessToken())
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("status 401");

        stubFor(post("/oauth/token").willReturn(aResponse()
                .withStatus(200)
                .withHeader("Content-Type", "application/json")
                .withBody("{}")));
        assertThatThrownBy(() -> AuthClient.from(config).accessToken())
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("access_token");
    }
}