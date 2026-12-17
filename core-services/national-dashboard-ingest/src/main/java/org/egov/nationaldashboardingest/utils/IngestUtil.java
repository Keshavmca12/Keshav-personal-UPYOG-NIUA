package org.egov.nationaldashboardingest.utils;

import com.fasterxml.jackson.databind.node.ObjectNode;
import org.egov.nationaldashboardingest.web.models.Data;
import org.egov.nationaldashboardingest.web.models.MasterData;
import org.springframework.stereotype.Component;
import org.springframework.util.ObjectUtils;

@Component
public class IngestUtil {

    public String convertFieldNameToCamelCase(String fieldName) {
        char[] chars = fieldName.toCharArray();
        chars[0] = Character.toLowerCase(chars[0]);
        return new String(chars);
    }

    public String capitalizeFieldName(String fieldName) {
        char[] chars = fieldName.toCharArray();
        chars[0] = Character.toUpperCase(chars[0]);
        return new String(chars);
    }

    public void enrichMetaDataInBaseDocumentStructureForDataIngest(ObjectNode baseDocumentStructure, Data ingestData) {
        baseDocumentStructure.put(IngestConstants.DATE, ingestData.getDate());
        baseDocumentStructure.put(IngestConstants.MODULE, ingestData.getModule());
        baseDocumentStructure.put(IngestConstants.REGION, ingestData.getRegion());
        baseDocumentStructure.put(IngestConstants.STATE, ingestData.getState());
        baseDocumentStructure.put(IngestConstants.ULB, ingestData.getUlb());
        baseDocumentStructure.put(IngestConstants.WARD, ingestData.getWard());
        if (!ObjectUtils.isEmpty(ingestData.getAuditDetails())) {
            baseDocumentStructure.put(IngestConstants.CREATED_BY, ingestData.getAuditDetails().getCreatedBy());
            putLongIfPresent(baseDocumentStructure, IngestConstants.CREATED_TIME,
                    ingestData.getAuditDetails().getCreatedTime());
            baseDocumentStructure.put(IngestConstants.LAST_MODIFIED_BY,
                    ingestData.getAuditDetails().getLastModifiedBy());
            putLongIfPresent(baseDocumentStructure, IngestConstants.LAST_MODIFIED_TIME,
                    ingestData.getAuditDetails().getLastModifiedTime());
        }
    }

    public void enrichMetaDataInBaseDocumentStructureForMasterDataIngest(ObjectNode baseDocumentStructure,
            MasterData masterData) {
        baseDocumentStructure.put(IngestConstants.MODULE, masterData.getModule());
        baseDocumentStructure.put(IngestConstants.REGION, masterData.getRegion());
        baseDocumentStructure.put(IngestConstants.STATE, masterData.getState());
        baseDocumentStructure.put(IngestConstants.ULB, masterData.getUlb());
        baseDocumentStructure.put(IngestConstants.FINANCIAL_YEAR, masterData.getFinancialYear());
        if (!ObjectUtils.isEmpty(masterData.getAuditDetails())) {
            putLongIfPresent(baseDocumentStructure, IngestConstants.CREATED_TIME,
                    masterData.getAuditDetails().getCreatedTime());
            baseDocumentStructure.put(IngestConstants.CREATED_BY, masterData.getAuditDetails().getCreatedBy());
            putLongIfPresent(baseDocumentStructure, IngestConstants.LAST_MODIFIED_TIME,
                    masterData.getAuditDetails().getLastModifiedTime());
            baseDocumentStructure.put(IngestConstants.LAST_MODIFIED_BY,
                    masterData.getAuditDetails().getLastModifiedBy());
        }
    }

    private static void putLongIfPresent(ObjectNode node, String fieldName, Long value) {
        if (value != null) {
            node.put(fieldName, value.longValue());
        }
    }
}