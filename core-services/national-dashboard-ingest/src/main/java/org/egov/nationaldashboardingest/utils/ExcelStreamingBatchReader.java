package org.egov.nationaldashboardingest.utils;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.DateUtil;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.egov.common.contract.request.RequestInfo;
import org.egov.nationaldashboardingest.config.ApplicationProperties;
import org.egov.nationaldashboardingest.web.models.Data;
import org.egov.nationaldashboardingest.web.models.IngestRequest;
import org.egov.nationaldashboardingest.web.models.IngestRowData;
import org.springframework.stereotype.Component;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;

@Slf4j
@Component
@RequiredArgsConstructor
public class ExcelStreamingBatchReader {

    private final ObjectMapper objectMapper;
    private final ApplicationProperties applicationProperties;

    public int processExcelFileInBatches(File excelFile, Consumer<List<IngestRowData>> batchProcessor) {
        List<IngestRowData> currentBatch = new ArrayList<>();
        AtomicReference<RequestInfo> commonRequestInfoHolder = new AtomicReference<>();

        try (InputStream inputStream = new FileInputStream(excelFile);
                Workbook workbook = WorkbookFactory.create(inputStream)) {
            int totalRowsProcessed = processWorkbookRows(workbook, commonRequestInfoHolder, currentBatch,
                    batchProcessor);
            log.info("Finished streaming Excel file. Total data rows processed: {}", totalRowsProcessed);
            return totalRowsProcessed;
        } catch (IOException e) {
            log.error("Error while reading Excel file in batches", e);
            throw new UncheckedIOException("Failed to read Excel file rows: " + e.getMessage(), e);
        }
    }

    private int processWorkbookRows(Workbook workbook, AtomicReference<RequestInfo> commonRequestInfoHolder,
            List<IngestRowData> currentBatch, Consumer<List<IngestRowData>> batchProcessor) {
        Sheet sheet = workbook.getSheetAt(0);
        Iterator<Row> rowIterator = sheet.rowIterator();
        int totalRowsProcessed = 0;
        int batchSize = applicationProperties.getBatchSize();

        while (rowIterator.hasNext()) {
            Row row = rowIterator.next();
            if (isRowEmpty(row)) {
                continue;
            }

            List<IngestRowData> dataRows = parseDataRowsFromRow(row, commonRequestInfoHolder);
            for (IngestRowData rowData : dataRows) {
                if (rowData.getRequestInfo() == null && commonRequestInfoHolder.get() != null) {
                    rowData.setRequestInfo(commonRequestInfoHolder.get());
                }
                currentBatch.add(rowData);
                totalRowsProcessed++;

                if (currentBatch.size() == batchSize) {
                    batchProcessor.accept(new ArrayList<>(currentBatch));
                    currentBatch.clear();
                }
            }
        }

        dispatchFinalBatch(commonRequestInfoHolder, currentBatch, batchProcessor);
        return totalRowsProcessed;
    }

    private static void dispatchFinalBatch(AtomicReference<RequestInfo> commonRequestInfoHolder,
            List<IngestRowData> currentBatch, Consumer<List<IngestRowData>> batchProcessor) {
        if (currentBatch.isEmpty()) {
            return;
        }
        if (commonRequestInfoHolder.get() != null) {
            for (IngestRowData rowData : currentBatch) {
                if (rowData.getRequestInfo() == null) {
                    rowData.setRequestInfo(commonRequestInfoHolder.get());
                }
            }
        }
        batchProcessor.accept(new ArrayList<>(currentBatch));
        currentBatch.clear();
    }

    private List<IngestRowData> parseDataRowsFromRow(Row row, AtomicReference<RequestInfo> commonRequestInfoHolder) {
        List<IngestRowData> fromJson = parseJsonCells(row, commonRequestInfoHolder);
        if (!fromJson.isEmpty()) {
            return fromJson;
        }
        return parseColumnLayoutRow(row, commonRequestInfoHolder);
    }

    private List<IngestRowData> parseJsonCells(Row row, AtomicReference<RequestInfo> commonRequestInfoHolder) {
        for (int i = 0; i < row.getLastCellNum(); i++) {
            Cell cell = row.getCell(i);
            if (cell == null) {
                continue;
            }

            String cellValue = getCellValueAsString(cell).trim();
            if (!cellValue.startsWith("{") || !cellValue.endsWith("}")) {
                continue;
            }

            List<IngestRowData> ingestRequestRows = tryParseIngestRequestJson(cellValue, commonRequestInfoHolder, i);
            if (!ingestRequestRows.isEmpty()) {
                return ingestRequestRows;
            }

            List<IngestRowData> dataRows = tryParseDataJson(cellValue, commonRequestInfoHolder, i);
            if (!dataRows.isEmpty()) {
                return dataRows;
            }
        }
        return Collections.emptyList();
    }

