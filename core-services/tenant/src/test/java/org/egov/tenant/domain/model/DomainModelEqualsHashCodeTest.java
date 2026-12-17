package org.egov.tenant.domain.model;

import org.junit.Test;

import java.util.Collections;
import java.util.Date;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Exercises Lombok-generated equals/hashCode branches on domain models.
 */
public class DomainModelEqualsHashCodeTest {

    @Test
    public void tenantSearchCriteria_equalsAndHashCode() {
        TenantSearchCriteria a = TenantSearchCriteria.builder()
                .tenantCodes(Collections.singletonList("AP.KURNOOL"))
                .build();
        TenantSearchCriteria b = TenantSearchCriteria.builder()
                .tenantCodes(Collections.singletonList("AP.KURNOOL"))
                .build();
        assertThat(a).isEqualTo(b);
        assertThat(a.hashCode()).isEqualTo(b.hashCode());
        assertThat(a).isNotEqualTo(
                TenantSearchCriteria.builder().tenantCodes(Collections.singletonList("AP.GUNTOOR")).build());
        assertThat(a).isNotEqualTo(null);
        assertThat(a).isNotEqualTo("other");
    }

    @Test
    public void city_equalsAndHashCode_allFields() {
        City base = fullCity();
        City same = fullCity();
        assertThat(base).isEqualTo(same);
        assertThat(base.hashCode()).isEqualTo(same.hashCode());

        assertThat(base).isNotEqualTo(fullCityBuilder().id(99L).build());
        assertThat(base).isNotEqualTo(fullCityBuilder().name("other").build());
        assertThat(base).isNotEqualTo(fullCityBuilder().localName("other").build());
        assertThat(base).isNotEqualTo(fullCityBuilder().districtCode("other").build());
        assertThat(base).isNotEqualTo(fullCityBuilder().districtName("other").build());
        assertThat(base).isNotEqualTo(fullCityBuilder().regionName("other").build());
        assertThat(base).isNotEqualTo(fullCityBuilder().longitude(0.0).build());
        assertThat(base).isNotEqualTo(fullCityBuilder().latitude(0.0).build());
        assertThat(base).isNotEqualTo(fullCityBuilder().tenantCode("other").build());
        assertThat(base).isNotEqualTo(fullCityBuilder().ulbGrade("other").build());
        assertThat(base).isNotEqualTo(fullCityBuilder().createdBy(2L).build());
        assertThat(base).isNotEqualTo(fullCityBuilder().createdDate(new Date(0)).build());
        assertThat(base).isNotEqualTo(fullCityBuilder().lastModifiedBy(99L).build());
        assertThat(base).isNotEqualTo(fullCityBuilder().lastModifiedDate(new Date(0)).build());
        assertThat(base).isNotEqualTo(fullCityBuilder().shapeFileLocation("other").build());
        assertThat(base).isNotEqualTo(fullCityBuilder().captcha("other").build());
        assertThat(base).isNotEqualTo(fullCityBuilder().code("other").build());
    }

    @Test
    public void tenant_equalsAndHashCode_allFields() {
        City city = City.builder().name("c").ulbGrade("g").build();
        Tenant base = fullTenant(city);
        Tenant same = fullTenant(city);
        assertThat(base).isEqualTo(same);
        assertThat(base.hashCode()).isEqualTo(same.hashCode());

        assertThat(base).isNotEqualTo(fullTenantBuilder(city).id(99L).build());
        assertThat(base).isNotEqualTo(fullTenantBuilder(city).code("other").build());
        assertThat(base).isNotEqualTo(fullTenantBuilder(city).name("other").build());
        assertThat(base).isNotEqualTo(fullTenantBuilder(city).description("other").build());
        assertThat(base).isNotEqualTo(fullTenantBuilder(city).logoId("other").build());
        assertThat(base).isNotEqualTo(fullTenantBuilder(city).imageId("other").build());
        assertThat(base).isNotEqualTo(fullTenantBuilder(city).domainUrl("other").build());
        assertThat(base).isNotEqualTo(fullTenantBuilder(city).twitterUrl("other").build());
        assertThat(base).isNotEqualTo(fullTenantBuilder(city).facebookUrl("other").build());
        assertThat(base).isNotEqualTo(fullTenantBuilder(city).emailId("other").build());
        assertThat(base).isNotEqualTo(fullTenantBuilder(city).address("other").build());
        assertThat(base).isNotEqualTo(fullTenantBuilder(city).contactNumber("other").build());
        assertThat(base).isNotEqualTo(fullTenantBuilder(city).helpLineNumber("other").build());
        assertThat(base).isNotEqualTo(fullTenantBuilder(City.builder().name("x").ulbGrade("y").build()).build());
    }

    private static City.CityBuilder fullCityBuilder() {
        return City.builder()
                .id(1L)
                .name("name")
                .localName("local")
                .districtCode("dc")
                .districtName("dn")
                .regionName("rn")
                .longitude(1.0)
                .latitude(2.0)
                .tenantCode("tc")
                .ulbGrade("grade")
                .createdBy(1L)
                .createdDate(new Date(1000))
                .lastModifiedBy(2L)
                .lastModifiedDate(new Date(2000))
                .shapeFileLocation("shape")
                .captcha("cap")
                .code("code");
    }

    private static City fullCity() {
        return fullCityBuilder().build();
    }

    private static Tenant.TenantBuilder fullTenantBuilder(City city) {
        return Tenant.builder()
                .id(1L)
                .code("code")
                .name("name")
                .description("desc")
                .logoId("logo")
                .imageId("image")
                .domainUrl("url")
                .type("CITY")
                .twitterUrl("tw")
                .facebookUrl("fb")
                .emailId("e@mail")
                .address("addr")
                .contactNumber("123")
                .helpLineNumber("456")
                .city(city);
    }

    private static Tenant fullTenant(City city) {
        return fullTenantBuilder(city).build();
    }
}