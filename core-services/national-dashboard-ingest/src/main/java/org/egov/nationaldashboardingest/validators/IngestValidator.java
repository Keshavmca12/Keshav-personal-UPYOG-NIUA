package org.egov.nationaldashboardingest.validators;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.apache.commons.lang3.math.NumberUtils;
import org.egov.common.contract.request.RequestInfo;
import org.egov.mdms.model.MasterDetail;
import org.egov.mdms.model.MdmsCriteria;
import org.egov.mdms.model.MdmsCriteriaReq;
import org.egov.mdms.model.ModuleDetail;
import org.egov.nationaldashboardingest.config.ApplicationProperties;
import org.egov.nationaldashboardingest.repository.ElasticSearchRepository;
import org.egov.nationaldashboardingest.repository.IngestDataRepository;
import org.egov.nationaldashboardingest.utils.IngestConstants;
import org.egov.nationaldashboardingest.utils.JsonProcessorUtil;
import org.egov.nationaldashboardingest.web.models.AckEntity;
import org.egov.nationaldashboardingest.web.models.Data;
import org.egov.nationaldashboardingest.web.models.IngestAckData;
import org.egov.nationaldashboardingest.web.models.IngestRequest;
import org.egov.nationaldashboardingest.web.models.MasterData;
import org.egov.nationaldashboardingest.web.models.MasterDataRequest;
import org.egov.tracer.model.CustomException;
import org.egov.tracer.model.ServiceCallException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeType;
import com.jayway.jsonpath.JsonPath;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
@RequiredArgsConstructor
public class IngestValidator {

    private static final String EG_DS_VALIDATE_ERR = "EG_DS_VALIDATE_ERR";
    private static final String EG_DS_ERR = "EG_DS_ERR";
    private static final String EG_PAYLOAD_READ_ERR = "EG_PAYLOAD_READ_ERR";
    private static final String DATE_FORMAT_DD_MM_YYYY = "dd-MM-yyyy";
    private static final String MDMS_TENANT_ID = "pg";
    private static final String MDMS_MODULE_TENANT = "tenant";
    private static final String MDMS_MODULE_COMMON_MASTERS = "common-masters";
    private static final String MDMS_ACTIVE_FILTER = "[?(@.active==true)]";
    private static final String GROUP_BY = "groupBy";
    private static final String BUCKETS = "buckets";
    private static final String VALUE = "value";
    private static final String ARRAY_TYPE_DELIMITER = "::";
    private static final String FIELD_CODE = "code";
    private static final String FIELD_STATE_NAME = "stateName";
    private static final String FIELD_STATE_CODE = "stateCode";
    private static final String FIELD_EMAIL_ID = "emailId";
    private static final String FIELD_NODAL_OFFICER = "NodalOfficerName";
    private static final String USAGE_CATEGORY = "usageCategory";
    private static final String USAGE_TYPE = "usageType";
    private static final String PAYMENT_CHANNEL_TYPE = "paymentChannelType";
    private static final String PAYMENT_MODE = "paymentMode";
    private static final String METRIC_NAME = "name";
    private static final String SUPER_UUID_KEY = "SUPERUUID";
    private static final String LOG_MDMS_ERROR_PREFIX = "the error is : ";
    private static final String LOG_EXCEPTION_SEARCHER = "Exception while fetching from searcher: ";

    private static final Pattern INVALID_CHARS_PATTERN = Pattern.compile(
            "[^a-z0-9._()/&:,\\- ]", Pattern.CASE_INSENSITIVE);

    public static final String MDMS_NATIONALTENANTS_PATH = "$.MdmsRes.tenant.nationalInfo";
    public static final String MDMS_PROPERTYTYPE_PATH = "$.MdmsRes.tenant.propertyType";
    public static final String MDMS_PAYMENTCHANNEL_PATH = "$.MdmsRes.common-masters.PaymentChannel";
    public static final String MDMS_NATIONALTENANTUSER_PATH = "$.MdmsRes.tenant.nationalInfoUser";

    private final ApplicationProperties applicationProperties;
    private final ObjectMapper objectMapper;
    private final JsonProcessorUtil jsonProcessorUtil;
    private final ElasticSearchRepository repository;
    private final IngestDataRepository dataRepository;
    private final RestTemplate restTemplate;

