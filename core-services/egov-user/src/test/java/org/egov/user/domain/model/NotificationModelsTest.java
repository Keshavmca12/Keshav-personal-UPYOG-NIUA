package org.egov.user.domain.model;

import org.egov.common.contract.request.RequestInfo;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class NotificationModelsTest {

    @Test
    void tokenReq_builderAndDataMethods() {
        TokenReq req = TokenReq.builder()
                .code("code")
                .codeVerifier("verifier")
                .module("module")
                .authToken("token")
                .id("id-1")
                .build();

        assertEquals("code", req.getCode());
        assertEquals("verifier", req.getCodeVerifier());
        assertEquals("module", req.getModule());
        assertEquals("token", req.getAuthToken());
        assertEquals("id-1", req.getId());

        TokenReq empty = new TokenReq();
        empty.setCode("c");
        assertEquals("c", empty.getCode());
    }

    @Test
    void email_builderAndFlags() {
        Email email = Email.builder()
                .emailTo(Set.of("a@b.com"))
                .subject("subj")
                .body("body")
                .isHTML(true)
                .build();
        assertEquals("subj", email.getSubject());
        assertTrue(email.isHTML());

        Email noArgs = new Email();
        noArgs.setBody("b");
        assertEquals("b", noArgs.getBody());
    }

    @Test
    void emailRequest_andSmsRequest() {
        Email email = Email.builder().subject("s").build();
        RequestInfo requestInfo = RequestInfo.builder().apiId("user").build();
        EmailRequest emailRequest = EmailRequest.builder().email(email).requestInfo(requestInfo).build();
        assertSame(email, emailRequest.getEmail());

        SMSRequest smsRequest = new SMSRequest("9999999999", "hello");
        assertEquals("9999999999", smsRequest.getMobileNumber());
        assertEquals("hello", smsRequest.getMessage());
        assertTrue(smsRequest.toString().contains("hello"));
    }

    @Test
    void tokenRequest_wrapsTokenReq() {
        TokenReq tokenReq = TokenReq.builder().code("x").build();
        TokenRequest tokenRequest = TokenRequest.builder()
                .requestInfo(RequestInfo.builder().build())
                .tokenReq(tokenReq)
                .build();
        assertEquals("x", tokenRequest.getTokenReq().getCode());
    }
}