package org.egov.core.smoke;

import org.egov.core.smoke.ServiceCatalog.ServiceDef;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@Tag("unit")
class ServiceCatalogTest {

    @Test
    void loadFromClasspath_containsGatewayEntry() {
        List<ServiceDef> defs = ServiceCatalog.loadFromClasspath();
        assertThat(defs).isNotEmpty();
        assertThat(defs.stream().anyMatch(d -> "gateway".equals(d.name()))).isTrue();
        assertThat(ServiceCatalog.streamFromClasspath().count()).isEqualTo(defs.size());
    }

    @Test
    void parseServices_rejectsInvalidRoot() {
        assertThatThrownBy(() -> ServiceCatalog.parseServices("not-a-map"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("must be a map");
    }

    @Test
    void parseServices_requiresServicesList() {
        assertThatThrownBy(() -> ServiceCatalog.parseServices(Map.of("other", List.of())))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("no services list");
    }

    @Test
    void serviceDef_fromMapAndHas() {
        ServiceDef def = ServiceDef.from(Map.of(
                "name", "egov-user",
                "basePath", "/user",
                "healthPath", "",
                "readPath", "/v1/_search"));
        assertThat(def.name()).isEqualTo("egov-user");
        assertThat(def.basePath()).isEqualTo("/user");
        assertThat(def.has(def.readPath())).isTrue();
        assertThat(def.has(def.healthPath())).isFalse();
        assertThat(def.has(null)).isFalse();
        assertThat(def.toString()).isEqualTo("egov-user");
    }

    @Test
    void load_nullStreamThrows() {
        assertThatThrownBy(() -> ServiceCatalog.load(null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("classpath");
    }

    @Test
    void parseServices_skipsNonMapEntries() {
        List<ServiceDef> defs = ServiceCatalog.parseServices(Map.of(
                "services", List.of("not-a-map", Map.of("name", "only-name"))));
        assertThat(defs).hasSize(1);
        assertThat(defs.get(0).name()).isEqualTo("only-name");
    }
}