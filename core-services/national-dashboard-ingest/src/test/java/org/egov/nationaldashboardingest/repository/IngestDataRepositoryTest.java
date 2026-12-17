package org.egov.nationaldashboardingest.repository;

import org.egov.nationaldashboardingest.repository.querybuilder.NSSQueryBuilder;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class IngestDataRepositoryTest {

    @Mock
    private JdbcTemplate jdbcTemplate;
    @Mock
    private NSSQueryBuilder queryBuilder;

    @InjectMocks
    private IngestDataRepository ingestDataRepository;

    @Test
    void findIfRecordExists() {
        when(queryBuilder.getNSSSearchQuery(anyList(), any())).thenReturn("SELECT EXISTS(...)");
        when(jdbcTemplate.queryForObject(anyString(), eq(Boolean.class), any(Object[].class))).thenReturn(true);
        assertTrue(ingestDataRepository.findIfRecordExists(List.of("k1")));
    }
}