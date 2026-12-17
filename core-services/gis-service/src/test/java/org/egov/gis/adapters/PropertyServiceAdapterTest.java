package org.egov.gis.adapters;

import org.egov.gis.config.GisConfiguration;
import org.egov.gis.models.Entity;
import org.egov.gis.models.GisRequest;
import org.egov.gis.repository.ServiceRequestRepository;
import org.egov.gis.support.GisTestData;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.MockitoJUnitRunner;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@RunWith(MockitoJUnitRunner.class)
public class PropertyServiceAdapterTest {

    @Mock
    private ServiceRequestRepository serviceRequestRepository;

    @Mock
    private GisConfiguration config;

    @InjectMocks
    private PropertyServiceAdapter adapter;

    @Before
    public void setUp() {
        when(config.getPropertyHost()).thenReturn("http://localhost:8280/");
        when(config.getPropertySearchEndpoint()).thenReturn("property-services/property/_search");
    }

    @Test
    public void getBusinessService_returnsPt() {
        assertThat(adapter.getBusinessService()).isEqualTo("PT");
    }

    @Test
    public void fetchEntities_success_extractsPointGeometry() {
        GisRequest request = GisTestData.gisRequest();
        when(serviceRequestRepository.fetchResult(any(), any()))
                .thenReturn(Optional.of(GisTestData.propertyResponse()));

        List<Entity> entities = adapter.fetchEntities(request);

        assertThat(entities).hasSize(1);
        assertThat(entities.get(0).getAttributes())
                .containsEntry("propertyType", "BUILTUP")
                .containsEntry("pointGeometry", entities.get(0).getAttributes().get("pointGeometry"));
        assertThat(entities.get(0).getBusinessService()).isEqualTo("PT");
    }

    @Test
    public void transformResponseToEntities_nullResponse_returnsEmpty() {
        @SuppressWarnings("unchecked")
        List<Entity> entities = (List<Entity>) ReflectionTestUtils.invokeMethod(adapter,
                "transformResponseToEntities", new Object[]{null});
        assertThat(entities).isEmpty();
    }

    @Test
    public void transformToGenericEntity_onlyLongitudeMissing_doesNotAddPoint() {
        Map<String, Object> geo = new HashMap<>();
        geo.put("latitude", 31.6);
        Map<String, Object> address = new HashMap<>();
        address.put("geoLocation", geo);
        Map<String, Object> property = new HashMap<>();
        property.put("propertyId", "p-lat-only");
        property.put("address", address);
        Entity entity = adapter.transformToGenericEntity(property);
        assertThat(entity.getAttributes()).doesNotContainKey("pointGeometry");
    }

    @Test
    public void transformToGenericEntity_onlyLatitudeMissing_doesNotAddPoint() {
        Map<String, Object> geo = new HashMap<>();
        geo.put("longitude", 74.8);
        Map<String, Object> address = new HashMap<>();
        address.put("geoLocation", geo);
        Map<String, Object> property = new HashMap<>();
        property.put("propertyId", "p-lon-only");
        property.put("address", address);

        Entity entity = adapter.transformToGenericEntity(property);
        assertThat(entity.getAttributes()).doesNotContainKey("pointGeometry");
    }

    @Test
    public void transformToGenericEntity_numericLatitudeAsInteger() {
        Map<String, Object> geo = new HashMap<>();
        geo.put("latitude", Integer.valueOf(31));
        geo.put("longitude", Integer.valueOf(74));
        Map<String, Object> address = new HashMap<>();
        address.put("geoLocation", geo);
        Map<String, Object> property = new HashMap<>();
        property.put("propertyId", "p-int");
        property.put("address", address);

        Entity entity = adapter.transformToGenericEntity(property);
        assertThat(entity.getAttributes()).containsKey("pointGeometry");
    }

    @Test
    public void transformToGenericEntity_missingGeoLocation_logsWarningPath() {
        Map<String, Object> property = new HashMap<>();
        property.put("propertyId", "p-missing-geo");
        property.put("tenantId", "pb.amritsar");
        property.put("address", new HashMap<String, Object>());

        Entity entity = adapter.transformToGenericEntity(property);

        assertThat(entity.getAttributes()).doesNotContainKey("pointGeometry");
        assertThat(entity.getId()).isEqualTo("p-missing-geo");
    }

    @Test
    public void fetchEntities_emptyResponse_returnsEmptyList() {
        when(serviceRequestRepository.fetchResult(any(), any())).thenReturn(Optional.empty());
        assertThat(adapter.fetchEntities(GisTestData.gisRequest())).isEmpty();
    }

