package org.egov.gis.service;

import org.egov.gis.adapters.AssetServiceAdapter;
import org.egov.gis.adapters.PropertyServiceAdapter;
import org.egov.gis.interfaces.MunicipalServiceAdapter;
import org.junit.Before;
import org.junit.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

public class ServiceRegistryTest {

    private ServiceRegistry registry;

    @Before
    public void setUp() {
        registry = new ServiceRegistry();
        MunicipalServiceAdapter propertyAdapter = mock(PropertyServiceAdapter.class);
        MunicipalServiceAdapter assetAdapter = mock(AssetServiceAdapter.class);
        when(propertyAdapter.getBusinessService()).thenReturn("PT");
        when(assetAdapter.getBusinessService()).thenReturn("ASSET");
        List<MunicipalServiceAdapter> adapters = Arrays.asList(propertyAdapter, assetAdapter);
        ReflectionTestUtils.setField(registry, "adapters", adapters);
        registry.initializeAdapters();
    }

    @Test
    public void getAdapter_returnsRegisteredAdapter() {
        assertThat(registry.getAdapter("PT").getBusinessService()).isEqualTo("PT");
        assertThat(registry.hasAdapter("ASSET")).isTrue();
    }

    @Test
    public void getAdapter_unknownService_throws() {
        assertThatThrownBy(() -> registry.getAdapter("UNKNOWN"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("No adapter found");
    }

    @Test
    public void getAvailableBusinessServices_listsRegisteredKeys() {
        assertThat(registry.getAvailableBusinessServices()).containsExactlyInAnyOrder("PT", "ASSET");
    }
}