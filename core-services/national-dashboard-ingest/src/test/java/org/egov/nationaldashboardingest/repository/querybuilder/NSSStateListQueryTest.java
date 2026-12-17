package org.egov.nationaldashboardingest.repository.querybuilder;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(MockitoExtension.class)
class NSSStateListQueryTest {

    @InjectMocks
    private NSSStateListQuery nssStateListQuery;

    @Test
    void getYesterdayDataQuery_containsTableName() {
        String sql = nssStateListQuery.getYesterdayDataQuery();
        assertTrue(sql.contains("nss_ingest_data"));
        assertTrue(sql.contains("split_part"));
    }
}