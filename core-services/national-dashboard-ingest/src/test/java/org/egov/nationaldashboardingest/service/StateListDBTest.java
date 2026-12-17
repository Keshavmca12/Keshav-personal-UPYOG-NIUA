package org.egov.nationaldashboardingest.service;

import org.egov.nationaldashboardingest.repository.querybuilder.NSSStateListQuery;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class StateListDBTest {

    @Mock
    private JdbcTemplate jdbcTemplate;
    @Mock
    private NSSStateListQuery nssStateListQuery;

    @InjectMocks
    private StateListDB stateListDB;

    @Test
    void findIfRecordExists_runsQuery() {
        when(nssStateListQuery.getYesterdayDataQuery()).thenReturn("SELECT 1");
        org.mockito.Mockito.lenient().doAnswer(invocation -> null).when(jdbcTemplate)
                .query(org.mockito.ArgumentMatchers.anyString(),
                        org.mockito.ArgumentMatchers.<org.springframework.jdbc.core.RowCallbackHandler>any());
        assertNotNull(stateListDB.findIfRecordExists());
    }
}