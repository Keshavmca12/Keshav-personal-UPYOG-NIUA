package org.egov.smoke.egovuser;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Optional live smoke: set {@code EGOV_USER_BASE_URL} (e.g. http://localhost:8081/user) when a deployment is up.
 */
class EgovUserLiveSmokeTest {

    @Test
    void oauthTokenEndpointRejectsEmptyGrantType() throws Exception {
        String base = System.getenv("EGOV_USER_BASE_URL");
        Assumptions.assumeTrue(base != null && !base.isBlank(),
                "Skipped: EGOV_USER_BASE_URL not set (no live egov-user instance on this VM)");

        String url = base.replaceAll("/$", "") + "/oauth/token";
        HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(Duration.ofSeconds(10))
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString("grant_type=password"))
                .build();

        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
        assertTrue(response.statusCode() == 400 || response.statusCode() == 401,
                "Expected 400/401 for incomplete password grant, got " + response.statusCode());
    }
}