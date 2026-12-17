package org.egov.nationaldashboardingest.service;

import com.fasterxml.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.egov.nationaldashboardingest.config.ApplicationProperties;
import org.egov.nationaldashboardingest.producer.Producer;
import org.egov.nationaldashboardingest.repository.ElasticSearchRepository;
import org.egov.nationaldashboardingest.utils.IngestConstants;
import org.egov.nationaldashboardingest.validators.IngestValidator;
import org.egov.nationaldashboardingest.web.models.AuditDetails;
import org.egov.nationaldashboardingest.web.models.IngestAckData;
import org.egov.nationaldashboardingest.web.models.IngestRequest;
import org.egov.nationaldashboardingest.web.models.Data;
import org.egov.nationaldashboardingest.web.models.MasterDataRequest;
import org.egov.tracer.model.CustomException;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
public class IngestService {

    private final CustomIndexRequestDecorator customIndexRequestDecorator;
    private final ElasticSearchRepository repository;
    private final ApplicationProperties applicationProperties;
    private final IngestValidator ingestValidator;
    private final Producer producer;

    public List<Integer> ingestData(IngestRequest ingestRequest) {

        ingestValidator.validateMaxDataListSize(ingestRequest);

        List<Integer> responseHash = new ArrayList<>();
        Map<String, List<JsonNode>> indexNameVsDocumentsToBeIndexed = new HashMap<>();

        validateTenantAccess(ingestRequest);

        Set<String> usageList = ingestValidator.verifyPropertyType(ingestRequest.getRequestInfo(), ingestRequest.getIngestData());
        Set<String> paymentChannelList = ingestValidator.verifyPaymentChannel(ingestRequest.getRequestInfo(), ingestRequest.getIngestData());

        IngestAckData dataToDb = ingestValidator.verifyIfDataAlreadyIngested(ingestRequest.getIngestData());

        ingestRequest.getIngestData().forEach(data ->
                processSingleIngestItem(ingestRequest, data, usageList, paymentChannelList,
                        indexNameVsDocumentsToBeIndexed, responseHash));

        repository.pushDataToKafkaConnector(indexNameVsDocumentsToBeIndexed);
        producer.push(applicationProperties.getKeyDataTopic(), dataToDb);

        return responseHash;
    }

    private void validateTenantAccess(IngestRequest ingestRequest) {
        String uuid = ingestRequest.getRequestInfo().getUserInfo().getUuid();
        Map<String, String> userUUID = applicationProperties.getNationalDashboardUser();
        log.info("Configured SUPERUUID: {}", userUUID.get(IngestConstants.SUPER_UUID_KEY));
        log.info("Incoming UUID: {}", uuid);
        if (!userUUID.get(IngestConstants.SUPER_UUID_KEY).equalsIgnoreCase(uuid)) {
            boolean isUlbValid = ingestValidator.verifyTenant(ingestRequest.getRequestInfo(), ingestRequest.getIngestData());
            if (!isUlbValid) {
                throw new CustomException("EG_DS_SAME_RECORD_ERR",
                        "State/ ULB name in request is not in sync with migrated tenant!!");
            }
        }
    }

    private void processSingleIngestItem(IngestRequest ingestRequest, Data data, Set<String> usageList,
            Set<String> paymentChannelList, Map<String, List<JsonNode>> indexNameVsDocumentsToBeIndexed,
            List<Integer> responseHash) {

        ingestValidator.verifyCrossStateRequest(data, ingestRequest.getRequestInfo());

        boolean isUsageCategoryValid = ingestValidator.verifyUsage(data, usageList);
        boolean isPaymentChannelValid = ingestValidator.verifyPayment(data, paymentChannelList);
        if (!isUsageCategoryValid) {
            throw new CustomException("EG_DS_INVALID_USAGE_ERR", "Invalid Usage Category!!");
        }
        if (!isPaymentChannelValid) {
            throw new CustomException("EG_DS_INVALID_PAYMENT_ERR", "Invalid Payment Channel!!");
        }

        ingestValidator.verifyDataStructure(data);
        enrichAuditDetails(ingestRequest);

        String moduleCode = data.getModule();
        List<JsonNode> flattenedIndexPayload = resolveFlattenedPayload(data);

        String indexKey = applicationProperties.getModuleIndexMapping().get(moduleCode);
        indexNameVsDocumentsToBeIndexed.merge(indexKey, flattenedIndexPayload, (existing, added) -> {
            existing.addAll(added);
            return existing;
        });

        responseHash.add(data.hashCode());
    }

    private List<JsonNode> resolveFlattenedPayload(Data data) {
        if (IngestConstants.MODULE_COMMON.equalsIgnoreCase(data.getModule())) {
            return customIndexRequestDecorator.createFlattenedIndexRequestForCommon(data);
        }
        return customIndexRequestDecorator.createFlattenedIndexRequest(data);
    }

    private void enrichAuditDetails(IngestRequest ingestRequest) {
        AuditDetails auditDetails = AuditDetails.builder()
                .createdBy(ingestRequest.getRequestInfo().getUserInfo().getUuid())
                .lastModifiedBy(ingestRequest.getRequestInfo().getUserInfo().getUuid())
                .lastModifiedTime(System.currentTimeMillis())
                .createdTime(System.currentTimeMillis())
                .build();
        ingestRequest.getIngestData().forEach(data -> data.setAuditDetails(auditDetails));
    }

    public void ingestMasterData(MasterDataRequest masterDataRequest) {

        ingestValidator.verifyCrossStateMasterDataRequest(masterDataRequest);
        ingestValidator.verifyMasterDataStructure(masterDataRequest.getMasterData());
        ingestValidator.verifyIfMasterDataAlreadyIngested(masterDataRequest.getMasterData());

        Map<String, List<String>> indexNameVsDocumentsToBeIndexed = new HashMap<>();
        List<String> flattenedIndexPayload =
                customIndexRequestDecorator.createFlattenedMasterDataRequest(masterDataRequest.getMasterData());

        indexNameVsDocumentsToBeIndexed.put(applicationProperties.getMasterDataIndex(), flattenedIndexPayload);
        repository.indexFlattenedDataToES(indexNameVsDocumentsToBeIndexed);
    }
}