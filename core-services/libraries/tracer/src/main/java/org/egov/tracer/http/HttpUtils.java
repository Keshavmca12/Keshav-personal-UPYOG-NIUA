package org.egov.tracer.http;

import org.springframework.http.HttpHeaders;

public class HttpUtils {

    private static final String PASS_THROUGH_GATEWAY_HEADER_NAME = "x-pass-through-gateway";

    private HttpUtils(){}

    public static boolean isInterServiceCall(HttpHeaders headers) {
        String passThroughGatewayHeader = headers.getFirst(PASS_THROUGH_GATEWAY_HEADER_NAME);

        return passThroughGatewayHeader == null || !passThroughGatewayHeader.equalsIgnoreCase("true");
    }

}
