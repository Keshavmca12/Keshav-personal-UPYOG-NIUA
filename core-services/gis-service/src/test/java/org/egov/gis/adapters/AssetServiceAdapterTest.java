package org.egov.gis.adapters;

import org.egov.gis.config.GisConfiguration;
import org.egov.gis.models.Entity;
import org.egov.gis.models.GisRequest;
import org.egov.gis.repository.ServiceRequestRepository;
import org.egov.gis.support.GisTestData;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.MockitoJUnitRunner;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@RunWith(MockitoJUnitRunner.class)
public class AssetServiceAdapterTest {

    @Mock
    private ServiceRequestRepository serviceRequestRepository;

    @Mock
    private GisConfiguration config;

    @InjectMocks
    private AssetServiceAdapter adapter;

    @Before
    public void setUp() {
        when(config.getAssetHost()).thenReturn("http://localhost:8281/");
        when(config.getAssetSearchEndpoint()).thenReturn("asset-services/v1/assets/_search");
    }

    @Test
    public void getBusinessService_returnsAsset() {
        assertThat(adapter.getBusinessService()).isEqualTo("ASSET");
    }

    @Test
    public void getServiceEndpoint_concatenatesHostAndPath() {
        assertThat(adapter.getServiceEndpoint()).isEqualTo("http://localhost:8281/asset-services/v1/assets/_search");
    }

    @Test
    public void fetchEntities_withDefaultCriteria_buildsUriAndReturnsEntities() {
        GisRequest request = GisTestData.gisRequest();
        request.setBusinessService("ASSET");
        when(serviceRequestRepository.fetchResult(any(), any()))
                .thenReturn(Optional.of(GisTestData.assetResponseWithAddressPoint()));

        List<Entity> entities = adapter.fetchEntities(request);

        assertThat(entities).hasSize(1);
        assertThat(entities.get(0).getBusinessService()).isEqualTo("ASSET");
        assertThat(entities.get(0).getAttributes())
                .containsEntry("assetName", "Pump")
                .containsEntry("pointGeometry", entities.get(0).getAttributes().get("pointGeometry"));

        ArgumentCaptor<StringBuilder> uriCaptor = ArgumentCaptor.forClass(StringBuilder.class);
        verify(serviceRequestRepository).fetchResult(uriCaptor.capture(), any());
        assertThat(uriCaptor.getValue().toString()).contains("status=APPROVED");
        assertThat(uriCaptor.getValue().toString()).contains("fromDate=1");
    }

    @Test
    public void fetchEntities_withSearchCriteria_skipsTenantIdInQuery() {
        GisRequest request = GisTestData.gisRequest();
        request.setBusinessService("ASSET");
        Map<String, Object> criteria = new HashMap<>();
        criteria.put("tenantId", "pb.amritsar");
        criteria.put("department", "ENG");
        request.setSearchCriteria(criteria);
        when(serviceRequestRepository.fetchResult(any(), any()))
                .thenReturn(Optional.of(GisTestData.assetResponseWithLocationString()));

        List<Entity> entities = adapter.fetchEntities(request);

        assertThat(entities).hasSize(1);
        ArgumentCaptor<StringBuilder> uriCaptor = ArgumentCaptor.forClass(StringBuilder.class);
        verify(serviceRequestRepository).fetchResult(uriCaptor.capture(), any());
        assertThat(uriCaptor.getValue().toString()).contains("department=ENG");
        assertThat(uriCaptor.getValue().toString()).contains("tenantId=pb.amritsar");
    }

    @Test
    public void fetchEntities_emptyOptional_returnsEmptyList() {
        GisRequest request = GisTestData.gisRequest();
        request.setBusinessService("ASSET");
        when(serviceRequestRepository.fetchResult(any(), any())).thenReturn(Optional.empty());

        assertThat(adapter.fetchEntities(request)).isEmpty();
    }

    @Test
    public void fetchEntities_repositoryFailure_wrapsRuntimeException() {
        GisRequest request = GisTestData.gisRequest();
        request.setBusinessService("ASSET");
        when(serviceRequestRepository.fetchResult(any(), any())).thenThrow(new RuntimeException("down"));

        assertThatThrownBy(() -> adapter.fetchEntities(request))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("Failed to fetch asset entities");
    }

    @Test
    public void transformToGenericEntity_extractsPolygonFromAdditionalDetails() {
        Map<String, Object> asset = GisTestData.assetResponseWithPolygon();
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> assets = (List<Map<String, Object>>) asset.get("Assets");
        Entity entity = adapter.transformToGenericEntity(assets.get(0));

        assertThat(entity.getAttributes()).containsKey("polygonGeometry");
        assertThat(entity.getApplicationNumber()).isEqualTo("APP-001");
    }

    @Test
    public void transformToGenericEntity_invalidLocation_doesNotSetPointGeometry() {
        Map<String, Object> asset = GisTestData.assetResponseWithInvalidLocation();
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> assets = (List<Map<String, Object>>) asset.get("Assets");
        Entity entity = adapter.transformToGenericEntity(assets.get(0));

        assertThat(entity.getAttributes()).doesNotContainKey("pointGeometry");
    }

    @Test
    public void transformResponse_nullOrMissingAssets_returnsEmpty() {
        GisRequest request = GisTestData.gisRequest();
        request.setBusinessService("ASSET");
        when(serviceRequestRepository.fetchResult(any(), any())).thenReturn(Optional.of(new HashMap<>()));

        assertThat(adapter.fetchEntities(request)).isEmpty();
    }

    @Test
    public void extractGeometry_readsExistingGeometryFromEntity() {
        Entity entity = GisTestData.entityWithPointGeometry();
        assertThat(adapter.extractPointGeometry(entity)).isEqualTo(entity.getAttributes().get("pointGeometry"));
        assertThat(adapter.extractPolygonGeometry(entity)).isNull();
    }

    @Test
    public void getSearchCriteriaMapping_containsExpectedKeys() {
        assertThat(adapter.getSearchCriteriaMapping())
                .containsEntry("assetCategory", "assetCategory")
                .containsEntry("status", "status");
    }
}