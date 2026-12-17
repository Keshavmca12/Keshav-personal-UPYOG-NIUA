package org.egov.nationaldashboardingest.repository;

import org.egov.nationaldashboardingest.config.ApplicationProperties;
import org.egov.nationaldashboardingest.producer.Producer;
import org.egov.nationaldashboardingest.web.models.BulkIngestJob;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BulkIngestJobRepositoryTest {

    @Mock
    private JdbcTemplate jdbcTemplate;
    @Mock
    private Producer producer;
    @Mock
    private ApplicationProperties applicationProperties;

    @InjectMocks
    private BulkIngestJobRepository bulkIngestJobRepository;

    @Test
    void findByFileName_found() {
        BulkIngestJob job = BulkIngestJob.builder().id("1").fileName("f").build();
        when(jdbcTemplate.queryForObject(anyString(), any(BeanPropertyRowMapper.class), eq("f"))).thenReturn(job);
        Optional<BulkIngestJob> result = bulkIngestJobRepository.findByFileName("f");
        assertTrue(result.isPresent());
    }

    @Test
    void findByFileName_empty() {
        when(jdbcTemplate.queryForObject(anyString(), any(BeanPropertyRowMapper.class), eq("f")))
                .thenThrow(new EmptyResultDataAccessException(1));
        assertTrue(bulkIngestJobRepository.findByFileName("f").isEmpty());
    }

    @Test
    void savePushesKafkaEvent() {
        when(applicationProperties.getSaveBulkIngestJobTopic()).thenReturn("save-topic");
        BulkIngestJob job = BulkIngestJob.builder().id("1").fileName("f").build();
        bulkIngestJobRepository.save(job);
        verify(producer).push(eq("save-topic"), any());
    }

    @Test
    void saveNullJobNoOp() {
        bulkIngestJobRepository.save(null);
        verifyNoInteractions(producer);
    }

    @Test
    void updateJobStatusPushesKafka() {
        when(applicationProperties.getUpdateBulkIngestJobTopic()).thenReturn("update-topic");
        bulkIngestJobRepository.updateJobStatus("1", "COMPLETED", 10, 0, 1L);
        verify(producer).push(eq("update-topic"), any());
    }
}