    @Value("${egov.mdms.host}")
    private String mdmsHost;

    @Value("${egov.mdms.search.endpoint}")
    private String mdmsEndpoint;

    public void verifyCrossStateRequest(Data data, RequestInfo requestInfo) {
        String uuid = requestInfo.getUserInfo().getUuid();

        Map<String, String> userUUID = applicationProperties.getNationalDashboardUser();
        if (!userUUID.get(SUPER_UUID_KEY).equalsIgnoreCase(uuid) && !userUUID.get(data.getState()).contains(uuid)) {
            throw new CustomException("EG_CROSS_STATE_DATA_INGEST", "Employee of one state cannot insert data of another State!!");
        }
    }

    public void verifyCrossStateMasterDataRequest(MasterDataRequest masterDataRequest) {
        String employeeUlb = masterDataRequest.getRequestInfo().getUserInfo().getTenantId();
        String ulbPresentInRequest = masterDataRequest.getMasterData().getUlb();
        Set<String> roles = new HashSet<>();
        masterDataRequest.getRequestInfo().getUserInfo().getRoles().forEach(role -> roles.add(role.getCode()));
        if (!roles.contains(applicationProperties.getAdaptorIngestSystemRole())) {
            if (ulbPresentInRequest.contains(".")) {
                if (!employeeUlb.equals(ulbPresentInRequest)) {
                    throw new CustomException("EG_MASTER_DATA_INGEST_ERR",
                            "Employee of ulb: " + employeeUlb + " cannot insert data for ulb: " + ulbPresentInRequest);
                }
            } else if (!employeeUlb.contains(ulbPresentInRequest.toLowerCase())) {
                throw new CustomException("EG_MASTER_DATA_INGEST_ERR",
                        "Employee of ulb: " + employeeUlb + " cannot insert data for ulb: " + ulbPresentInRequest);
            }
        }
    }

    public void verifyDataStructure(Data ingestData) {
        validateDateFormat(ingestData.getDate());
        validateStringNotNumeric(ingestData.getUlb());
        validateStringNotNumeric(ingestData.getWard());
        validateStringNotNumeric(ingestData.getRegion());
        validateStringNotNumeric(ingestData.getState());

        if (ingestData.getWard().contains(":")) {
            ingestData.setWard(ingestData.getWard().replace(":", " "));
        }

        ingestData.setState(toCamelCase(ingestData.getState()));

        Set<String> configuredFieldsForModule = getModuleConfiguredFields(ingestData.getModule());

        try {
            validateIngestMetricsAgainstMapping(ingestData, configuredFieldsForModule);
        } catch (JsonProcessingException e) {
            throw new CustomException(EG_PAYLOAD_READ_ERR, "Error occured while processing ingest data");
        }
    }

    private Set<String> getModuleConfiguredFields(String module) {
        if (applicationProperties.getModuleFieldsMapping().containsKey(module)) {
            return applicationProperties.getModuleFieldsMapping().get(module).keySet();
        }
        throw new CustomException(EG_DS_VALIDATE_ERR, "Field mapping has not been configured for module code: " + module);
    }

    private void validateIngestMetricsAgainstMapping(Data ingestData, Set<String> configuredFieldsForModule)
            throws JsonProcessingException {
        String seedData = objectMapper.writeValueAsString(ingestData);
        JsonNode incomingData = objectMapper.readValue(seedData, JsonNode.class);
        List<String> keyNames = new ArrayList<>();
        JsonNode metricsData = incomingData.get(IngestConstants.METRICS);
        jsonProcessorUtil.enrichKeyNamesInList(metricsData, keyNames);

        Map<String, JsonNodeType> keyVsTypeMap = buildKeyTypeMap(metricsData, keyNames, configuredFieldsForModule,
                ingestData.getModule(), false);

        keyVsTypeMap.keySet().forEach(key ->
                validateIngestMetricKey(ingestData.getModule(), metricsData, key, keyVsTypeMap.get(key), false));
    }

