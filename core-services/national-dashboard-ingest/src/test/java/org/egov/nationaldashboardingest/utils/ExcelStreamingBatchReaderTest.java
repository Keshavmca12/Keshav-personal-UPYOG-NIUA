package org.egov.nationaldashboardingest.utils;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.xssf.usermodel.XSSFRow;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.egov.common.contract.request.RequestInfo;
import org.egov.nationaldashboardingest.config.ApplicationProperties;
import org.egov.nationaldashboardingest.web.models.Data;
import org.egov.nationaldashboardingest.web.models.IngestRequest;
import org.egov.nationaldashboardingest.web.models.IngestRowData;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import java.io.File;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ExcelStreamingBatchReaderTest {

    @Mock
    private ApplicationProperties applicationProperties;

    private final ObjectMapper objectMapper = new ObjectMapper();
    private ExcelStreamingBatchReader reader;

    @BeforeEach
    void setUp() {
        lenient().when(applicationProperties.getBatchSize()).thenReturn(2);
        reader = new ExcelStreamingBatchReader(objectMapper, applicationProperties);
    }

    @Test
    void processExcelFileInBatches_columnLayout() throws Exception {
        File xlsx = File.createTempFile("bulk-excel-", ".xlsx");
        try (XSSFWorkbook workbook = new XSSFWorkbook()) {
            XSSFSheet sheet = workbook.createSheet();
            XSSFRow header = sheet.createRow(0);
            header.createCell(0).setCellValue("date");
            XSSFRow row = sheet.createRow(1);
            row.createCell(0).setCellValue("01-01-2020");
            row.createCell(1).setCellValue("COMMON");
            row.createCell(2).setCellValue("Punjab");
            row.createCell(3).setCellValue("pg.citya");
            row.createCell(4).setCellValue("W1");
            row.createCell(5).setCellValue("Region");
            row.createCell(6).setCellValue("{\"onboardedUlbsCount\":3}");
            try (FileOutputStream out = new FileOutputStream(xlsx)) {
                workbook.write(out);
            }
        }

        List<IngestRowData> collected = new ArrayList<>();
        int processed = reader.processExcelFileInBatches(xlsx, collected::addAll);
        assertEquals(1, processed);
        assertEquals(1, collected.size());
        Data data = collected.get(0).getData();
        assertEquals("COMMON", data.getModule());
        assertEquals(3, data.getMetrics().get("onboardedUlbsCount"));
    }

    @Test
    void processExcelFileInBatches_jsonCell() throws Exception {
        File xlsx = File.createTempFile("bulk-json-", ".xlsx");
        String json = objectMapper.writeValueAsString(Data.builder()
                .date("01-01-2020").module("PGR").state("pb").ulb("pb.city").ward("w").region("r")
                .metrics(new HashMap<>()).build());
        try (XSSFWorkbook workbook = new XSSFWorkbook()) {
            XSSFSheet sheet = workbook.createSheet();
            sheet.createRow(0).createCell(0).setCellValue("payload_json");
            sheet.createRow(1).createCell(0).setCellValue(json);
            try (FileOutputStream out = new FileOutputStream(xlsx)) {
                workbook.write(out);
            }
        }

        List<IngestRowData> collected = new ArrayList<>();
        int processed = reader.processExcelFileInBatches(xlsx, collected::addAll);
        assertEquals(1, processed);
        assertEquals("PGR", collected.get(0).getData().getModule());
    }

    @Test
    void processExcelFileInBatches_flushesWhenBatchSizeReached() throws Exception {
        File xlsx = File.createTempFile("bulk-batch-", ".xlsx");
        try (XSSFWorkbook workbook = new XSSFWorkbook()) {
            XSSFSheet sheet = workbook.createSheet();
            sheet.createRow(0).createCell(0).setCellValue("date");
            for (int i = 1; i <= 3; i++) {
                XSSFRow row = sheet.createRow(i);
                row.createCell(0).setCellValue("01-01-2020");
                row.createCell(1).setCellValue("COMMON");
                row.createCell(2).setCellValue("Punjab");
                row.createCell(3).setCellValue("pg.citya");
                row.createCell(4).setCellValue("W" + i);
                row.createCell(5).setCellValue("Region");
                row.createCell(6).setCellValue("{\"onboardedUlbsCount\":" + i + "}");
            }
            try (FileOutputStream out = new FileOutputStream(xlsx)) {
                workbook.write(out);
            }
        }

        List<List<IngestRowData>> batches = new ArrayList<>();
        int processed = reader.processExcelFileInBatches(xlsx, batches::add);
        assertEquals(3, processed);
        assertTrue(batches.size() >= 2);
    }

    @Test
    void processExcelFileInBatches_ingestRequestJsonCell() throws Exception {
        File xlsx = File.createTempFile("bulk-ingest-req-", ".xlsx");
        Data data = Data.builder().date("01-01-2020").module("COMMON").state("pb").ulb("pb.city").ward("w")
                .region("r").metrics(new HashMap<>()).build();
        RequestInfo requestInfo = RequestInfo.builder().apiId("api").msgId("msg").build();
        IngestRequest ingestRequest = IngestRequest.builder().requestInfo(requestInfo).ingestData(List.of(data)).build();
        String json = objectMapper.writeValueAsString(ingestRequest);
        try (XSSFWorkbook workbook = new XSSFWorkbook()) {
            XSSFSheet sheet = workbook.createSheet();
            sheet.createRow(0).createCell(0).setCellValue("payload_json");
            sheet.createRow(1).createCell(0).setCellValue(json);
            try (FileOutputStream out = new FileOutputStream(xlsx)) {
                workbook.write(out);
            }
        }

        List<IngestRowData> collected = new ArrayList<>();
        assertEquals(1, reader.processExcelFileInBatches(xlsx, collected::addAll));
        assertEquals("msg", collected.get(0).getRequestInfo().getMsgId());
    }

    @Test
    void processExcelFileInBatches_skipsHeaderAndBlankRows() throws Exception {
        File xlsx = File.createTempFile("bulk-skip-", ".xlsx");
        try (XSSFWorkbook workbook = new XSSFWorkbook()) {
            XSSFSheet sheet = workbook.createSheet();
            sheet.createRow(0).createCell(0).setCellValue("date");
            sheet.createRow(1);
            XSSFRow row = sheet.createRow(2);
            row.createCell(0).setCellValue(44927); // Excel serial for a date-like numeric cell path
            row.createCell(1).setCellValue("COMMON");
            row.createCell(2).setCellValue("pb");
            row.createCell(3).setCellValue("pb.city");
            row.createCell(4).setCellValue("w");
            row.createCell(5).setCellValue("r");
            row.createCell(6).setCellValue("not-json-metrics");
            try (FileOutputStream out = new FileOutputStream(xlsx)) {
                workbook.write(out);
            }
        }

        List<IngestRowData> collected = new ArrayList<>();
        int processed = reader.processExcelFileInBatches(xlsx, collected::addAll);
        assertEquals(1, processed);
        assertTrue(collected.get(0).getData().getMetrics().isEmpty());
    }

    @Test
    void processExcelFileInBatches_missingFileThrows() {
        File missing = new File("/tmp/does-not-exist-ndi-" + System.nanoTime() + ".xlsx");
        assertThrows(java.io.UncheckedIOException.class,
                () -> reader.processExcelFileInBatches(missing, list -> {
                }));
    }

    @Test
    void processExcelFileInBatches_booleanAndFormulaCells() throws Exception {
        File xlsx = File.createTempFile("bulk-cells-", ".xlsx");
        try (XSSFWorkbook workbook = new XSSFWorkbook()) {
            XSSFSheet sheet = workbook.createSheet();
            sheet.createRow(0).createCell(0).setCellValue("date");
            XSSFRow row = sheet.createRow(1);
            row.createCell(0).setCellValue("01-01-2020");
            row.createCell(1).setCellValue("COMMON");
            row.createCell(2).setCellValue("pb");
            row.createCell(3).setCellValue("pb.city");
            row.createCell(4).setCellValue("w");
            row.createCell(5).setCellValue("r");
            row.createCell(6).setCellValue(true);
            var formulaCell = row.createCell(7);
            formulaCell.setCellFormula("SUM(1,1)");
            try (FileOutputStream out = new FileOutputStream(xlsx)) {
                workbook.write(out);
            }
        }
        List<IngestRowData> collected = new ArrayList<>();
        assertEquals(1, reader.processExcelFileInBatches(xlsx, collected::addAll));
        assertEquals("COMMON", collected.get(0).getData().getModule());
    }

    @Test
    void processExcelFileInBatches_invalidMetricsJsonSkipsRow() throws Exception {
        File xlsx = File.createTempFile("bulk-bad-metrics-", ".xlsx");
        try (XSSFWorkbook workbook = new XSSFWorkbook()) {
            XSSFSheet sheet = workbook.createSheet();
            sheet.createRow(0).createCell(0).setCellValue("date");
            XSSFRow row = sheet.createRow(1);
            row.createCell(0).setCellValue("01-01-2020");
            row.createCell(1).setCellValue("COMMON");
            row.createCell(2).setCellValue("pb");
            row.createCell(3).setCellValue("pb.city");
            row.createCell(4).setCellValue("w");
            row.createCell(5).setCellValue("r");
            row.createCell(6).setCellValue("{not-valid-json");
            try (FileOutputStream out = new FileOutputStream(xlsx)) {
                workbook.write(out);
            }
        }
        List<IngestRowData> collected = new ArrayList<>();
        assertEquals(0, reader.processExcelFileInBatches(xlsx, collected::addAll));
    }
}