    private List<IngestRowData> tryParseIngestRequestJson(String cellValue,
            AtomicReference<RequestInfo> commonRequestInfoHolder, int cellIndex) {
        if (!cellValue.contains("\"Data\"") && !cellValue.contains("\"data\"")
                && !cellValue.contains("\"RequestInfo\"")) {
            return Collections.emptyList();
        }
        try {
            IngestRequest ingestRequest = objectMapper.readValue(cellValue, IngestRequest.class);
            if (ingestRequest == null || ingestRequest.getIngestData() == null
                    || ingestRequest.getIngestData().isEmpty()) {
                return Collections.emptyList();
            }

            if (ingestRequest.getRequestInfo() != null && commonRequestInfoHolder.get() == null) {
                commonRequestInfoHolder.set(ingestRequest.getRequestInfo());
                log.info("Extracted common RequestInfo from 1st row object of Excel: apiId={}, msgId={}",
                        ingestRequest.getRequestInfo().getApiId(), ingestRequest.getRequestInfo().getMsgId());
            }

            RequestInfo rowReqInfo = ingestRequest.getRequestInfo() != null
                    ? ingestRequest.getRequestInfo()
                    : commonRequestInfoHolder.get();

            List<IngestRowData> rowDataList = new ArrayList<>();
            for (Data dataItem : ingestRequest.getIngestData()) {
                rowDataList.add(IngestRowData.builder().requestInfo(rowReqInfo).data(dataItem).build());
            }
            return rowDataList;
        } catch (JsonProcessingException e) {
            log.debug("Cell {} is not a valid IngestRequest JSON: {}", cellIndex, e.getMessage());
            return Collections.emptyList();
        }
    }

    private List<IngestRowData> tryParseDataJson(String cellValue, AtomicReference<RequestInfo> commonRequestInfoHolder,
            int cellIndex) {
        try {
            Data dataObj = objectMapper.readValue(cellValue, Data.class);
            if (dataObj == null || (dataObj.getDate() == null && dataObj.getUlb() == null)) {
                return Collections.emptyList();
            }
            return Collections.singletonList(IngestRowData.builder()
                    .requestInfo(commonRequestInfoHolder.get())
                    .data(dataObj)
                    .build());
        } catch (JsonProcessingException e) {
            log.debug("Cell {} is not a valid Data JSON: {}", cellIndex, e.getMessage());
            return Collections.emptyList();
        }
    }

    private List<IngestRowData> parseColumnLayoutRow(Row row, AtomicReference<RequestInfo> commonRequestInfoHolder) {
        try {
            String date = getCellValueAsString(row.getCell(0)).trim();
            if (StringUtils.isBlank(date) || "date".equalsIgnoreCase(date) || "payload_json".equalsIgnoreCase(date)) {
                return Collections.emptyList();
            }

            String module = getCellValueAsString(row.getCell(1)).trim();
            String state = getCellValueAsString(row.getCell(2)).trim();
            String ulb = getCellValueAsString(row.getCell(3)).trim();
            String ward = getCellValueAsString(row.getCell(4)).trim();
            String region = getCellValueAsString(row.getCell(5)).trim();
            String metricsJson = getCellValueAsString(row.getCell(6)).trim();

            HashMap<String, Object> metricsMap = parseMetricsColumn(metricsJson);

            Data dataRow = Data.builder()
                    .date(date)
                    .module(module)
                    .state(state)
                    .ulb(ulb)
                    .ward(ward)
                    .region(region)
                    .metrics(metricsMap)
                    .build();

            return Collections.singletonList(IngestRowData.builder()
                    .requestInfo(commonRequestInfoHolder.get())
                    .data(dataRow)
                    .build());
        } catch (JsonProcessingException e) {
            log.warn("Skipping row {}: unable to parse metrics JSON - {}", row.getRowNum(), e.getMessage());
            return Collections.emptyList();
        }
    }

    private HashMap<String, Object> parseMetricsColumn(String metricsJson) throws JsonProcessingException {
        if (StringUtils.isNotBlank(metricsJson) && metricsJson.startsWith("{")) {
            return objectMapper.readValue(metricsJson, HashMap.class);
        }
        return new HashMap<>();
    }

    private String getCellValueAsString(Cell cell) {
        if (cell == null) {
            return "";
        }
        switch (cell.getCellType()) {
            case STRING:
                return cell.getStringCellValue();
            case NUMERIC:
                if (DateUtil.isCellDateFormatted(cell)) {
                    return cell.getDateCellValue().toString();
                }
                return String.valueOf(cell.getNumericCellValue());
            case BOOLEAN:
                return String.valueOf(cell.getBooleanCellValue());
            case FORMULA:
                return cell.getCellFormula();
            default:
                return "";
        }
    }

    private boolean isRowEmpty(Row row) {
        if (row == null) {
            return true;
        }
        for (int c = row.getFirstCellNum(); c < row.getLastCellNum(); c++) {
            Cell cell = row.getCell(c);
            if (cell != null && cell.getCellType() != CellType.BLANK && StringUtils.isNotBlank(cell.toString())) {
                return false;
            }
        }
        return true;
    }
}