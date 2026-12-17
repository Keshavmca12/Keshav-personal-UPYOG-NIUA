package org.egov.tenant.persistence.entity;

import org.junit.Test;

import java.util.Date;

import static org.assertj.core.api.Assertions.assertThat;

public class CityEntityTest {

    @Test
    public void toDomain_mapsAllFields() {
        Date now = new Date(0);
        City city = City.builder()
                .id(1L)
                .name("Bengaluru")
                .ulbGrade("Municipality")
                .createdDate(now)
                .code("1016")
                .build();

        org.egov.tenant.domain.model.City domain = city.toDomain();
        assertThat(domain.getUlbGrade()).isEqualTo("Municipality");
        assertThat(domain.getCreatedDate()).isEqualTo(now);
    }
}