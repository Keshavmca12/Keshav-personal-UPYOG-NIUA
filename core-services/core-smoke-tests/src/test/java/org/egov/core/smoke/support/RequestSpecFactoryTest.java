package org.egov.core.smoke.support;

import com.github.tomakehurst.wiremock.junit5.WireMockRuntimeInfo;
import com.github.tomakehurst.wiremock.junit5.WireMockTest;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.stubFor;
import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;

@Tag("unit")
@WireMockTest
class RequestSpecFactoryTest {

    @Test
    void mask_redactsSecrets() {
        assertThat(RequestSpecFactory.mask(null)).isEmpty();
        assertThat(RequestSpecFactory.mask("")).isEmpty();
        String masked = RequestSpecFactory.mask("Authorization: Bearer secret-token password=abc");
        assertThat(masked).contains("***");
        assertThat(masked).doesNotContain("secret-token");
    }

    @Test
    void spec_appliesCorrelationHeaderAndFailureLogging(WireMockRuntimeInfo wm) {
        SmokeConfig config = SmokeConfig.create(
                "dev", wm.getHttpBaseUrl(), "tenant", "tok", "", "", null, "all");
        stubFor(get("/fail").willReturn(aResponse().withStatus(404).withBody("not-found")));

        PrintStream original = System.err;
        ByteArrayOutputStream err = new ByteArrayOutputStream();
        System.setErr(new PrintStream(err));
        try {
            given().spec(RequestSpecFactory.spec(config)).get("/fail").then().statusCode(404);
        } finally {
            System.setErr(original);
        }
        String log = err.toString();
        assertThat(log).contains("SMOKE_HTTP_FAILURE");
        assertThat(log).contains("status=404");
        assertThat(RequestSpecFactory.correlationId()).startsWith("smoke-");
    }

    @Test
    void spec_doesNotLogSuccessfulResponses(WireMockRuntimeInfo wm) {
        SmokeConfig config = SmokeConfig.create(
                "dev", wm.getHttpBaseUrl(), "tenant", "tok", "", "", null, "all");
        stubFor(get("/ok").willReturn(aResponse().withStatus(200).withBody("{\"status\":\"UP\"}")));

        PrintStream original = System.err;
        ByteArrayOutputStream err = new ByteArrayOutputStream();
        System.setErr(new PrintStream(err));
        try {
            given().spec(RequestSpecFactory.spec(config)).get("/ok").then().statusCode(200);
        } finally {
            System.setErr(original);
        }
        assertThat(err.toString()).isBlank();
    }

    @Test
    void spec_truncatesLongFailureBodies(WireMockRuntimeInfo wm) {
        SmokeConfig config = SmokeConfig.create(
                "dev", wm.getHttpBaseUrl(), "tenant", "tok", "", "", null, "all");
        String longBody = "x".repeat(500);
        stubFor(get("/fail-long").willReturn(aResponse().withStatus(500).withBody(longBody)));

        PrintStream original = System.err;
        ByteArrayOutputStream err = new ByteArrayOutputStream();
        System.setErr(new PrintStream(err));
        try {
            given().spec(RequestSpecFactory.spec(config)).get("/fail-long");
        } finally {
            System.setErr(original);
        }
        assertThat(err.toString()).contains("...");
    }
}