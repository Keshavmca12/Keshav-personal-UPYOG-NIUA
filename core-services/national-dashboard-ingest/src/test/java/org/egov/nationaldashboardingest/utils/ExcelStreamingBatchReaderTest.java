package org.egov.nationaldashboardingest.utils;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.poi.xssf.usermodel.XSSFRow;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.egov.nationaldashboardingest.config.ApplicationProperties;
import org.egov.nationaldashboardingest.web.models.Data;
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
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ExcelStreamingBatchReaderTest {

    @Mock
    private ApplicationProperties applicationProperties;

    private final ObjectMapper objectMapper = new ObjectMapper();
    private ExcelStreamingBatchReader reader;

    @BeforeEach
    void setUp() {
        when(applicationProperties.getBatchSize()).thenReturn(2);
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
}