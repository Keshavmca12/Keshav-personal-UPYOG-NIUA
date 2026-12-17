package org.egov.core.smoke;

import com.github.tomakehurst.wiremock.junit5.WireMockRuntimeInfo;
import com.github.tomakehurst.wiremock.junit5.WireMockTest;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.stubFor;
import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;

@Tag("unit")
@WireMockTest
class HealthProbeTest {

    @Test
    void healthy_rejectsNullAndNon200(WireMockRuntimeInfo wm) {
        assertThat(HealthProbe.healthy(null)).isFalse();
        stubFor(get("/down").willReturn(aResponse().withStatus(503)));
        assertThat(HealthProbe.healthy(given().baseUri(wm.getHttpBaseUrl()).get("/down"))).isFalse();
    }

    @Test
    void healthy_acceptsBlankOrUpBody(WireMockRuntimeInfo wm) {
        stubFor(get("/blank").willReturn(aResponse().withStatus(200).withBody("")));
        assertThat(HealthProbe.healthy(given().baseUri(wm.getHttpBaseUrl()).get("/blank"))).isTrue();

        stubFor(get("/up").willReturn(aResponse().withStatus(200).withBody("{\"status\":\"UP\"}")));
        assertThat(HealthProbe.healthy(given().baseUri(wm.getHttpBaseUrl()).get("/up"))).isTrue();
    }

    @Test
    void healthy_rejects200WithoutUpMarker(WireMockRuntimeInfo wm) {
        stubFor(get("/bad").willReturn(aResponse().withStatus(200).withBody("DOWN")));
        assertThat(HealthProbe.healthy(given().baseUri(wm.getHttpBaseUrl()).get("/bad"))).isFalse();
    }
}