    private Map<String, JsonNodeType> buildKeyTypeMap(JsonNode metricsData, List<String> keyNames,
            Set<String> configuredFieldsForModule, String module, boolean masterMapping) {
        Map<String, JsonNodeType> keyVsTypeMap = new HashMap<>();
        for (String inputKeyName : keyNames) {
            keyVsTypeMap.put(inputKeyName, metricsData.get(inputKeyName).getNodeType());
            if (!configuredFieldsForModule.contains(inputKeyName)) {
                String message = masterMapping
                        ? "The metric: " + inputKeyName + " was not configured in master field mapping for module: " + module
                        : "The metric: " + inputKeyName + " was not configured in field mapping for module: " + module;
                throw new CustomException(EG_DS_VALIDATE_ERR, message);
            }
        }
        return keyVsTypeMap;
    }

    private void validateIngestMetricKey(String module, JsonNode metricsData, String key, JsonNodeType type,
            boolean masterMapping) {
        Map<String, String> moduleMapping = masterMapping
                ? applicationProperties.getMasterModuleFieldsMapping().get(module)
                : applicationProperties.getModuleFieldsMapping().get(module);
        String fieldConfig = moduleMapping.get(key);
        if (fieldConfig.contains(ARRAY_TYPE_DELIMITER)) {
            validateArrayMetric(module, metricsData, key, type, fieldConfig, masterMapping);
        } else if (!type.toString().equalsIgnoreCase(fieldConfig)) {
            throw new CustomException(EG_DS_VALIDATE_ERR,
                    "The type of data input does not match with the type of data provided in configuration for key: " + key);
        }
    }

    private void validateArrayMetric(String module, JsonNode metricsData, String key, JsonNodeType type,
            String fieldConfig, boolean masterMapping) {
        String valueType = fieldConfig.split(ARRAY_TYPE_DELIMITER)[1];
        if (!(metricsData.get(key) instanceof ArrayNode)) {
            throw new CustomException(EG_DS_VALIDATE_ERR,
                    "Key: " + key + " is configured as type array but received value of type: " + type);
        }
        for (JsonNode childNode : metricsData.get(key)) {
            if (!masterMapping) {
                validateGroupByField(module, childNode);
            }
            validateArrayBucketValues(key, childNode, valueType);
        }
    }

    private void validateGroupByField(String module, JsonNode childNode) {
        String inputGroupByField = childNode.get(GROUP_BY).asText();
        if (!applicationProperties.getModuleAllowedGroupByFieldsMapping().containsKey(module)) {
            throw new CustomException(EG_DS_VALIDATE_ERR,
                    "Allowed groupBy fields mapping are mandatory for array type fields. It has not been configured for module: "
                            + module);
        }
        if (!applicationProperties.getModuleAllowedGroupByFieldsMapping().get(module).contains(inputGroupByField)) {
            throw new CustomException(EG_DS_VALIDATE_ERR,
                    "Group by field provided in input: " + inputGroupByField + " is not configured for module: " + module
                            + ". Please note that the field name provided against groupBy metric in ingest payload should exactly match the field name provided in allowed fields configuration.");
        }
    }

    private void validateArrayBucketValues(String key, JsonNode childNode, String valueType) {
        for (JsonNode bucketNode : childNode.get(BUCKETS)) {
            if (!bucketNode.get(VALUE).getNodeType().toString().equalsIgnoreCase(valueType)) {
                throw new CustomException(EG_DS_VALIDATE_ERR,
                        "Children values of the array: " + key + " should only contain values of type: " + valueType);
            }
        }
    }

    private void validateStringNotNumeric(String s) {
        if (s.length() == 1 && ("-".equals(s) || ".".equals(s))) {
            throw new CustomException(EG_DS_ERR,
                    "Cannot have a string of length 1 containing separator( . OR - ) as ingest input.");
        }
        boolean hasNewLine = s.contains("\n");
        StringBuilder temp = new StringBuilder(s);
        if (hasNewLine) {
            s = s.replaceAll("\n", "");
        }
        Matcher m = INVALID_CHARS_PATTERN.matcher(s);
        s = temp.toString();
        if (m.find()) {
            throw new CustomException(EG_DS_ERR, "Special characters are not allowed in input.");
        }
        if (NumberUtils.isParsable(s)) {
            throw new CustomException(EG_DS_ERR, "Received numeric value: " + s + ". Please provide String value strictly.");
        }
    }

