package org.egov.nationaldashboardingest.utils;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.CreationHelper;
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
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.io.File;
import java.io.FileOutputStream;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ExcelStreamingBatchReaderCoverageTest {

    @Mock
    private ApplicationProperties applicationProperties;

    private final ObjectMapper objectMapper = new ObjectMapper();
    private ExcelStreamingBatchReader reader;

    @BeforeEach
    void setUp() {
        when(applicationProperties.getBatchSize()).thenReturn(1);
        reader = new ExcelStreamingBatchReader(objectMapper, applicationProperties);
    }

    @Test
    void ingestRequestJsonCell_extractsRequestInfo() throws Exception {
        File xlsx = File.createTempFile("ingest-req-", ".xlsx");
        IngestRequest ingestRequest = IngestRequest.builder()
                .requestInfo(RequestInfo.builder().apiId("api-1").msgId("m-1").build())
                .ingestData(List.of(Data.builder().date("01-01-2020").module("PGR").state("pb").ulb("pb.c")
                        .ward("w").region("r").metrics(new HashMap<>()).build()))
                .build();
        String json = objectMapper.writeValueAsString(ingestRequest);
        try (XSSFWorkbook workbook = new XSSFWorkbook()) {
            XSSFSheet sheet = workbook.createSheet();
            sheet.createRow(0).createCell(0).setCellValue("payload_json");
            sheet.createRow(1).createCell(0).setCellValue(json);
            try (FileOutputStream out = new FileOutputStream(xlsx)) {
                workbook.write(out);
            }
        }
        List<IngestRowData> rows = new ArrayList<>();
        assertEquals(1, reader.processExcelFileInBatches(xlsx, rows::addAll));
        assertEquals("api-1", rows.get(0).getRequestInfo().getApiId());
    }

    @Test
    void batchFlushAndEmptyRowSkipped() throws Exception {
        File xlsx = File.createTempFile("batch-", ".xlsx");
        try (XSSFWorkbook workbook = new XSSFWorkbook()) {
            XSSFSheet sheet = workbook.createSheet();
            sheet.createRow(0).createCell(0).setCellValue("date");
            createDataRow(sheet, 1, "01-01-2020", "PGR");
            sheet.createRow(2);
            createDataRow(sheet, 3, "02-01-2020", "PGR");
            try (FileOutputStream out = new FileOutputStream(xlsx)) {
                workbook.write(out);
            }
        }
        List<List<IngestRowData>> batches = new ArrayList<>();
        assertEquals(2, reader.processExcelFileInBatches(xlsx, batch -> batches.add(new ArrayList<>(batch))));
        assertEquals(2, batches.size());
    }

    @Test
    void cellTypeBranches() throws Exception {
        File xlsx = File.createTempFile("cells-", ".xlsx");
        try (XSSFWorkbook workbook = new XSSFWorkbook()) {
            XSSFSheet sheet = workbook.createSheet();
            sheet.createRow(0).createCell(0).setCellValue("date");
            XSSFRow row = sheet.createRow(1);
            row.createCell(0).setCellValue("01-01-2020");
            row.createCell(1).setCellValue("COMMON");
            row.createCell(2).setCellValue("Punjab");
            row.createCell(3).setCellValue("pg.city");
            row.createCell(4).setCellValue("W1");
            row.createCell(5).setCellValue("R");
            row.createCell(6).setCellValue(true);
            row.createCell(7).setCellValue(99.0);
            CreationHelper helper = workbook.getCreationHelper();
            CellStyle dateStyle = workbook.createCellStyle();
            dateStyle.setDataFormat(helper.createDataFormat().getFormat("m/d/yy"));
            var dateCell = row.createCell(8);
            dateCell.setCellValue(new Date());
            dateCell.setCellStyle(dateStyle);
            row.createCell(9).setCellFormula("SUM(1,1)");
            try (FileOutputStream out = new FileOutputStream(xlsx)) {
                workbook.write(out);
            }
        }
        List<IngestRowData> rows = new ArrayList<>();
        reader.processExcelFileInBatches(xlsx, rows::addAll);
        assertFalse(rows.isEmpty());
    }

    @Test
    void invalidExcelFileThrows() {
        File bad = new File("/tmp/not-excel-" + System.nanoTime());
        assertThrows(UncheckedIOException.class, () -> reader.processExcelFileInBatches(bad, list -> {}));
    }

    private static void createDataRow(XSSFSheet sheet, int rowIdx, String date, String module) {
        XSSFRow row = sheet.createRow(rowIdx);
        row.createCell(0).setCellValue(date);
        row.createCell(1).setCellValue(module);
        row.createCell(2).setCellValue("pb");
        row.createCell(3).setCellValue("pb.city");
        row.createCell(4).setCellValue("W1");
        row.createCell(5).setCellValue("R");
        row.createCell(6).setCellValue("{}");
    }
}