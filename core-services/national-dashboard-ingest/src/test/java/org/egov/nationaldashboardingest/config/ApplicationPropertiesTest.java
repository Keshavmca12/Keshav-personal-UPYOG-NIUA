package org.egov.nationaldashboardingest.config;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ApplicationPropertiesTest {

    @Test
    void gettersAndSetters() {
        ApplicationProperties props = new ApplicationProperties();
        props.setElasticSearchHost("http://es");
        props.setUserName("u");
        props.setPassword("p");
        props.setMasterDataIndex("idx");
        props.setKeyDataTopic("key");
        props.setBulkIngestTopic("bulk");
        props.setSaveBulkIngestJobTopic("save");
        props.setUpdateBulkIngestJobTopic("update");
        props.setIngestErrorQueue("err");
        props.setModuleIndexMapping(Map.of("PT", "pt"));
        props.setMaxDataListSize(10L);
        props.setMaxDataSizeKafka(5);
        props.setAdaptorIngestSystemRole("ROLE");
        props.setNationalDashboardUser(Map.of("SUPERUUID", "uuid"));
        props.setNationalDashboardUsageTypePT(List.of("m"));
        props.setIsLegacyVersionES(false);
        props.setEmailNotifTopic("email");
        props.setAwsS3AccessKey("ak");
        props.setAwsS3SecretKey("sk");
        props.setAwsS3Region("r");
        props.setAwsS3Bucket("b");
        props.setBulkIngestTempDir("/tmp");
        props.setBatchSize(100);
        props.setTrustSelfSignedSsl(true);

        assertEquals("http://es", props.getElasticSearchHost());
        assertEquals("bulk", props.getBulkIngestTopic());
        assertTrue(props.isTrustSelfSignedSsl());
    }
}