    private void validateDateFormat(String date) {
        if (!isValidSystemDefinedDateFormat(date)) {
            throw new CustomException(EG_DS_ERR, "Date should be strictly in " + DATE_FORMAT_DD_MM_YYYY + " format.");
        }
        SimpleDateFormat formatter = new SimpleDateFormat(DATE_FORMAT_DD_MM_YYYY);
        formatter.setLenient(false);
        Date currDate = new Date();
        try {
            Date inpDate = formatter.parse(date);
            if (inpDate.after(currDate)) {
                throw new CustomException(EG_DS_ERR, "Future date values are not allowed.");
            }
        } catch (ParseException e) {
            throw new CustomException(EG_DS_ERR, "Date should be strictly in " + DATE_FORMAT_DD_MM_YYYY + " format.");
        }
    }

    private boolean isValidSystemDefinedDateFormat(String date) {
        if (!date.contains("-")) {
            return false;
        }
        String[] dateArr = date.split("-");
        return dateArr.length == 3 && dateArr[0].length() == 2 && dateArr[1].length() == 2 && dateArr[2].length() == 4;
    }

    public void verifyMasterDataStructure(MasterData masterData) {
        validateStringNotNumeric(masterData.getModule());
        validateStringNotNumeric(masterData.getRegion());
        validateStringNotNumeric(masterData.getState());
        validateStringNotNumeric(masterData.getUlb());
        validateFinancialYear(masterData.getFinancialYear());

        Set<String> configuredFieldsForModule = getMasterConfiguredFields(masterData.getModule());

        try {
            validateMasterMetricsAgainstMapping(masterData, configuredFieldsForModule);
        } catch (JsonProcessingException e) {
            throw new CustomException(EG_PAYLOAD_READ_ERR, "Error occured while processing ingest data");
        }
    }

    private Set<String> getMasterConfiguredFields(String module) {
        if (applicationProperties.getModuleFieldsMapping().containsKey(module)) {
            return applicationProperties.getMasterModuleFieldsMapping().get(module).keySet();
        }
        throw new CustomException(EG_DS_VALIDATE_ERR,
                "Master field mapping has not been configured for module code: " + module);
    }

    private void validateMasterMetricsAgainstMapping(MasterData masterData, Set<String> configuredFieldsForModule)
            throws JsonProcessingException {
        String seedData = objectMapper.writeValueAsString(masterData);
        JsonNode incomingData = objectMapper.readValue(seedData, JsonNode.class);
        List<String> keyNames = new ArrayList<>();
        JsonNode metricsData = incomingData.get(IngestConstants.METRICS);
        jsonProcessorUtil.enrichKeyNamesInList(metricsData, keyNames);

        Map<String, JsonNodeType> keyVsTypeMap = buildKeyTypeMap(metricsData, keyNames, configuredFieldsForModule,
                masterData.getModule(), true);

        if (keyNames.size() < configuredFieldsForModule.size()) {
            List<String> absentFields = new ArrayList<>();
            configuredFieldsForModule.forEach(field -> {
                if (!keyNames.contains(field)) {
                    absentFields.add(field);
                }
            });
            throw new CustomException(EG_DS_VALIDATE_ERR,
                    "Received less number of fields than the number of fields configured in master field mapping for module: "
                            + masterData.getModule() + ". List of absent fields: " + absentFields);
        }

        keyVsTypeMap.keySet().forEach(key ->
                validateIngestMetricKey(masterData.getModule(), metricsData, key, keyVsTypeMap.get(key), true));
    }

    private void validateFinancialYear(String financialYear) {
        if (!financialYear.contains("-")) {
            throw new CustomException("EG_MASTER_DATA_VALIDATE_ERR",
                    "Financial year is not given in correct format. Correct format is YYYY-YY");
        }
        String fromYear = financialYear.split("-")[0];
        String toYear = financialYear.split("-")[1];
        if (!NumberUtils.isParsable(fromYear) || !NumberUtils.isParsable(toYear)) {
            throw new CustomException("EG_MASTER_DATA_VALIDATE_ERR", "Financial year is not given in proper format.");
        }
    }

