package org.egov.nationaldashboardingest.utils;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.egov.nationaldashboardingest.config.ApplicationProperties;
import org.egov.nationaldashboardingest.web.models.IngestRowData;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DelimitedStreamingBatchReaderCoverageTest {

    @Mock
    private ApplicationProperties applicationProperties;

    private DelimitedStreamingBatchReader reader;

    @BeforeEach
    void setUp() {
        reader = new DelimitedStreamingBatchReader(new ObjectMapper(), applicationProperties);
        when(applicationProperties.getBatchSize()).thenReturn(100);
    }

    @Test
    void semicolonDelimiter_andScalarTypes() throws IOException {
        File tempFile = File.createTempFile("semi_", ".csv");
        tempFile.deleteOnExit();
        try (FileWriter w = new FileWriter(tempFile)) {
            w.write("date;module;state;ulb;ward;region;flag;count;amount;big;cess.RESIDENTIAL\n");
            w.write("15-09-2024;PGR;pb;pb.city;W1;R;true;42;3.5;30000000000;10.5\n");
        }
        List<IngestRowData> rows = new ArrayList<>();
        assertEquals(1, reader.processDelimitedFileInBatches(tempFile, null, rows::addAll));
        var metrics = rows.get(0).getData().getMetrics();
        assertEquals(true, metrics.get("flag"));
        assertEquals(42, metrics.get("count"));
        assertEquals(3.5, metrics.get("amount"));
        assertEquals(30000000000L, metrics.get("big"));
        assertTrue(metrics.containsKey("cess"));
    }

    @Test
    void twoPartBucketHeader_usesDefaultGroupBy() throws IOException {
        File tempFile = File.createTempFile("two_part_", ".psv");
        tempFile.deleteOnExit();
        try (FileWriter w = new FileWriter(tempFile)) {
            w.write("date|module|state|ulb|ward|region|rebate.COMMERCIAL\n");
            w.write("15-09-2024|PT|pb|pb.city|W1|R|5\n");
        }
        List<IngestRowData> rows = new ArrayList<>();
        reader.processDelimitedFileInBatches(tempFile, "|", rows::addAll);
        List<?> rebate = (List<?>) rows.get(0).getData().getMetrics().get("rebate");
        assertEquals(1, rebate.size());
    }

    @Test
    void metricsJsonColumn_merged() throws IOException {
        File tempFile = File.createTempFile("metrics_json_", ".csv");
        tempFile.deleteOnExit();
        try (FileWriter w = new FileWriter(tempFile)) {
            w.write("date|module|state|ulb|ward|region|metrics_json\n");
            w.write("15-09-2024|PGR|pb|pb.city|W1|R|{\"extras\":7}\n");
        }
        List<IngestRowData> rows = new ArrayList<>();
        reader.processDelimitedFileInBatches(tempFile, "|", rows::addAll);
        assertEquals(7, rows.get(0).getData().getMetrics().get("extras"));
    }

    @Test
    void invalidMetricsJsonLineSkipped() throws IOException {
        File tempFile = File.createTempFile("bad_json_", ".csv");
        tempFile.deleteOnExit();
        try (FileWriter w = new FileWriter(tempFile)) {
            w.write("date,module,state,ulb,ward,region,metrics_json\n");
            w.write("15-09-2024,PGR,pb,pb.city,W1,R,{broken\n");
            w.write("16-09-2024,PGR,pb,pb.city,W1,R,\n");
        }
        List<IngestRowData> rows = new ArrayList<>();
        assertEquals(1, reader.processDelimitedFileInBatches(tempFile, null, rows::addAll));
    }

    @Test
    void buildRowRequestInfo_uuidOnlyUsesStateTenant() throws IOException {
        File tempFile = File.createTempFile("uuid_", ".csv");
        tempFile.deleteOnExit();
        try (FileWriter w = new FileWriter(tempFile)) {
            w.write("date,module,state,ulb,ward,region,user_uuid\n");
            w.write("15-09-2024,PGR,pb,,W1,R,uuid-123\n");
        }
        List<IngestRowData> rows = new ArrayList<>();
        reader.processDelimitedFileInBatches(tempFile, null, rows::addAll);
        assertEquals("uuid-123", rows.get(0).getRequestInfo().getUserInfo().getUuid());
        assertEquals("pb", rows.get(0).getRequestInfo().getUserInfo().getTenantId());
    }

    @Test
    void customDelimiterOverride() throws IOException {
        File tempFile = File.createTempFile("custom_", ".txt");
        tempFile.deleteOnExit();
        try (FileWriter w = new FileWriter(tempFile)) {
            w.write("date#module#state#ulb#ward#region#assessments\n");
            w.write("15-09-2024#PGR#pb#pb.city#W1#R#9\n");
        }
        List<IngestRowData> rows = new ArrayList<>();
        reader.processDelimitedFileInBatches(tempFile, "#", rows::addAll);
        assertEquals(9, rows.get(0).getData().getMetrics().get("assessments"));
    }

    @Test
    void missingFileThrowsUncheckedIOException() {
        File missing = new File("/tmp/does-not-exist-delimited-" + System.nanoTime() + ".csv");
        assertThrows(UncheckedIOException.class,
                () -> reader.processDelimitedFileInBatches(missing, null, list -> {}));
    }
}