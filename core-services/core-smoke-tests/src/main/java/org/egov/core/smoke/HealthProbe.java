package org.egov.core.smoke;

import io.restassured.response.Response;

/**
 * Interprets Spring-style health responses used by gateway smoke checks.
 */
public final class HealthProbe {

    private HealthProbe() {
    }

    public static boolean healthy(Response response) {
        if (response == null || response.statusCode() != 200) {
            return false;
        }
        String body = response.getBody() == null ? "" : response.asString();
        return body.isBlank() || body.contains("UP");
    }
}