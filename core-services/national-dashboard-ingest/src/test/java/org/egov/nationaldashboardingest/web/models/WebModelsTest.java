package org.egov.nationaldashboardingest.web.models;

import org.egov.common.contract.request.RequestInfo;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class WebModelsTest {

    @Test
    void bulkIngestStatus_fromCode() {
        assertEquals(BulkIngestStatus.SUCCESS, BulkIngestStatus.fromCode(1));
        assertEquals(BulkIngestStatus.FAILED, BulkIngestStatus.fromCode(99));
        assertNotNull(BulkIngestStatus.SUCCESS.getMessage());
    }

    @Test
    void dataBuilderAndAccessors() {
        HashMap<String, Object> metrics = new HashMap<>();
        metrics.put("k", 1);
        Data data = Data.builder().date("01-01-2020").module("COMMON").ward("w").ulb("u")
                .region("r").state("s").metrics(metrics).build();
        assertEquals("COMMON", data.getModule());
        data.setWard("w2");
        assertEquals("w2", data.getWard());
    }

    @Test
    void ingestRequestResponseBuilders() {
        IngestRequest request = IngestRequest.builder()
                .requestInfo(RequestInfo.builder().build())
                .ingestData(List.of())
                .build();
        IngestResponse response = IngestResponse.builder().responseHash(List.of(1)).build();
        assertNotNull(request.getRequestInfo());
        assertEquals(1, response.getResponseHash().get(0));
    }

    @Test
    void bulkIngestModels() {
        BulkIngestInitDetail detail = new BulkIngestInitDetail("f.xlsx", "pb");
        BulkIngestInitRequest initRequest = BulkIngestInitRequest.builder().details(detail).build();
        BulkIngestInitResponse initResponse = BulkIngestInitResponse.builder().status("SUCCESS").statusCode(1).build();
        BulkIngestJob job = BulkIngestJob.builder().id("1").fileName("f").status("IN_PROGRESS").build();
        assertEquals("f.xlsx", initRequest.getDetails().getFileName());
        assertEquals("SUCCESS", initResponse.getStatus());
        assertEquals("f", job.getFileName());
    }

    @Test
    void emailAndMasterModels() {
        Email email = Email.builder().subject("s").body("b").emailTo(Set.of("a@b.com")).build();
        EmailRequest emailRequest = EmailRequest.builder().email(email).build();
        MasterData masterData = MasterData.builder().module("PT").financialYear("2020-21")
                .metrics(new HashMap<>()).region("r").state("s").ulb("u").build();
        MasterDataRequest mdReq = MasterDataRequest.builder().masterData(masterData).build();
        assertEquals("s", email.getSubject());
        assertNotNull(emailRequest.getEmail());
        assertEquals("PT", mdReq.getMasterData().getModule());
    }

    @Test
    void bulkIngestJobRequestAndProducerPojo() {
        BulkIngestJob job = BulkIngestJob.builder()
                .id("id-1").fileName("f.psv").stateCode("pb").status("COMPLETED")
                .totalRowsProcessed(10).failedRowsCount(1).createdTime(1L).lastModifiedTime(2L)
                .build();
        BulkIngestJobRequest jobRequest = BulkIngestJobRequest.builder().bulkIngestJob(job).build();
        BulkIngestInitResponse response = BulkIngestInitResponse.builder()
                .status("SUCCESS").statusCode(1).message("ok").build();
        ProducerPOJO pojo = ProducerPOJO.builder()
                .requestInfo(RequestInfo.builder().apiId("api").build())
                .records(List.of())
                .build();
        assertEquals(job, jobRequest.getBulkIngestJob());
        assertEquals("ok", response.getMessage());
        assertEquals("api", pojo.getRequestInfo().getApiId());
    }

    @Test
    void miscModels() {
        AckEntity ack = AckEntity.builder().uuid("u").datakey("k").build();
        IngestAckData ackData = IngestAckData.builder().ackEntities(List.of(ack)).build();
        IngestRowData row = IngestRowData.builder().data(Data.builder().module("PGR").date("01-01-2020")
                .ward("w").ulb("u").region("r").state("s").metrics(new HashMap<>()).build()).build();
        ProducerPOJO pojo = ProducerPOJO.builder().records(List.of()).build();
        RequestInfoWrapper wrapper = RequestInfoWrapper.builder().requestInfo(RequestInfo.builder().build()).build();
        Attachments att = new Attachments();
        att.setFileName("f.xlsx");
        assertEquals("k", ackData.getAckEntities().get(0).getDatakey());
        assertEquals("PGR", row.getData().getModule());
        assertNotNull(pojo.getRecords());
        assertNotNull(wrapper.getRequestInfo());
        assertEquals("f.xlsx", att.getFileName());
    }
}