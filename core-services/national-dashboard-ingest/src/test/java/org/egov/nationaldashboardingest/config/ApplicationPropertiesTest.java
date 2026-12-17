package org.egov.nationaldashboardingest.config;

import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ApplicationPropertiesTest {

    @Test
    void gettersAndSetters_coverAllFields() {
        ApplicationProperties props = new ApplicationProperties();
        props.setElasticSearchHost("http://es");
        props.setUserName("u");
        props.setPassword("p");
        props.setMasterDataIndex("master-data-index");
        props.setKeyDataTopic("key-topic");
        props.setBulkIngestTopic("bulk-topic");
        props.setSaveBulkIngestJobTopic("save-topic");
        props.setUpdateBulkIngestJobTopic("update-topic");
        props.setIngestErrorQueue("err-queue");

        Map<String, String> moduleIndex = Map.of("PT", "pt-index", "COMMON", "common-index");
        props.setModuleIndexMapping(moduleIndex);

        Map<String, Map<String, String>> moduleFields = new HashMap<>();
        moduleFields.put("COMMON", Map.of("count", "NUMBER"));
        props.setModuleFieldsMapping(moduleFields);

        Map<String, List<String>> groupBy = Map.of("COMMON", List.of("serviceModuleCode"));
        props.setModuleAllowedGroupByFieldsMapping(groupBy);

        Map<String, Map<String, String>> masterFields = Map.of("PT", Map.of("ulbName", "STRING"));
        props.setMasterModuleFieldsMapping(masterFields);

        props.setMaxDataListSize(200L);
        props.setMaxDataSizeKafka(39);
        props.setAdaptorIngestSystemRole("NDA_SYSTEM");
        props.setNationalDashboardUser(Map.of("SUPERUUID", "uuid-1"));

        props.setNationalDashboardUsageTypePT(List.of("todaysCollection"));
        props.setNationalDashboardUsageTypeWS(List.of("waterConnections"));
        props.setNationalDashboardUsageTypeFSM(List.of("todaysCollection"));
        props.setNationalDashboardUsageTypeNOC(List.of("actualNOCIssued"));
        props.setNationalDashboardpaymentChannel(List.of("todaysCollection"));
        props.setNationalDashboardpaymentChannelMISC(List.of("numberOfReceipts"));

        props.setIsLegacyVersionES(true);
        props.setEmailNotifTopic("email-topic");
        props.setAwsS3AccessKey("access");
        props.setAwsS3SecretKey("secret");
        props.setAwsS3Region("ap-south-1");
        props.setAwsS3Bucket("bucket");
        props.setAwsS3Folder("folder/prefix");
        props.setBulkIngestTempDir("/tmp/bulk");
        props.setBatchSize(100);
        props.setTrustSelfSignedSsl(true);

        assertEquals("http://es", props.getElasticSearchHost());
        assertEquals(moduleFields, props.getModuleFieldsMapping());
        assertEquals(masterFields, props.getMasterModuleFieldsMapping());
        assertEquals(groupBy, props.getModuleAllowedGroupByFieldsMapping());
        assertEquals(List.of("waterConnections"), props.getNationalDashboardUsageTypeWS());
        assertEquals(List.of("actualNOCIssued"), props.getNationalDashboardUsageTypeNOC());
        assertEquals(List.of("numberOfReceipts"), props.getNationalDashboardpaymentChannelMISC());
        assertTrue(props.getIsLegacyVersionES());
        assertEquals("folder/prefix", props.getAwsS3Folder());
        assertEquals(39, props.getMaxDataSizeKafka());
    }
}