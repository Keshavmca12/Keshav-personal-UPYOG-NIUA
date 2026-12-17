package org.egov.nationaldashboardingest.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.egov.nationaldashboardingest.config.ApplicationProperties;
import org.egov.nationaldashboardingest.producer.Producer;
import org.egov.nationaldashboardingest.repository.ServiceRequestRepository;
import org.egov.nationaldashboardingest.utils.IngestUtil;
import org.egov.nationaldashboardingest.utils.JsonProcessorUtil;
import org.egov.nationaldashboardingest.web.models.Data;
import org.egov.nationaldashboardingest.web.models.MasterData;
import org.egov.nationaldashboardingest.utils.IngestConstants;
import org.egov.tracer.model.CustomException;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
public class CustomIndexRequestDecoratorImpl implements CustomIndexRequestDecorator {

    private static final String BASE_STRUCTURE_LOG_PREFIX = "Base structure - ";
    private static final String GROUP_BY = "groupBy";
    private static final String BUCKETS = "buckets";
    private static final String VALUE = "value";
    private static final String FLATTENING_INCOMING_REQUEST_TOOK_PREFIX = "Flattening incoming request took: ";
    private static final String USAGE_CATEGORY = "usageCategory";
    private static final String USAGE_TYPE = "usageType";
    private static final String TIMESTAMP = "timestamp";

    private final ObjectMapper objectMapper;
    private final JsonProcessorUtil jsonProcessorUtil;
    private final IngestUtil ingestUtil;
    private final ServiceRequestRepository serviceRequestRepository;
    private final ApplicationProperties applicationProperties;
    private final Producer producer;

    @Override
    public List<JsonNode> createFlattenedIndexRequest(Data ingestData) {
        long startTime = System.currentTimeMillis();
        List<JsonNode> finalDocumentsToBeIndexed = new ArrayList<>();
        try {
            JsonNode metricsData = parseMetricsFromData(ingestData);
            List<String> keyNames = extractMetricKeyNames(metricsData);
            ObjectNode baseDocumentStructure = createBaseDocumentStructureForData(ingestData);

            HashMap<String, HashMap<String, HashMap<String, Object>>> flattenedValuesToBeInserted =
                    buildFlattenedValuesWithUsageCategoryHandling(metricsData, keyNames);

            appendFlattenedDocuments(finalDocumentsToBeIndexed, baseDocumentStructure, flattenedValuesToBeInserted);
            populateNonArrayMetrics(baseDocumentStructure, metricsData, keyNames);
            finalDocumentsToBeIndexed.add(baseDocumentStructure);

            log.info(finalDocumentsToBeIndexed.toString());
        } catch (JsonProcessingException e) {
            throw new CustomException("EG_PAYLOAD_READ_ERR", "Error occured while processing ingest data");
        }

        logFlatteningDuration(startTime);
        return finalDocumentsToBeIndexed;
    }

    @Override
    public List<JsonNode> createFlattenedIndexRequestForCommon(Data ingestData) {
        long startTime = System.currentTimeMillis();
        List<JsonNode> finalDocumentsToBeIndexed = new ArrayList<>();
        try {
            JsonNode metricsData = parseMetricsFromData(ingestData);
            List<String> keyNames = extractMetricKeyNames(metricsData);
            ObjectNode baseDocumentStructure = createBaseDocumentStructureForData(ingestData);
            populateNonArrayMetrics(baseDocumentStructure, metricsData, keyNames);
            log.info(BASE_STRUCTURE_LOG_PREFIX + baseDocumentStructure.toString());

            HashMap<String, HashMap<String, HashMap<String, Object>>> flattenedValuesToBeInserted =
                    buildFlattenedValuesByBucketName(metricsData, keyNames);

            appendFlattenedDocuments(finalDocumentsToBeIndexed, baseDocumentStructure, flattenedValuesToBeInserted);

            if (CollectionUtils.isEmpty(finalDocumentsToBeIndexed)) {
                finalDocumentsToBeIndexed.add(baseDocumentStructure);
            }
            log.info(finalDocumentsToBeIndexed.toString());
        } catch (JsonProcessingException e) {
            throw new CustomException("EG_PAYLOAD_READ_ERR", "Error occured while processing ingest data");
        }
        logFlatteningDuration(startTime);
        return finalDocumentsToBeIndexed;
    }