    public boolean verifyTenant(RequestInfo requestInfo, List<Data> ingestData) {
        String mdmsURL = mdmsHost + mdmsEndpoint;
        List<Map<String, String>> jsonOutput = fetchMdmsList(requestInfo, mdmsURL, "nationalInfo", MDMS_MODULE_TENANT,
                MDMS_NATIONALTENANTS_PATH);

        int validCounts = 0;
        for (Data data : ingestData) {
            String tenant = data.getUlb();
            data.setState(toCamelCase(data.getState()));
            String state = data.getState();

            for (Map<String, String> migratedTenants : jsonOutput) {
                if (tenant.equals(migratedTenants.get(FIELD_CODE))
                        && state.equals(migratedTenants.get(FIELD_STATE_NAME))) {
                    validCounts++;
                    break;
                }
            }
        }
        return validCounts == ingestData.size();
    }

    public boolean verifyUsage(Data ingestData, Set<String> usageList) {
        HashMap<String, Object> map = ingestData.getMetrics();
        List<String> keyToFetch = null;
        boolean isUsageCategoryInvalid = false;

        Set<String> validModules = new HashSet<>(Arrays.asList("COMMON", "PGR", "TL", "OBPS", "MCOLLECT", "SV", "FINANCE",
                "PTR", "EWASTE", "ECHALLAN", "ADV", "CHB"));
        String module = ingestData.getModule();
        log.info("Processing usage type for module: {}", module);

        if (module != null && validModules.contains(module)) {
            isUsageCategoryInvalid = true;
        } else {
            keyToFetch = resolveUsageKeysForModule(module);
        }

        if (keyToFetch != null) {
            Set<String> usageCategory = collectMetricGroupByNames(map, keyToFetch, USAGE_CATEGORY, USAGE_TYPE);
            isUsageCategoryInvalid = allNamesContainedInList(usageCategory, usageList);
        }

        return isUsageCategoryInvalid;
    }

    private List<String> resolveUsageKeysForModule(String module) {
        if (module == null) {
            return null;
        }
        if ("PT".equals(module)) {
            return applicationProperties.getNationalDashboardUsageTypePT();
        }
        if ("WS".equals(module)) {
            return applicationProperties.getNationalDashboardUsageTypeWS();
        }
        if ("FIRENOC".equals(module)) {
            return applicationProperties.getNationalDashboardUsageTypeNOC();
        }
        if ("FSM".equals(module)) {
            return applicationProperties.getNationalDashboardUsageTypeFSM();
        }
        return null;
    }

    public boolean verifyPayment(Data ingestData, Set<String> paymentChannelList) {
        HashMap<String, Object> map = ingestData.getMetrics();
        List<String> keyToFetch = null;

        Set<String> moduleWithoutPayment = new HashSet<>(Arrays.asList("COMMON", "PGR", "EWASTE"));
        Set<String> moduleWithPayment = new HashSet<>(Arrays.asList("PT", "FIRENOC", "TL", "FSM", "WS", "OBPS", "SV",
                "FINANCE", "PTR", "ECHALLAN", "ADV", "CHB"));

        String module = ingestData.getModule();
        boolean isPaymentChannelInvalid = false;

        log.info("Processing payment channel for module: {}", module);

        if (module != null) {
            if (moduleWithoutPayment.contains(module)) {
                isPaymentChannelInvalid = true;
            } else if (moduleWithPayment.contains(module)) {
                keyToFetch = applicationProperties.getNationalDashboardpaymentChannel();
            } else if ("MCOLLECT".equals(module)) {
                keyToFetch = applicationProperties.getNationalDashboardpaymentChannelMISC();
            }
        }

        if (keyToFetch != null) {
            Set<String> paymentChannel = collectMetricGroupByNames(map, keyToFetch, PAYMENT_CHANNEL_TYPE, PAYMENT_MODE);
            isPaymentChannelInvalid = allNamesContainedInList(paymentChannel, paymentChannelList);
        }

        return isPaymentChannelInvalid;
    }

