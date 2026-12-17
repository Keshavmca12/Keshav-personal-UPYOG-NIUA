package org.egov.nationaldashboardingest.repository.querybuilder;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(MockitoExtension.class)
class NSSQueryBuilderTest {

    @InjectMocks
    private NSSQueryBuilder nssQueryBuilder;

    @Test
    void getNSSSearchQuery_withKeys() {
        List<Object> params = new ArrayList<>();
        String sql = nssQueryBuilder.getNSSSearchQuery(List.of("k1", "k2"), params);
        assertTrue(sql.contains("datakey"));
        assertEquals(2, params.size());
    }

    @Test
    void getNSSSearchQuery_emptyKeys() {
        List<Object> params = new ArrayList<>();
        String sql = nssQueryBuilder.getNSSSearchQuery(List.of(), params);
        assertTrue(sql.startsWith("SELECT EXISTS"));
    }
}