    @Override
    public List<String> createFlattenedMasterDataRequest(MasterData masterData) {
        long startTime = System.currentTimeMillis();
        List<String> finalDocumentsToBeIndexed = new ArrayList<>();
        try {
            JsonNode metricsData = parseMetricsFromMasterData(masterData);
            List<String> keyNames = extractMetricKeyNames(metricsData);
            ObjectNode baseDocumentStructure = createBaseDocumentStructureForMasterData(masterData);
            populateNonArrayMetrics(baseDocumentStructure, metricsData, keyNames);
            log.info(BASE_STRUCTURE_LOG_PREFIX + baseDocumentStructure.toString());

            HashMap<String, HashMap<String, HashMap<String, Object>>> flattenedValuesToBeInserted =
                    buildFlattenedValuesByBucketName(metricsData, keyNames);

            appendFlattenedStrings(finalDocumentsToBeIndexed, baseDocumentStructure, flattenedValuesToBeInserted);

            if (CollectionUtils.isEmpty(finalDocumentsToBeIndexed)) {
                finalDocumentsToBeIndexed.add(baseDocumentStructure.toString());
            }
            log.info(finalDocumentsToBeIndexed.toString());
        } catch (JsonProcessingException e) {
            throw new CustomException("EG_PAYLOAD_READ_ERR", "Error occured while processing ingest data");
        }

        logFlatteningDuration(startTime);
        return finalDocumentsToBeIndexed;
    }

    private JsonNode parseMetricsFromData(Data ingestData) throws JsonProcessingException {
        String seedData = objectMapper.writeValueAsString(ingestData);
        JsonNode incomingData = objectMapper.readValue(seedData, JsonNode.class);
        return incomingData.get(IngestConstants.METRICS);
    }

    private JsonNode parseMetricsFromMasterData(MasterData masterData) throws JsonProcessingException {
        String seedData = objectMapper.writeValueAsString(masterData);
        JsonNode incomingData = objectMapper.readValue(seedData, JsonNode.class);
        return incomingData.get(IngestConstants.METRICS);
    }

    private List<String> extractMetricKeyNames(JsonNode metricsData) {
        List<String> keyNames = new ArrayList<>();
        jsonProcessorUtil.enrichKeyNamesInList(metricsData, keyNames);
        log.info(keyNames.toString());
        return keyNames;
    }

    private ObjectNode createBaseDocumentStructureForData(Data ingestData) {
        ObjectNode baseDocumentStructure = objectMapper.createObjectNode();
        ingestUtil.enrichMetaDataInBaseDocumentStructureForDataIngest(baseDocumentStructure, ingestData);
        baseDocumentStructure.put(TIMESTAMP, System.currentTimeMillis());
        log.info(BASE_STRUCTURE_LOG_PREFIX + baseDocumentStructure.toString());
        return baseDocumentStructure;
    }

    private ObjectNode createBaseDocumentStructureForMasterData(MasterData masterData) {
        ObjectNode baseDocumentStructure = objectMapper.createObjectNode();
        ingestUtil.enrichMetaDataInBaseDocumentStructureForMasterDataIngest(baseDocumentStructure, masterData);
        return baseDocumentStructure;
    }

    private void populateNonArrayMetrics(ObjectNode baseDocumentStructure, JsonNode metricsData, List<String> keyNames) {
        keyNames.forEach(name -> {
            if (!(metricsData.get(name) instanceof ArrayNode)) {
                Object convertedValue = jsonProcessorUtil.convertJsonNodeToNativeType(metricsData.get(name));
                jsonProcessorUtil.addAppropriateBoxedTypeValueToBaseDocument(baseDocumentStructure, name, convertedValue);
            }
        });
    }

