package com.example.gateway.config;

import org.springframework.core.ParameterizedTypeReference;
import org.springframework.util.MultiValueMap;

import java.util.Map;

public final class GatewayFilterTypes {

    public static final ParameterizedTypeReference<Map<String, Object>> STRING_OBJECT_MAP =
            new ParameterizedTypeReference<>() {
            };

    public static final ParameterizedTypeReference<MultiValueMap<String, String>> FORM_MAP =
            new ParameterizedTypeReference<>() {
            };

    private GatewayFilterTypes() {
    }
}