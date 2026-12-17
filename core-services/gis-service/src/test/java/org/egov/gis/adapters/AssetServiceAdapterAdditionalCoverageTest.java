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

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@RunWith(MockitoJUnitRunner.class)
public class AssetServiceAdapterAdditionalCoverageTest {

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
    public void fetchEntities_emptySearchCriteria_usesDefaultBranch() {
        GisRequest request = GisTestData.gisRequest();
        request.setSearchCriteria(new HashMap<>());
        request.setToDate(null);
        when(serviceRequestRepository.fetchResult(any(), any())).thenReturn(Optional.of(new HashMap<>()));
        adapter.fetchEntities(request);
    }

    @Test
    public void fetchEntities_defaultCriteria_withToDateOnly() {
        GisRequest request = GisTestData.gisRequest();
        request.setFromDate(null);
        request.setSearchCriteria(null);
        when(serviceRequestRepository.fetchResult(any(), any())).thenReturn(Optional.of(new HashMap<>()));

        adapter.fetchEntities(request);
    }

    @Test
    public void fetchEntities_searchCriteria_skipsNullValues() {
        GisRequest request = GisTestData.gisRequest();
        Map<String, Object> criteria = new HashMap<>();
        criteria.put("status", null);
        request.setSearchCriteria(criteria);
        when(serviceRequestRepository.fetchResult(any(), any())).thenReturn(Optional.of(new HashMap<>()));

        adapter.fetchEntities(request);
    }

    @Test
    public void transformResponseToEntities_nullResponse_returnsEmpty() {
        @SuppressWarnings("unchecked")
        List<Entity> entities = (List<Entity>) ReflectionTestUtils.invokeMethod(adapter,
                "transformResponseToEntities", new Object[]{null});
        assertThat(entities).isEmpty();
    }

    @Test
    public void transformToGenericEntity_zeroCoordinatesAndNumericTypes() {
        Map<String, Object> address = new HashMap<>();
        address.put("latitude", 0);
        address.put("longitude", 0);

        Map<String, Object> asset = new HashMap<>();
        asset.put("applicationNo", "APP-ZERO");
        asset.put("addressDetails", address);
        asset.put("location", "0,0");
        asset.put("createdTime", Integer.valueOf(42));

        Entity entity = adapter.transformToGenericEntity(asset);
        assertThat(entity.getAttributes()).doesNotContainKey("pointGeometry");
        assertThat(entity.getCreatedTime()).isEqualTo(42L);
    }

    @Test
    public void transformToGenericEntity_locationNumberFormatException_logsWarning() {
        Map<String, Object> asset = new HashMap<>();
        asset.put("applicationNo", "APP-NFE");
        asset.put("location", "1,not-a-number");

        Entity entity = adapter.transformToGenericEntity(asset);
        assertThat(entity.getAttributes()).doesNotContainKey("pointGeometry");
    }

    @Test
    public void transformToGenericEntity_invalidLocationPartsAndDoubleParsing() {
        Map<String, Object> address = new HashMap<>();
        address.put("latitude", "bad");
        address.put("longitude", 1);

        Map<String, Object> asset = new HashMap<>();
        asset.put("applicationNo", "APP-BAD");
        asset.put("addressDetails", address);
        asset.put("location", "a,b,c");

        Entity entity = adapter.transformToGenericEntity(asset);
        assertThat(entity.getAttributes()).doesNotContainKey("pointGeometry");
    }

    @Test
    public void transformToGenericEntity_additionalDetailsGeometryVariants() {
        Map<String, Object> additionalNullWrapper = new HashMap<>();
        additionalNullWrapper.put("geometry", null);
        Map<String, Object> assetNullWrapper = new HashMap<>();
        assetNullWrapper.put("applicationNo", "A1");
        assetNullWrapper.put("additionalDetails", additionalNullWrapper);
        assertThat(adapter.transformToGenericEntity(assetNullWrapper).getAttributes())
                .doesNotContainKey("polygonGeometry");

        Map<String, Object> wrapperNoGeom = new HashMap<>();
        Map<String, Object> additionalNoGeom = new HashMap<>();
        additionalNoGeom.put("geometry", wrapperNoGeom);
        Map<String, Object> assetNoGeom = new HashMap<>();
        assetNoGeom.put("applicationNo", "A2");
        assetNoGeom.put("additionalDetails", additionalNoGeom);
        assertThat(adapter.transformToGenericEntity(assetNoGeom).getAttributes())
                .doesNotContainKey("polygonGeometry");

        Map<String, Object> geometryWrapper = new HashMap<>();
        geometryWrapper.put("geometry", null);
        Map<String, Object> additionalNullGeometry = new HashMap<>();
        additionalNullGeometry.put("geometry", geometryWrapper);
        Map<String, Object> assetNullGeometry = new HashMap<>();
        assetNullGeometry.put("applicationNo", "A3");
        assetNullGeometry.put("additionalDetails", additionalNullGeometry);
        assertThat(adapter.transformToGenericEntity(assetNullGeometry).getAttributes())
                .doesNotContainKey("polygonGeometry");
    }

    @Test
    public void transformToGenericEntity_stringLatitudeParsed() {
        Map<String, Object> address = new HashMap<>();
        address.put("latitude", "15.5");
        address.put("longitude", 25.5);

        Map<String, Object> asset = new HashMap<>();
        asset.put("applicationNo", "APP-STR");
        asset.put("addressDetails", address);

        Entity entity = adapter.transformToGenericEntity(asset);
        assertThat(entity.getAttributes()).containsKey("pointGeometry");
    }