    private HashMap<String, HashMap<String, HashMap<String, Object>>> buildFlattenedValuesWithUsageCategoryHandling(
            JsonNode metricsData, List<String> keyNames) {
        HashMap<String, HashMap<String, HashMap<String, Object>>> flattenedValuesToBeInserted = new HashMap<>();
        keyNames.forEach(name -> {
            if (metricsData.get(name) instanceof ArrayNode) {
                for (JsonNode currentNode : metricsData.get(name)) {
                    processMetricArrayNodeWithUsageCategoryHandling(flattenedValuesToBeInserted, name, currentNode);
                }
            }
        });
        return flattenedValuesToBeInserted;
    }

    private void processMetricArrayNodeWithUsageCategoryHandling(
            HashMap<String, HashMap<String, HashMap<String, Object>>> flattenedValuesToBeInserted,
            String name,
            JsonNode currentNode) {
        String groupByMetric = currentNode.get(GROUP_BY).asText();
        String groupByMetricInCamelCase = ingestUtil.convertFieldNameToCamelCase(groupByMetric);
        flattenedValuesToBeInserted.computeIfAbsent(groupByMetricInCamelCase, k -> new HashMap<>());
        String flattenedFieldName = name + "For" + ingestUtil.capitalizeFieldName(groupByMetric);
        boolean useCamelCaseBucketName = groupByMetric.equalsIgnoreCase(USAGE_CATEGORY)
                || groupByMetric.equalsIgnoreCase(USAGE_TYPE);
        for (JsonNode bucketNode : currentNode.get(BUCKETS)) {
            String bucketKey = useCamelCaseBucketName
                    ? toCamelCase(bucketNode.get("name").asText())
                    : bucketNode.get("name").asText();
            flattenedValuesToBeInserted.get(groupByMetricInCamelCase).computeIfAbsent(bucketKey, k -> new HashMap<>());
            flattenedValuesToBeInserted.get(groupByMetricInCamelCase).get(bucketKey).put(flattenedFieldName,
                    jsonProcessorUtil.convertJsonNodeToNativeType(bucketNode.get(VALUE)));
        }
    }

    private HashMap<String, HashMap<String, HashMap<String, Object>>> buildFlattenedValuesByBucketName(
            JsonNode metricsData, List<String> keyNames) {
        HashMap<String, HashMap<String, HashMap<String, Object>>> flattenedValuesToBeInserted = new HashMap<>();
        keyNames.forEach(name -> {
            if (metricsData.get(name) instanceof ArrayNode) {
                for (JsonNode currentNode : metricsData.get(name)) {
                    processMetricArrayNodeByBucketName(flattenedValuesToBeInserted, name, currentNode);
                }
            }
        });
        return flattenedValuesToBeInserted;
    }

    private void processMetricArrayNodeByBucketName(
            HashMap<String, HashMap<String, HashMap<String, Object>>> flattenedValuesToBeInserted,
            String name,
            JsonNode currentNode) {
        String groupByMetric = currentNode.get(GROUP_BY).asText();
        String groupByMetricInCamelCase = ingestUtil.convertFieldNameToCamelCase(groupByMetric);
        flattenedValuesToBeInserted.computeIfAbsent(groupByMetricInCamelCase, k -> new HashMap<>());
        String flattenedFieldName = name + "For" + ingestUtil.capitalizeFieldName(groupByMetric);
        for (JsonNode bucketNode : currentNode.get(BUCKETS)) {
            String bucketName = bucketNode.get("name").asText();
            flattenedValuesToBeInserted.get(groupByMetricInCamelCase).computeIfAbsent(bucketName, k -> new HashMap<>());
            flattenedValuesToBeInserted.get(groupByMetricInCamelCase).get(bucketName).put(flattenedFieldName,
                    jsonProcessorUtil.convertJsonNodeToNativeType(bucketNode.get(VALUE)));
        }
    }