    @SuppressWarnings("unchecked")
    private Set<String> collectMetricGroupByNames(HashMap<String, Object> map, List<String> keyToFetch,
            String groupByField1, String groupByField2) {
        Set<String> names = new HashSet<>();
        for (String key : keyToFetch) {
            List<HashMap<String, Object>> values = (List<HashMap<String, Object>>) map.get(key);
            if (values == null) {
                continue;
            }
            for (HashMap<String, Object> entry : values) {
                Object groupBy = entry.get(GROUP_BY);
                if (!groupByField1.equals(groupBy) && !groupByField2.equals(groupBy)) {
                    continue;
                }
                List<HashMap<String, String>> buckets = (List<HashMap<String, String>>) entry.get(BUCKETS);
                for (HashMap<String, String> bucket : buckets) {
                    names.add(toCamelCase(bucket.get(METRIC_NAME)));
                }
            }
        }
        return names;
    }

    private boolean allNamesContainedInList(Set<String> names, Set<String> allowed) {
        if (names.isEmpty()) {
            return true;
        }
        for (String name : names) {
            if (!allowed.contains(name)) {
                return false;
            }
        }
        return true;
    }

    public Set<String> verifyPropertyType(RequestInfo requestInfo, List<Data> ingestData) {
        log.debug("Fetching property types; ingest batch size: {}", ingestData.size());
        String mdmsURL = mdmsHost + mdmsEndpoint;
        List<Map<String, String>> jsonOutput = fetchMdmsList(requestInfo, mdmsURL, "propertyType", MDMS_MODULE_TENANT,
                MDMS_PROPERTYTYPE_PATH);

        Set<String> usageList = new HashSet<>();
        for (Map<String, String> usageCat : jsonOutput) {
            usageList.add(usageCat.get(FIELD_CODE));
        }
        return usageList;
    }

    public Set<String> verifyPaymentChannel(RequestInfo requestInfo, List<Data> ingestData) {
        log.debug("Fetching payment channels; ingest batch size: {}", ingestData.size());
        String mdmsURL = mdmsHost + mdmsEndpoint;
        List<Map<String, String>> jsonOutput = fetchMdmsList(requestInfo, mdmsURL, "PaymentChannel",
                MDMS_MODULE_COMMON_MASTERS, MDMS_PAYMENTCHANNEL_PATH);

        Set<String> paymentChannelList = new HashSet<>();
        for (Map<String, String> paymentType : jsonOutput) {
            paymentChannelList.add(paymentType.get(FIELD_CODE));
        }
        return paymentChannelList;
    }

    private List<Map<String, String>> fetchMdmsList(RequestInfo requestInfo, String mdmsURL, String masterName,
            String moduleName, String jsonPath) {
        MasterDetail mstrDetail = MasterDetail.builder().name(masterName).filter(MDMS_ACTIVE_FILTER).build();
        ModuleDetail moduleDetail = ModuleDetail.builder().moduleName(moduleName)
                .masterDetails(List.of(mstrDetail)).build();
        MdmsCriteria mdmsCriteria = MdmsCriteria.builder().moduleDetails(List.of(moduleDetail)).tenantId(MDMS_TENANT_ID)
                .build();
        MdmsCriteriaReq mdmsConfig = MdmsCriteriaReq.builder().requestInfo(requestInfo).mdmsCriteria(mdmsCriteria).build();

        log.info("URI: {}", mdmsURL);
        try {
            log.info(objectMapper.writeValueAsString(mdmsConfig));
            Object response = restTemplate.postForObject(mdmsURL, mdmsConfig, Map.class);
            return JsonPath.read(response, jsonPath);
        } catch (ResourceAccessException e) {
            Map<String, String> map = new HashMap<>();
            map.put(null, e.getMessage());
            throw new CustomException(map);
        } catch (HttpClientErrorException e) {
            log.info(LOG_MDMS_ERROR_PREFIX + "{}", e.getResponseBodyAsString());
            throw new ServiceCallException(e.getResponseBodyAsString());
        } catch (Exception e) {
            log.error(LOG_EXCEPTION_SEARCHER, e);
            return null;
        }
    }

