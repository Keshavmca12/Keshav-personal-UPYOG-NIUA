package org.egov.nationaldashboardingest.utils;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.math.NumberUtils;
import org.egov.nationaldashboardingest.config.ApplicationProperties;
import org.egov.nationaldashboardingest.web.models.Data;
import org.egov.nationaldashboardingest.web.models.IngestRowData;
import org.springframework.stereotype.Component;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

@Slf4j
@Component
@RequiredArgsConstructor
public class DelimitedStreamingBatchReader {

    private final ObjectMapper objectMapper;
    private final ApplicationProperties applicationProperties;

    public int processDelimitedFileInBatches(File textFile, String customDelimiter,
            Consumer<List<IngestRowData>> batchProcessor) {
        List<IngestRowData> currentBatch = new ArrayList<>();
        int batchSize = applicationProperties.getBatchSize() > 0 ? applicationProperties.getBatchSize() : 100;

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(new FileInputStream(textFile), StandardCharsets.UTF_8))) {
            int totalRowsProcessed = streamDelimitedRows(reader, textFile, customDelimiter, batchSize, currentBatch,
                    batchProcessor);
            log.info("Finished streaming delimited file [{}]. Total data rows processed: {}", textFile.getName(),
                    totalRowsProcessed);
            return totalRowsProcessed;
        } catch (IOException e) {
            log.error("Error reading delimited text file in batches: {}", textFile.getName(), e);
            throw new UncheckedIOException("Failed to read delimited file rows: " + e.getMessage(), e);
        }
    }

    private int streamDelimitedRows(BufferedReader reader, File textFile, String customDelimiter, int batchSize,
            List<IngestRowData> currentBatch, Consumer<List<IngestRowData>> batchProcessor) throws IOException {
        String headerLine = reader.readLine();
        if (StringUtils.isBlank(headerLine)) {
            log.warn("Delimited text file {} is empty.", textFile.getName());
            return 0;
        }

        String delimiter = resolveDelimiter(headerLine, customDelimiter);
        String regexDelimiter = java.util.regex.Pattern.quote(delimiter);
        String[] headers = headerLine.split(regexDelimiter, -1);
        List<ColumnHeaderMeta> headerMetaList = parseHeaders(headers);

        log.info("Processing delimited file [{}] with delimiter [{}] and {} headers",
                textFile.getName(), delimiter, headers.length);

        int totalRowsProcessed = 0;
        String line;
        int lineNumber = 1;
        while ((line = reader.readLine()) != null) {
            lineNumber++;
            if (StringUtils.isBlank(line)) {
                continue;
            }

            IngestRowData rowData = parseDataRow(line, regexDelimiter, headerMetaList, lineNumber);
            if (rowData != null && rowData.getData() != null) {
                currentBatch.add(rowData);
                totalRowsProcessed++;

                if (currentBatch.size() == batchSize) {
                    batchProcessor.accept(new ArrayList<>(currentBatch));
                    currentBatch.clear();
                }
            }
        }

        if (!currentBatch.isEmpty()) {
            batchProcessor.accept(new ArrayList<>(currentBatch));
            currentBatch.clear();
        }
        return totalRowsProcessed;
    }

    private String resolveDelimiter(String headerLine, String customDelimiter) {
        if (StringUtils.isNotBlank(customDelimiter)) {
            return customDelimiter;
        }
        if (headerLine.contains("|")) {
            return "|";
        }
        if (headerLine.contains("\t")) {
            return "\t";
        }
        if (headerLine.contains(";")) {
            return ";";
        }
        return ",";
    }

    private static class ColumnHeaderMeta {

        int index;
        String rawHeader;
        HeaderType type;
        String metricName;
        String groupByField;
        String bucketName;

        enum HeaderType {
            DATE, MODULE, STATE, ULB, WARD, REGION, METRICS_JSON, SCALAR_METRIC, BUCKET_METRIC, UUID
        }
    }

    private List<ColumnHeaderMeta> parseHeaders(String[] headers) {
        List<ColumnHeaderMeta> metaList = new ArrayList<>();
        for (int i = 0; i < headers.length; i++) {
            ColumnHeaderMeta meta = new ColumnHeaderMeta();
            meta.index = i;
            meta.rawHeader = headers[i].trim();
            String lower = meta.rawHeader.toLowerCase();

            if ("date".equals(lower)) {
                meta.type = ColumnHeaderMeta.HeaderType.DATE;
            } else if ("module".equals(lower)) {
                meta.type = ColumnHeaderMeta.HeaderType.MODULE;
            } else if ("state".equals(lower)) {
                meta.type = ColumnHeaderMeta.HeaderType.STATE;
            } else if ("ulb".equals(lower) || "tenantid".equals(lower)) {
                meta.type = ColumnHeaderMeta.HeaderType.ULB;
            } else if ("ward".equals(lower)) {
                meta.type = ColumnHeaderMeta.HeaderType.WARD;
            } else if ("region".equals(lower)) {
                meta.type = ColumnHeaderMeta.HeaderType.REGION;
            } else if ("uuid".equals(lower) || "useruuid".equals(lower) || "user_uuid".equals(lower)
                    || "user.uuid".equals(lower) || "userinfo.uuid".equals(lower)) {
                meta.type = ColumnHeaderMeta.HeaderType.UUID;
            } else if ("metrics".equals(lower) || "payload_json".equals(lower) || "metrics_json".equals(lower)) {
                meta.type = ColumnHeaderMeta.HeaderType.METRICS_JSON;
            } else {
                String[] parts = meta.rawHeader.split("\\.");
                if (parts.length >= 3) {
                    meta.type = ColumnHeaderMeta.HeaderType.BUCKET_METRIC;
                    meta.metricName = parts[0].trim();
                    meta.groupByField = parts[1].trim();
                    meta.bucketName = parts[2].trim();
                } else if (parts.length == 2) {
                    meta.type = ColumnHeaderMeta.HeaderType.BUCKET_METRIC;
                    meta.metricName = parts[0].trim();
                    meta.groupByField = "usageCategory";
                    meta.bucketName = parts[1].trim();
                } else {
                    meta.type = ColumnHeaderMeta.HeaderType.SCALAR_METRIC;
                    meta.metricName = meta.rawHeader;
                }
            }
            metaList.add(meta);
        }
        return metaList;
    }

    private IngestRowData parseDataRow(String line, String regexDelimiter, List<ColumnHeaderMeta> headerMetaList,
            int lineNumber) {
        try {
            return buildRowData(line, regexDelimiter, headerMetaList);
        } catch (JsonProcessingException e) {
            log.warn("Skipping line {}: unable to parse delimited record JSON - {}", lineNumber, e.getMessage());
            return null;
        }
    }

    private IngestRowData buildRowData(String line, String regexDelimiter, List<ColumnHeaderMeta> headerMetaList)
            throws JsonProcessingException {
        String[] tokens = line.split(regexDelimiter, -1);

        String date = "";
        String module = "";
        String state = "";
        String ulb = "";
        String ward = "";
        String region = "";
        String uuid = "";
        HashMap<String, Object> metricsMap = new HashMap<>();
        Map<String, Map<String, List<Map<String, Object>>>> groupedBucketsMap = new LinkedHashMap<>();

        for (ColumnHeaderMeta meta : headerMetaList) {
            if (meta.index >= tokens.length) {
                continue;
            }
            String val = tokens[meta.index].trim();

            switch (meta.type) {
                case DATE -> date = val;
                case MODULE -> module = val;
                case STATE -> state = val;
                case ULB -> ulb = val;
                case WARD -> ward = val;
                case REGION -> region = val;
                case UUID -> uuid = val;
                case METRICS_JSON -> applyMetricsJson(val, metricsMap);
                case SCALAR_METRIC -> applyScalarMetric(meta, val, metricsMap);
                case BUCKET_METRIC -> applyBucketMetric(meta, val, groupedBucketsMap);
            }
        }

        flattenBucketMetrics(groupedBucketsMap, metricsMap);

        if (StringUtils.isBlank(date) || StringUtils.isBlank(module)) {
            return null;
        }

        Data data = Data.builder()
                .date(date)
                .module(module)
                .state(state)
                .ulb(ulb)
                .ward(ward)
                .region(region)
                .metrics(metricsMap)
                .build();

        return IngestRowData.builder()
                .requestInfo(buildRowRequestInfo(uuid, ulb, state))
                .data(data)
                .build();
    }

    private void applyMetricsJson(String val, HashMap<String, Object> metricsMap) throws JsonProcessingException {
        if (StringUtils.isNotBlank(val) && val.startsWith("{")) {
            Map<String, Object> parsedJson = objectMapper.readValue(val, HashMap.class);
            if (parsedJson != null) {
                metricsMap.putAll(parsedJson);
            }
        }
    }

    private void applyScalarMetric(ColumnHeaderMeta meta, String val, HashMap<String, Object> metricsMap) {
        if (StringUtils.isNotBlank(val)) {
            metricsMap.put(meta.metricName, parseValue(val));
        }
    }

    private void applyBucketMetric(ColumnHeaderMeta meta, String val,
            Map<String, Map<String, List<Map<String, Object>>>> groupedBucketsMap) {
        if (StringUtils.isNotBlank(val)) {
            Object parsedVal = parseValue(val);
            Map<String, Object> bucketItem = new LinkedHashMap<>();
            bucketItem.put("name", meta.bucketName);
            bucketItem.put("value", parsedVal);

            groupedBucketsMap
                    .computeIfAbsent(meta.metricName, k -> new LinkedHashMap<>())
                    .computeIfAbsent(meta.groupByField, k -> new ArrayList<>())
                    .add(bucketItem);
        }
    }

    private static void flattenBucketMetrics(Map<String, Map<String, List<Map<String, Object>>>> groupedBucketsMap,
            HashMap<String, Object> metricsMap) {
        for (Map.Entry<String, Map<String, List<Map<String, Object>>>> metricEntry : groupedBucketsMap.entrySet()) {
            List<Map<String, Object>> groupList = new ArrayList<>();
            for (Map.Entry<String, List<Map<String, Object>>> groupEntry : metricEntry.getValue().entrySet()) {
                Map<String, Object> groupObj = new LinkedHashMap<>();
                groupObj.put("groupBy", groupEntry.getKey());
                groupObj.put("buckets", groupEntry.getValue());
                groupList.add(groupObj);
            }
            metricsMap.put(metricEntry.getKey(), groupList);
        }
    }

    private org.egov.common.contract.request.RequestInfo buildRowRequestInfo(String uuid, String ulb, String state) {
        if (StringUtils.isBlank(uuid)) {
            return null;
        }
        org.egov.common.contract.request.User user = org.egov.common.contract.request.User.builder()
                .uuid(uuid)
                .tenantId(StringUtils.isNotBlank(ulb) ? ulb : state)
                .build();
        return org.egov.common.contract.request.RequestInfo.builder()
                .apiId("org.egov.nationaldashboardingest")
                .ver("1.0")
                .ts(System.currentTimeMillis())
                .msgId(java.util.UUID.randomUUID().toString())
                .userInfo(user)
                .build();
    }

    private Object parseValue(String val) {
        if (NumberUtils.isCreatable(val)) {
            try {
                if (val.contains(".")) {
                    return Double.parseDouble(val);
                }
                long longValue = Long.parseLong(val);
                if (longValue >= Integer.MIN_VALUE && longValue <= Integer.MAX_VALUE) {
                    return (int) longValue;
                }
                return longValue;
            } catch (NumberFormatException e) {
                return val;
            }
        }
        if ("true".equalsIgnoreCase(val) || "false".equalsIgnoreCase(val)) {
            return Boolean.parseBoolean(val);
        }
        return val;
    }
}