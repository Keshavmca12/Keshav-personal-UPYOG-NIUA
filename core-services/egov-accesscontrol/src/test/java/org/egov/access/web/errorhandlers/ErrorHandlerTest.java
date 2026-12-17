package org.egov.access.web.errorhandlers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import org.egov.access.web.contract.factory.ResponseInfoFactory;
import org.egov.common.contract.request.RequestInfo;
import org.egov.common.contract.response.ResponseInfo;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.MockitoJUnitRunner;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;

@RunWith(MockitoJUnitRunner.class)
public class ErrorHandlerTest {

	@Mock
	private ResponseInfoFactory responseInfoFactory;

	@InjectMocks
	private ErrorHandler errorHandler;

	private RequestInfo requestInfo;

	@Before
	public void setUp() {
		requestInfo = new RequestInfo();
		when(responseInfoFactory.createResponseInfoFromRequestInfo(requestInfo, false))
				.thenReturn(ResponseInfo.builder().status("failed").build());
	}

	@Test
	public void testGetErrorResponseEntityForMissingRequestInfo() {
		BindingResult bindingResult = new BeanPropertyBindingResult(new Object(), "target");
		bindingResult.addError(new FieldError("target", "field", "bad", false, null, null, "invalid"));

		ResponseEntity<ErrorResponse> entity = errorHandler.getErrorResponseEntityForMissingRequestInfo(bindingResult,
				requestInfo);

		assertThat(entity.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
		assertThat(entity.getBody().getError().getCode()).isEqualTo(400);
		assertThat(entity.getBody().getError().getFields()).containsKey("field");
	}

	@Test
	public void testGetErrorResponseEntityForMissingParameters() {
		BindingResult bindingResult = new BeanPropertyBindingResult(new Object(), "target");
		ResponseEntity<ErrorResponse> entity = errorHandler.getErrorResponseEntityForMissingParameters(bindingResult,
				requestInfo);
		assertThat(entity.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
		assertThat(entity.getBody().getError().getMessage()).isEqualTo("Missing Required Query Parameter");
	}

	@Test
	public void testGetResponseEntityForUnexpectedErrors() {
		ResponseEntity<ErrorResponse> entity = errorHandler.getResponseEntityForUnexpectedErrors(requestInfo);
		assertThat(entity.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
		assertThat(entity.getBody().getError().getCode()).isEqualTo(500);
	}

	@Test
	public void testGetErrorResponseEntityForBindingErrorsWithDateField() {
		BindingResult bindingResult = new BeanPropertyBindingResult(new Object(), "target");
		bindingResult.addError(new FieldError("target", "startDate", new java.util.Date(), false, null, null,
				"invalid date"));
		ResponseEntity<ErrorResponse> entity = errorHandler.getErrorResponseEntityForBindingErrors(bindingResult,
				requestInfo);
		assertThat(entity.getBody().getError().getFields()).containsKey("startDate");
	}

}