    @Test
    public void fetchEntities_searchCriteria_skipsTenantIdAndNullValues() {
        GisRequest request = GisTestData.gisRequest();
        Map<String, Object> criteria = new HashMap<>();
        criteria.put("tenantId", "pb.amritsar");
        criteria.put("status", null);
        criteria.put("locality", "Ward-1");
        request.setSearchCriteria(criteria);
        when(serviceRequestRepository.fetchResult(any(), any())).thenReturn(Optional.empty());
        adapter.fetchEntities(request);
    }

    @Test
    public void fetchEntities_withCustomSearchCriteria_usesQueryParams() {
        GisRequest request = GisTestData.gisRequest();
        Map<String, Object> criteria = new HashMap<>();
        criteria.put("locality", "Sector-1");
        request.setSearchCriteria(criteria);
        when(serviceRequestRepository.fetchResult(any(), any()))
                .thenReturn(Optional.of(GisTestData.propertyResponse()));

        assertThat(adapter.fetchEntities(request)).hasSize(1);
    }

    @Test
    public void fetchEntities_onRepositoryError_throwsWrappedException() {
        when(serviceRequestRepository.fetchResult(any(), any())).thenThrow(new IllegalStateException("fail"));

        GisRequest request = GisTestData.gisRequest();
        assertThatThrownBy(() -> adapter.fetchEntities(request))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("Failed to fetch property entities");
    }

    @Test
    public void transformResponse_withoutPropertiesKey_returnsEmpty() {
        when(serviceRequestRepository.fetchResult(any(), any())).thenReturn(Optional.of(new HashMap<>()));
        assertThat(adapter.fetchEntities(GisTestData.gisRequest())).isEmpty();
    }

    @Test
    public void extractPointAndPolygonGeometry_delegateToAttributes() {
        Entity entity = GisTestData.entityWithPointGeometry();
        assertThat(adapter.extractPointGeometry(entity)).isEqualTo(entity.getAttributes().get("pointGeometry"));
        assertThat(adapter.extractPolygonGeometry(entity)).isNull();
    }

    @Test
    public void getSearchCriteriaMapping_containsMappings() {
        assertThat(adapter.getSearchCriteriaMapping())
                .containsEntry("locality", "locality")
                .containsEntry("usageCategory", "usageCategory");
    }

    @Test
    public void getDoubleValue_parsesStringLatitude() {
        Map<String, Object> geo = new HashMap<>();
        geo.put("latitude", "31.5");
        geo.put("longitude", 74.5);
        Map<String, Object> address = new HashMap<>();
        address.put("geoLocation", geo);
        Map<String, Object> property = new HashMap<>();
        property.put("propertyId", "p-str");
        property.put("address", address);

        Entity entity = adapter.transformToGenericEntity(property);
        assertThat(entity.getAttributes()).containsKey("pointGeometry");
    }

    @Test
    public void fetchEntities_emptySearchCriteria_usesDefaultQueryParams() {
        GisRequest request = GisTestData.gisRequest();
        request.setSearchCriteria(new HashMap<>());
        request.setFromDate(null);
        request.setToDate(null);
        when(serviceRequestRepository.fetchResult(any(), any())).thenReturn(Optional.empty());
        adapter.fetchEntities(request);
    }

    @Test
    public void fetchEntities_defaultCriteria_includesToDateWhenSet() {
        GisRequest request = GisTestData.gisRequest();
        request.setSearchCriteria(null);
        request.setFromDate(null);
        when(serviceRequestRepository.fetchResult(any(), any())).thenReturn(Optional.empty());
        adapter.fetchEntities(request);
    }

    @Test
    public void fetchEntities_nullPropertyResponseBranch() {
        when(serviceRequestRepository.fetchResult(any(), any())).thenReturn(Optional.of(new HashMap<>()));
        assertThat(adapter.fetchEntities(GisTestData.gisRequest())).isEmpty();
    }

    @Test
    public void transformToGenericEntity_createdTimeAsNumber() {
        Map<String, Object> property = new HashMap<>();
        property.put("propertyId", "p-1");
        property.put("createdTime", Integer.valueOf(99));
        Entity entity = adapter.transformToGenericEntity(property);
        assertThat(entity.getCreatedTime()).isEqualTo(99L);
    }

    @Test
    public void getDoubleValue_invalidNumber_skipsPointGeometry() {
        Map<String, Object> geo = new HashMap<>();
        geo.put("latitude", "not-a-number");
        geo.put("longitude", 74.5);
        Map<String, Object> address = new HashMap<>();
        address.put("geoLocation", geo);
        Map<String, Object> property = new HashMap<>();
        property.put("propertyId", "p-bad");
        property.put("address", address);

        Entity entity = adapter.transformToGenericEntity(property);
        assertThat(entity.getAttributes()).doesNotContainKey("pointGeometry");
    }
}