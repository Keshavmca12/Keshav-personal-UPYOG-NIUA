package org.egov.tracer.model;

import org.junit.jupiter.api.Test;
import org.springframework.validation.BeanPropertyBindingResult;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class TracerModelCoverageTest {

    @Test
    void coversErrorAndErrorRes() {
        Error error = new Error("id", "code", "msg", "desc");
        error.setParams(List.of("p1"));
        assertEquals("code", error.getCode());

        ErrorRes errorRes = new ErrorRes();
        errorRes.setErrors(List.of(error));
        assertEquals(1, errorRes.getErrors().size());
    }

    @Test
    void coversCustomExceptionVariants() {
        assertNull(new CustomException().getCode());
        CustomException fromMap = new CustomException(Map.of("k", "v"));
        assertEquals("v", fromMap.getErrors().get("k"));
        CustomException fromCode = new CustomException("C", "M");
        assertEquals("C", fromCode.getCode());
    }

    @Test
    void coversBindingAndServiceExceptions() {
        BeanPropertyBindingResult bindingResult = new BeanPropertyBindingResult(new Object(), "o");
        CustomBindingResultExceprion bindingEx = new CustomBindingResultExceprion(bindingResult);
        assertSame(bindingResult, bindingEx.getBindingResult());

        ServiceCallException serviceEx = new ServiceCallException("{\"x\":1}");
        assertEquals("{\"x\":1}", serviceEx.getError());
    }

    @Test
    void coversErrorQueueAndDetailModels() {
        ErrorQueueContract contract = ErrorQueueContract.builder()
                .id("1").message("m").correlationId("c").build();
        assertEquals("1", contract.getId());

        ApiDetails apiDetails = ApiDetails.builder().url("u").requestBody("{}").build();
        ErrorEntity entity = ErrorEntity.builder().errorCode("E").errorMessage("m").errorType(ErrorType.RECOVERABLE).build();
        ErrorDetail detail = ErrorDetail.builder().apiDetails(apiDetails).errors(List.of(entity)).build();
        assertEquals("u", detail.getApiDetails().getUrl());

        ErrorDetailDTO dto = new ErrorDetailDTO();
        dto.setUuid("uuid");
        dto.setStatus(Status.PENDING);
        dto.setRetryCount(0);
        dto.setAuditDetails(AuditDetails.builder().createdBy("a").build());
        assertEquals(Status.PENDING, dto.getStatus());
    }
}