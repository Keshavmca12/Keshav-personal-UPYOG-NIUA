package org.egov.core.smoke;

import org.yaml.snakeyaml.Yaml;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

/**
 * Loads the {@code services.yaml} catalog from the classpath.
 */
public final class ServiceCatalog {

    public static final String RESOURCE = "/services.yaml";

    private ServiceCatalog() {
    }

    public static Stream<ServiceDef> streamFromClasspath() {
        return loadFromClasspath().stream();
    }

    public static List<ServiceDef> loadFromClasspath() {
        return load(ServiceCatalog.class.getResourceAsStream(RESOURCE));
    }

    public static List<ServiceDef> load(InputStream in) {
        if (in == null) {
            throw new IllegalStateException("services.yaml is not on the classpath");
        }
        return parseServices(new Yaml().load(in));
    }

    /** Parses the root object from a {@code services.yaml} document. */
    public static List<ServiceDef> parseServices(Object loaded) {
        if (!(loaded instanceof Map<?, ?> root)) {
            throw new IllegalStateException("services.yaml must be a map");
        }
        Object raw = root.get("services");
        if (!(raw instanceof List<?> list)) {
            throw new IllegalStateException("services.yaml has no services list");
        }
        List<ServiceDef> defs = new ArrayList<>();
        for (Object item : list) {
            if (item instanceof Map<?, ?> map) {
                defs.add(ServiceDef.from(map));
            }
        }
        return defs;
    }

    public record ServiceDef(
            String name,
            String basePath,
            String healthPath,
            String versionPath,
            String readPath,
            String writePath,
            String authPath,
            String tenantPath) {

        public static ServiceDef from(Map<?, ?> map) {
            return new ServiceDef(
                    text(map.get("name")),
                    text(map.get("basePath")),
                    text(map.get("healthPath")),
                    text(map.get("versionPath")),
                    text(map.get("readPath")),
                    text(map.get("writePath")),
                    text(map.get("authPath")),
                    text(map.get("tenantPath")));
        }

        public boolean has(String value) {
            return value != null && !value.isBlank();
        }

        @Override
        public String toString() {
            return name;
        }

        private static String text(Object value) {
            return value == null ? "" : value.toString().trim();
        }
    }
}