package org.egov.gis.web.controller;

import org.junit.Test;
import org.yaml.snakeyaml.Yaml;

import java.io.InputStream;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

public class GisOperationsContractTest {

    private static final Set<String> EXPECTED_PATHS = Set.of(
            "/{businessService}/points/_search",
            "/{businessService}/polygons/_search",
            "/business-services");

    @Test
    public void openapiContract_matchesGisControllerRoutes() {
        InputStream in = getClass().getClassLoader().getResourceAsStream("gis-service-contract.yml");
        assertThat(in).isNotNull();
        @SuppressWarnings("unchecked")
        Map<String, Object> root = new Yaml().load(in);
        @SuppressWarnings("unchecked")
        Map<String, Object> paths = (Map<String, Object>) root.get("paths");
        assertThat(paths.keySet()).containsAll(EXPECTED_PATHS);
        assertThat(root.get("basePath")).isEqualTo("/gis-service/gis/v1");
    }
}