    private void appendFlattenedDocuments(
            List<JsonNode> finalDocumentsToBeIndexed,
            ObjectNode baseDocumentStructure,
            Map<String, HashMap<String, HashMap<String, Object>>> flattenedValuesToBeInserted) {
        flattenedValuesToBeInserted.forEach((groupByCategory, bucketsByName) ->
                appendDocumentsForGroupByCategory(finalDocumentsToBeIndexed, baseDocumentStructure, groupByCategory,
                        bucketsByName));
    }

    private void appendDocumentsForGroupByCategory(
            List<JsonNode> finalDocumentsToBeIndexed,
            ObjectNode baseDocumentStructure,
            String groupByCategory,
            Map<String, HashMap<String, Object>> bucketsByName) {
        ObjectNode currentStructure = baseDocumentStructure;
        bucketsByName.forEach((bucketName, flattenedFields) -> {
            currentStructure.put(groupByCategory, bucketName);
            addFlattenedFieldsToStructure(currentStructure, flattenedFields);
            finalDocumentsToBeIndexed.add(readStructureAsJsonNode(currentStructure));
            cleanBaseStructureForNextBucket(currentStructure, groupByCategory, flattenedFields.keySet());
        });
    }

    private void appendFlattenedStrings(
            List<String> finalDocumentsToBeIndexed,
            ObjectNode baseDocumentStructure,
            Map<String, HashMap<String, HashMap<String, Object>>> flattenedValuesToBeInserted) {
        flattenedValuesToBeInserted.forEach((groupByCategory, bucketsByName) ->
                appendStringsForGroupByCategory(finalDocumentsToBeIndexed, baseDocumentStructure, groupByCategory,
                        bucketsByName));
    }

    private void appendStringsForGroupByCategory(
            List<String> finalDocumentsToBeIndexed,
            ObjectNode baseDocumentStructure,
            String groupByCategory,
            Map<String, HashMap<String, Object>> bucketsByName) {
        ObjectNode currentStructure = baseDocumentStructure;
        bucketsByName.forEach((bucketName, flattenedFields) -> {
            currentStructure.put(groupByCategory, bucketName);
            addFlattenedFieldsToStructure(currentStructure, flattenedFields);
            finalDocumentsToBeIndexed.add(currentStructure.toString());
            cleanBaseStructureForNextBucket(currentStructure, groupByCategory, flattenedFields.keySet());
        });
    }

    private void addFlattenedFieldsToStructure(ObjectNode currentStructure, Map<String, Object> flattenedFields) {
        flattenedFields.forEach((flattenedFieldName, value) ->
                jsonProcessorUtil.addAppropriateBoxedTypeValueToBaseDocument(currentStructure, flattenedFieldName,
                        value));
    }

    private JsonNode readStructureAsJsonNode(ObjectNode currentStructure) {
        try {
            return objectMapper.readTree(currentStructure.toString());
        } catch (JsonProcessingException e) {
            throw new CustomException("EG_DS_FLATTEN_ERR", "Error while reading flattened data");
        }
    }

    private void cleanBaseStructureForNextBucket(
            ObjectNode currentStructure, String groupByCategory, Set<String> flattenedFieldNames) {
        flattenedFieldNames.forEach(currentStructure::remove);
        currentStructure.remove(groupByCategory);
    }

    private void logFlatteningDuration(long startTime) {
        log.info(FLATTENING_INCOMING_REQUEST_TOOK_PREFIX + (System.currentTimeMillis() - startTime) + " ms");
    }

    public static String toCamelCase(String str) {
        if (str == null || str.isEmpty()) {
            return str;
        }
        str = str.trim();
        StringBuilder converted = new StringBuilder();

        boolean convertNext = true;

        for (char ch : str.toCharArray()) {
            if (Character.isSpaceChar(ch)) {
                convertNext = true;
            } else if (convertNext) {
                ch = Character.toTitleCase(ch);
                convertNext = false;
            } else {
                ch = Character.toLowerCase(ch);
            }
            converted.append(ch);
        }
        return converted.toString();
    }

}