    public IngestAckData verifyIfDataAlreadyIngested(List<Data> ingestData) {
        List<String> keyDataToSearch = new ArrayList<>();
        Set<String> uniquenessHash = new HashSet<>();
        IngestAckData hashedData = new IngestAckData();
        List<AckEntity> ackEntityList = new ArrayList<>();

        ingestData.forEach(data -> {
            if (data.getWard().contains(":")) {
                data.setWard(data.getWard().replace(":", " "));
            }
            StringBuilder currKeyData = new StringBuilder();
            currKeyData.append(data.getDate()).append(":").append(data.getModule()).append(":").append(data.getWard())
                    .append(":").append(data.getUlb()).append(":").append(data.getRegion()).append(":").append(data.getState());
            log.info("Current key data: {}", currKeyData);
            if (uniquenessHash.contains(currKeyData.toString())) {
                throw new CustomException("EG_DS_SAME_RECORD_ERR", "Duplicate data found in the payload");
            }

            uniquenessHash.add(currKeyData.toString());
            keyDataToSearch.add(currKeyData.toString());
            ackEntityList.add(AckEntity.builder().datakey(currKeyData.toString()).uuid(UUID.randomUUID().toString()).build());
        });
        if (dataRepository.findIfRecordExists(keyDataToSearch)) {
            throw new CustomException("EG_DS_RECORD_ALREADY_INGESTED_ERR",
                    "Records for the given date and area details have already been ingested. No new data will be ingested.");
        }
        hashedData.setAckEntities(ackEntityList);

        return hashedData;
    }

    public void verifyIfMasterDataAlreadyIngested(MasterData masterData) {
        StringBuilder uri = new StringBuilder(applicationProperties.getElasticSearchHost() + "/");
        uri.append(applicationProperties.getMasterDataIndex());
        uri.append("/_search");
        uri.append("?q=financialYear").append(":").append(masterData.getFinancialYear()).append(" AND ").append("module")
                .append(":").append(masterData.getModule()).append(" AND ").append("region").append(":")
                .append(masterData.getRegion()).append(" AND ").append("state").append(":").append(masterData.getState());
        log.info(uri.toString());
        Integer numOfRecordsFound = repository.findIfRecordAlreadyExists(uri);
        if (numOfRecordsFound > 0) {
            throw new CustomException("EG_IDX_ERR",
                    "Records for the given financial year and module for the given state and area details have already been ingested, input data will not be ingested.");
        }
    }

    public void validateMaxDataListSize(IngestRequest ingestRequest) {
        if (ingestRequest.getIngestData().size() > applicationProperties.getMaxDataListSize()) {
            throw new CustomException("EG_DS_INGEST_ERR",
                    "Ingest service supports bulk data ingest requests of max size: "
                            + applicationProperties.getMaxDataListSize());
        }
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

    public Map<String, Map<String, Object>> stateListMDMS(RequestInfo requestInfo) {
        String mdmsURL = mdmsHost + mdmsEndpoint;

        List<Map<String, String>> nationalinfouser = fetchMdmsList(requestInfo, mdmsURL, "nationalInfoUser",
                MDMS_MODULE_TENANT, MDMS_NATIONALTENANTUSER_PATH);
        List<Map<String, String>> nationalinfo = fetchMdmsList(requestInfo, mdmsURL, "nationalInfo", MDMS_MODULE_TENANT,
                MDMS_NATIONALTENANTS_PATH);

        Map<String, Map<String, Object>> stateEmailMap = new HashMap<>();

        for (Map<String, String> state : nationalinfouser) {
            String stateCode = state.get(FIELD_STATE_CODE);
            String email = state.get(FIELD_EMAIL_ID);
            String nodalOfficer = state.get(FIELD_NODAL_OFFICER);
            if (stateCode != null && email != null) {
                Map<String, Object> officerInfo = new HashMap<>();
                officerInfo.put("email", email);
                officerInfo.put("nodalOfficer", nodalOfficer);
                officerInfo.put("ULBs", new ArrayList<>());

                @SuppressWarnings("unchecked")
                List<String> ulbs = (List<String>) officerInfo.get("ULBs");
                for (Map<String, String> stateUlb : nationalinfo) {
                    String stateWithUlb = stateUlb.get(FIELD_STATE_CODE);
                    String ulb = stateUlb.get(FIELD_CODE);
                    if (stateCode.equals(stateWithUlb) && ulb != null) {
                        ulbs.add(ulb);
                    }
                }
                stateEmailMap.put(stateCode, officerInfo);
            }
        }
        return stateEmailMap;
    }
}