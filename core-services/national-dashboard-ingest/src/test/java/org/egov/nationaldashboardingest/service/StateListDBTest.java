package org.egov.nationaldashboardingest.service;

import org.egov.nationaldashboardingest.repository.querybuilder.NSSStateListQuery;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;

import java.sql.ResultSet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class StateListDBTest {

    @Mock
    private JdbcTemplate jdbcTemplate;
    @Mock
    private NSSStateListQuery nssStateListQuery;
    @Mock
    private ResultSet resultSet;

    @InjectMocks
    private StateListDB stateListDB;

    @Test
    void findIfRecordExists_buildsNestedMap() throws Exception {
        when(nssStateListQuery.getYesterdayDataQuery()).thenReturn("SELECT y");
        doAnswer(invocation -> {
            RowMapper<?> mapper = invocation.getArgument(1);
            when(resultSet.getString("state")).thenReturn("Punjab");
            when(resultSet.getString("module")).thenReturn("PGR");
            when(resultSet.getString("ulb")).thenReturn("pb.city");
            mapper.mapRow(resultSet, 0);
            return null;
        }).when(jdbcTemplate).query(eq("SELECT y"), any(RowMapper.class));

        var result = stateListDB.findIfRecordExists();
        assertEquals(1, result.get("Punjab").get("pb.city").size());
        assertEquals("PGR", result.get("Punjab").get("pb.city").get(0));
    }
}