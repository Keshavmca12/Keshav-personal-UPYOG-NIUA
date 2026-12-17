package org.egov.nationaldashboardingest.utils;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.egov.nationaldashboardingest.web.models.AuditDetails;
import org.egov.nationaldashboardingest.web.models.Data;
import org.egov.nationaldashboardingest.web.models.MasterData;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(MockitoExtension.class)
class IngestUtilTest {

    @InjectMocks
    private IngestUtil ingestUtil;

    private final ObjectMapper mapper = new ObjectMapper();

    @Test
    void convertFieldNameToCamelCase() {
        assertEquals("usageCategory", ingestUtil.convertFieldNameToCamelCase("UsageCategory"));
    }

    @Test
    void capitalizeFieldName() {
        assertEquals("UsageCategory", ingestUtil.capitalizeFieldName("usageCategory"));
    }

    @Test
    void enrichMetaDataForDataIngest() {
        ObjectNode node = mapper.createObjectNode();
        AuditDetails audit = AuditDetails.builder().createdBy("u").lastModifiedBy("u")
                .createdTime(1L).lastModifiedTime(2L).build();
        Data data = Data.builder().date("01-01-2020").module("COMMON").region("r").state("s")
                .ulb("u").ward("w").auditDetails(audit).metrics(new java.util.HashMap<>()).build();
        ingestUtil.enrichMetaDataInBaseDocumentStructureForDataIngest(node, data);
        assertEquals("COMMON", node.get("module").asText());
        assertEquals("u", node.get("createdBy").asText());
    }

    @Test
    void enrichMetaDataForMasterDataIngest() {
        ObjectNode node = mapper.createObjectNode();
        MasterData md = MasterData.builder().module("PT").region("r").state("s").ulb("u")
                .financialYear("2020-21").metrics(new java.util.HashMap<>()).build();
        ingestUtil.enrichMetaDataInBaseDocumentStructureForMasterDataIngest(node, md);
        assertEquals("2020-21", node.get("financialYear").asText());
    }

    @Test
    void enrichMetaDataForMasterDataIngest_withAuditDetails() {
        ObjectNode node = mapper.createObjectNode();
        var audit = org.egov.nationaldashboardingest.web.models.AuditDetails.builder()
                .createdBy("u").lastModifiedBy("u").createdTime(1L).lastModifiedTime(2L).build();
        MasterData md = MasterData.builder().module("PT").region("r").state("s").ulb("u")
                .financialYear("2020-21").metrics(new java.util.HashMap<>()).auditDetails(audit).build();
        ingestUtil.enrichMetaDataInBaseDocumentStructureForMasterDataIngest(node, md);
        assertEquals("u", node.get("createdBy").asText());
    }

    @Test
    void enrichMetaDataForDataIngest_withoutAuditDetails() {
        ObjectNode node = mapper.createObjectNode();
        Data data = Data.builder().date("01-01-2020").module("COMMON").region("r").state("s")
                .ulb("u").ward("w").metrics(new java.util.HashMap<>()).build();
        ingestUtil.enrichMetaDataInBaseDocumentStructureForDataIngest(node, data);
        assertFalse(node.has("createdBy"));
    }
}