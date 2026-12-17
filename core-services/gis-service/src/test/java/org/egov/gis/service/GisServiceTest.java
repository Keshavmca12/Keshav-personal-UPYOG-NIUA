package org.egov.gis.service;

import org.egov.gis.interfaces.MunicipalServiceAdapter;
import org.egov.gis.models.Entity;
import org.egov.gis.models.GisRequest;
import org.egov.gis.models.GisResponse;
import org.egov.gis.support.GisTestData;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.MockitoJUnitRunner;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@RunWith(MockitoJUnitRunner.class)
public class GisServiceTest {

    @Mock
    private ServiceRegistry serviceRegistry;

    @Mock
    private MunicipalServiceAdapter adapter;

    @InjectMocks
    private GisService gisService;

    @Test
    public void getEntitiesWithPoints_enrichesPointGeometryWhenMissing() {
        GisRequest request = GisTestData.gisRequest();
        Entity entity = Entity.builder()
                .id("e1")
                .attributes(new HashMap<>())
                .build();
        Map<String, Object> point = new HashMap<>();
        point.put("type", "Point");
        List<Entity> entities = new ArrayList<>();
        entities.add(entity);

        when(serviceRegistry.getAdapter("PT")).thenReturn(adapter);
        when(adapter.fetchEntities(request)).thenReturn(entities);
        when(adapter.extractPointGeometry(entity)).thenReturn(point);

        GisResponse response = gisService.getEntitiesWithPoints(request);

        assertThat(response.getTotalCount()).isEqualTo(1);
        assertThat(response.getTenantId()).isEqualTo("pb.amritsar");
        assertThat(entity.getAttributes()).containsEntry("pointGeometry", point);
        verify(adapter).extractPointGeometry(entity);
    }

    @Test
    public void getEntitiesWithPoints_nullExtractedGeometry_skipsPut() {
        GisRequest request = GisTestData.gisRequest();
        Entity entity = Entity.builder().id("e1").attributes(new HashMap<>()).build();
        when(serviceRegistry.getAdapter("PT")).thenReturn(adapter);
        when(adapter.fetchEntities(request)).thenReturn(new ArrayList<Entity>() {{
            add(entity);
        }});
        when(adapter.extractPointGeometry(entity)).thenReturn(null);

        gisService.getEntitiesWithPoints(request);
        assertThat(entity.getAttributes()).doesNotContainKey("pointGeometry");
    }

    @Test
    public void getEntitiesWithPolygons_existingPolygonGeometry_skipsExtract() {
        GisRequest request = GisTestData.gisRequest();
        Entity entity = Entity.builder().id("e1").attributes(new HashMap<String, Object>() {{
            put("polygonGeometry", new HashMap<>());
        }}).build();
        when(serviceRegistry.getAdapter("PT")).thenReturn(adapter);
        when(adapter.fetchEntities(request)).thenReturn(new ArrayList<Entity>() {{
            add(entity);
        }});

        gisService.getEntitiesWithPolygons(request);
        assertThat(entity.getAttributes()).containsKey("polygonGeometry");
    }

    @Test
    public void getEntitiesWithPolygons_nullExtractedGeometry_skipsPut() {
        GisRequest request = GisTestData.gisRequest();
        Entity entity = Entity.builder().id("e1").attributes(new HashMap<>()).build();
        when(serviceRegistry.getAdapter("PT")).thenReturn(adapter);
        when(adapter.fetchEntities(request)).thenReturn(new ArrayList<Entity>() {{
            add(entity);
        }});
        when(adapter.extractPolygonGeometry(entity)).thenReturn(null);

        gisService.getEntitiesWithPolygons(request);
        assertThat(entity.getAttributes()).doesNotContainKey("polygonGeometry");
    }

    @Test
    public void getEntitiesWithPoints_skipsExtractWhenGeometryPresent() {
        GisRequest request = GisTestData.gisRequest();
        Entity entity = GisTestData.entityWithPointGeometry();
        when(serviceRegistry.getAdapter("PT")).thenReturn(adapter);
        when(adapter.fetchEntities(request)).thenReturn(new ArrayList<Entity>() {{
            add(entity);
        }});

        gisService.getEntitiesWithPoints(request);

        verify(adapter).fetchEntities(request);
    }

    @Test
    public void getEntitiesWithPolygons_enrichesPolygonGeometry() {
        GisRequest request = GisTestData.gisRequest();
        Entity entity = Entity.builder().id("e1").attributes(new HashMap<>()).build();
        Map<String, Object> polygon = new HashMap<>();
        when(serviceRegistry.getAdapter("PT")).thenReturn(adapter);
        when(adapter.fetchEntities(request)).thenReturn(new ArrayList<Entity>() {{
            add(entity);
        }});
        when(adapter.extractPolygonGeometry(entity)).thenReturn(polygon);

        GisResponse response = gisService.getEntitiesWithPolygons(request);

        assertThat(response.getBusinessService()).isEqualTo("PT");
        assertThat(response.getTotalCount()).isEqualTo(1);
        assertThat(entity.getAttributes()).containsEntry("polygonGeometry", polygon);
    }

    @Test
    public void getAvailableBusinessServices_delegatesToRegistry() {
        List<String> services = new ArrayList<>();
        services.add("PT");
        when(serviceRegistry.getAvailableBusinessServices()).thenReturn(services);
        assertThat(gisService.getAvailableBusinessServices()).containsExactly("PT");
    }
}