    @Test
    public void transformToGenericEntity_nonPolygonGeometryIgnored() {
        Map<String, Object> geometry = new HashMap<>();
        geometry.put("type", "LineString");

        Map<String, Object> geometryWrapper = new HashMap<>();
        geometryWrapper.put("geometry", geometry);

        Map<String, Object> additional = new HashMap<>();
        additional.put("geometry", geometryWrapper);

        Map<String, Object> asset = new HashMap<>();
        asset.put("applicationNo", "APP-LINE");
        asset.put("additionalDetails", additional);

        Entity entity = adapter.transformToGenericEntity(asset);
        assertThat(entity.getAttributes()).doesNotContainKey("polygonGeometry");
    }

    @Test
    public void transformToGenericEntity_doubleInstanceLatitude() {
        Map<String, Object> address = new HashMap<>();
        address.put("latitude", Double.valueOf(11.0));
        address.put("longitude", Double.valueOf(22.0));

        Map<String, Object> asset = new HashMap<>();
        asset.put("applicationNo", "APP-DBL");
        asset.put("addressDetails", address);

        Entity entity = adapter.transformToGenericEntity(asset);
        assertThat(entity.getAttributes()).containsKey("pointGeometry");
    }

    @Test
    public void transformToGenericEntity_additionalDetailsWithoutGeometryKey() {
        Map<String, Object> additional = new HashMap<>();
        additional.put("notes", "no geometry");
        Map<String, Object> asset = new HashMap<>();
        asset.put("applicationNo", "APP-NO-GEO");
        asset.put("additionalDetails", additional);
        assertThat(adapter.transformToGenericEntity(asset).getAttributes()).doesNotContainKey("polygonGeometry");
    }

    @Test
    public void transformToGenericEntity_addressExplicitNullLongitude() {
        Map<String, Object> address = new HashMap<>();
        address.put("latitude", 12.0);
        address.put("longitude", null);
        Map<String, Object> asset = new HashMap<>();
        asset.put("applicationNo", "APP-NULL-LON");
        asset.put("addressDetails", address);
        assertThat(adapter.transformToGenericEntity(asset).getAttributes()).doesNotContainKey("pointGeometry");
    }

    @Test
    public void transformToGenericEntity_addressExplicitNullLatitude() {
        Map<String, Object> address = new HashMap<>();
        address.put("latitude", null);
        address.put("longitude", 12.0);
        Map<String, Object> asset = new HashMap<>();
        asset.put("applicationNo", "APP-NULL-LAT");
        asset.put("addressDetails", address);
        assertThat(adapter.transformToGenericEntity(asset).getAttributes()).doesNotContainKey("pointGeometry");
    }

    @Test
    public void transformToGenericEntity_addressMissingLatitudeKey() {
        Map<String, Object> address = new HashMap<>();
        address.put("longitude", 77.0);
        Map<String, Object> asset = new HashMap<>();
        asset.put("applicationNo", "APP-NO-LAT");
        asset.put("addressDetails", address);
        assertThat(adapter.transformToGenericEntity(asset).getAttributes()).doesNotContainKey("pointGeometry");
    }

    @Test
    public void transformToGenericEntity_locationWithZeroLatitude_skipsPoint() {
        Map<String, Object> asset = new HashMap<>();
        asset.put("applicationNo", "APP-ZERO-LAT");
        asset.put("location", "0,5");
        assertThat(adapter.transformToGenericEntity(asset).getAttributes()).doesNotContainKey("pointGeometry");
    }

    @Test
    public void transformToGenericEntity_locationWithZeroLongitude_skipsPoint() {
        Map<String, Object> asset = new HashMap<>();
        asset.put("applicationNo", "APP-ZERO-LON");
        asset.put("location", "5,0");
        assertThat(adapter.transformToGenericEntity(asset).getAttributes()).doesNotContainKey("pointGeometry");
    }

    @Test
    public void transformToGenericEntity_addressZeroLongitude_skipsPoint() {
        Map<String, Object> address = new HashMap<>();
        address.put("latitude", 12.0);
        address.put("longitude", 0.0);
        Map<String, Object> asset = new HashMap<>();
        asset.put("applicationNo", "APP-ADDR-ZERO-LON");
        asset.put("addressDetails", address);
        assertThat(adapter.transformToGenericEntity(asset).getAttributes()).doesNotContainKey("pointGeometry");
    }

    @Test
    public void transformToGenericEntity_addressZeroLatitude_skipsPoint() {
        Map<String, Object> address = new HashMap<>();
        address.put("latitude", 0.0);
        address.put("longitude", 12.0);
        Map<String, Object> asset = new HashMap<>();
        asset.put("applicationNo", "APP-ADDR-ZERO");
        asset.put("addressDetails", address);
        assertThat(adapter.transformToGenericEntity(asset).getAttributes()).doesNotContainKey("pointGeometry");
    }

    @Test
    public void fetchEntities_nullAssetsListHandled() {
        Map<String, Object> response = new HashMap<>();
        response.put("Assets", new ArrayList<Map<String, Object>>());
        GisRequest request = GisTestData.gisRequest();
        when(serviceRequestRepository.fetchResult(any(), any())).thenReturn(Optional.of(response));

        assertThat(adapter.fetchEntities(request)).isEmpty();
    }
}