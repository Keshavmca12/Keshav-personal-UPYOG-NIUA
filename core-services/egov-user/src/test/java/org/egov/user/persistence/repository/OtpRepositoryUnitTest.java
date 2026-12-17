package org.egov.user.persistence.repository;
import org.egov.tracer.model.ServiceCallException;
import org.egov.user.domain.model.OtpValidationRequest;
import org.egov.user.persistence.dto.Otp;
import org.egov.user.persistence.dto.OtpResponse;
import org.egov.user.web.contract.OtpValidateRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;
import java.nio.charset.StandardCharsets;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
@ExtendWith(MockitoExtension.class)
class OtpRepositoryUnitTest {
  @Mock RestTemplate rest; OtpRepository repo;
  @BeforeEach void setUp(){repo=new OtpRepository("http://o/","s","v",rest);} 
  @Test void otp(){
    when(rest.postForObject(contains("s"),any(),eq(OtpResponse.class))).thenReturn(new OtpResponse(Otp.builder().validationSuccessful(true).identity("9").build(),null));
    assertTrue(repo.isOtpValidationComplete(OtpValidationRequest.builder().mobileNumber("9").tenantId("t").otpReference("r").build()));
    when(rest.postForObject(contains("v"),any(),eq(OtpResponse.class))).thenReturn(new OtpResponse(Otp.builder().validationSuccessful(true).build(),null),
        new OtpResponse(null, null), new OtpResponse(null, null));
    assertTrue(repo.validateOtp(OtpValidateRequest.builder().build()));
    when(rest.postForObject(contains("v"),any(),eq(OtpResponse.class))).thenReturn(null);
    assertFalse(repo.validateOtp(OtpValidateRequest.builder().build()));
    doThrow(HttpClientErrorException.create(HttpStatus.BAD_REQUEST,"b",null,"e".getBytes(),StandardCharsets.UTF_8)).when(rest).postForObject(contains("v"),any(),eq(OtpResponse.class));
    assertThrows(ServiceCallException.class,()->repo.validateOtp(OtpValidateRequest.builder().build()));
  }
}
