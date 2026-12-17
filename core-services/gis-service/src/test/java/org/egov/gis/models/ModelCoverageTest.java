package org.egov.gis.models;

import org.junit.Test;

import java.util.HashMap;

import static org.assertj.core.api.Assertions.assertThat;

public class ModelCoverageTest {

    @Test
    public void entityBuilder_populatesFields() {
        Entity entity = Entity.builder()
                .id("1")
                .applicationNumber("APP")
                .tenantId("t")
                .status("ACTIVE")
                .businessService("PT")
                .attributes(new HashMap<>())
                .build();

        entity.setLastModifiedBy("user");
        assertThat(entity.getApplicationNumber()).isEqualTo("APP");
        assertThat(entity.getLastModifiedBy()).isEqualTo("user");
    }

    @Test
    public void gisRequestAndResponse_accessors() {
        GisRequest request = new GisRequest();
        request.setGeometryType("point");
        assertThat(request.getGeometryType()).isEqualTo("point");

        GisResponse response = new GisResponse();
        response.setTotalCount(3);
        assertThat(response.getTotalCount()).isEqualTo(3);
    }

    @Test
    public void geometryType_valuesExist() {
        assertThat(GeometryType.POINT).isNotNull();
        assertThat(GeometryType.POLYGON).isNotNull();
    }
}