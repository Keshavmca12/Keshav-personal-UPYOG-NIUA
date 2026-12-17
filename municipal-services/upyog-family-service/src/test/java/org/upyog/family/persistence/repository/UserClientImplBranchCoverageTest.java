package org.upyog.family.persistence.repository;

import org.egov.common.contract.request.RequestInfo;
import org.egov.common.contract.request.User;
import org.egov.tracer.model.CustomException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.HttpEntity;
import org.upyog.family.config.FamilyConfiguration;
import org.upyog.family.domain.service.asset.UrbanPropertyService;
import org.upyog.family.util.FamilyConstants;
import org.upyog.family.web.contract.CitizenProfile;
import org.upyog.family.web.contract.UserDocument;
import org.upyog.family.web.contract.property.UrbanPropertyConsentValidateResponse;

import java.util.Collections;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class UserClientImplBranchCoverageTest {

    @Mock private ServiceRequestRepository serviceRequestRepository;
    @Mock private UrbanPropertyService urbanPropertyService;

    private UserClientImpl userClient;
    private RequestInfo requestInfo;

    @BeforeEach
    void setUp() {
        FamilyConfiguration configuration = FamilyConfiguration.builder()
                .userHost("http://localhost:8181")
                .userSearchPath("/user/profile/_search")
                .userAadhaarSearchPath("/user/profile/aadhaar/_search")
                .userLoginV2Path("/user/users/v2/_login")
                .userCreatePath("/user/profile/_create")
                .userUpdatePath("/user/profile/_update")
                .build();
        @SuppressWarnings("unchecked")
        ObjectProvider<UrbanPropertyService> provider = org.mockito.Mockito.mock(ObjectProvider.class);
        when(provider.getIfAvailable()).thenReturn(urbanPropertyService);
        userClient = new UserClientImpl(serviceRequestRepository, configuration, provider);
        requestInfo = RequestInfo.builder()
                .userInfo(User.builder().uuid("caller-1").type("CITIZEN").build())
                .build();
    }

    @Test
    @DisplayName("validateCallerIsVerified rejects when userInfo missing")
    void validateCallerIsVerified_NoUserInfo_Throws() {
        assertThrows(CustomException.class,
                () -> userClient.validateCallerIsVerified(RequestInfo.builder().build()));
    }

    @Test
    @DisplayName("validatePropertyConsentToken delegates to UrbanPropertyService when available")
    void validatePropertyConsentToken_DelegatesToUrbanService() {
        when(urbanPropertyService.validateConsentToken(any()))
                .thenReturn(UrbanPropertyConsentValidateResponse.builder().valid(true).build());
        assertTrue(userClient.validatePropertyConsentToken("PT-1", "tok", requestInfo));
    }

    @Test
    @DisplayName("searchUsersByMobile returns empty list when remote returns null user key")
    @SuppressWarnings("unchecked")
    void searchUsersByMobile_NullUsers_ReturnsEmpty() {
        when(serviceRequestRepository.fetchResult(eq("http://localhost:8181/user/profile/_search"), any(HttpEntity.class)))
                .thenReturn(Map.of());
        assertTrue(userClient.searchUsersByMobile("9876500000", "pg.citya", requestInfo).isEmpty());
    }

    @Test
    @DisplayName("createCitizenProfile rejects when user host is not configured")
    void createCitizenProfile_MissingHost_Throws() {
        FamilyConfiguration bare = FamilyConfiguration.builder().userCreatePath("/user/profile/_create").build();
        UserClientImpl bareClient = new UserClientImpl(serviceRequestRepository, bare);
        CitizenProfile profile = CitizenProfile.builder().tenantId("pg").name("A").mobileNumber("9876500001").build();
        assertThrows(CustomException.class, () -> bareClient.createCitizenProfile(profile, requestInfo));
    }

    @Test
    @DisplayName("updateCitizenProfile maps guardian relation and spouse name branches")
    @SuppressWarnings("unchecked")
    void updateCitizenProfile_GuardianSpouseBranches() {
        CitizenProfile input = CitizenProfile.builder()
                .uuid("u-1")
                .spouseName("Spouse A")
                .guardian("Guard B")
                .guardianRelation("MOTHER")
                .emailId("a@b.com")
                .build();
        when(serviceRequestRepository.fetchResult(eq("http://localhost:8181/user/profile/_update"), any(HttpEntity.class)))
                .thenReturn(Map.of("user", List.of(Map.of("uuid", "u-1", "emailId", "a@b.com"))));

        CitizenProfile updated = userClient.updateCitizenProfile(input, "pg.citya", requestInfo);
        assertNotNull(updated);
        assertEquals("a@b.com", updated.getEmailId());
    }

    @Test
    @DisplayName("searchFullProfilesByUuids maps nested document list")
    @SuppressWarnings("unchecked")
    void searchFullProfilesByUuids_MapsDocuments() {
        when(serviceRequestRepository.fetchResult(eq("http://localhost:8181/user/profile/_search"), any(HttpEntity.class)))
                .thenReturn(Map.of("user", List.of(Map.of(
                        "uuid", "u-doc",
                        "name", "Doc User",
                        "documents", List.of(Map.of(
                                "id", "d1",
                                "filestoreId", "fs-doc",
                                "documentType", "PAN"
                        ))
                ))));

        Map<String, CitizenProfile> profiles = userClient.searchFullProfilesByUuids(
                Collections.singletonList("u-doc"), "pg.citya", requestInfo);
        CitizenProfile profile = profiles.get("u-doc");
        assertNotNull(profile);
        assertNotNull(profile.getDocuments());
        assertEquals(1, profile.getDocuments().size());
        UserDocument doc = profile.getDocuments().get(0);
        assertEquals("fs-doc", doc.getFilestoreId());
    }

    @Test
    @DisplayName("loginV2 forwards payload to configured login path")
    @SuppressWarnings("unchecked")
    void loginV2_ForwardsPayload() {
        when(serviceRequestRepository.fetchResult(eq("http://localhost:8181/user/users/v2/_login"), any(HttpEntity.class)))
                .thenReturn(Map.of("access_token", "jwt-token"));

        Map<String, Object> response = userClient.loginV2(Map.of("username", "9876500000", "password", "otp"));
        assertEquals("jwt-token", response.get("access_token"));
        verify(serviceRequestRepository).fetchResult(eq("http://localhost:8181/user/users/v2/_login"), any(HttpEntity.class));
    }

    @Test
    @DisplayName("searchUserByAadhaar queries aadhaar endpoint")
    @SuppressWarnings("unchecked")
    void searchUserByAadhaar_UsesDedicatedPath() {
        when(serviceRequestRepository.fetchResult(eq("http://localhost:8181/user/profile/aadhaar/_search"), any(HttpEntity.class)))
                .thenReturn(Map.of("user", List.of(Map.of("uuid", "u-aad", "aadhaarNumber", "XXXXXXXX1234"))));

        CitizenProfile profile = userClient.searchUserByAadhaar("123412341234", "pg.citya", requestInfo);
        assertNotNull(profile);
        assertEquals("u-aad", profile.getUuid());
    }

    @Test
    @DisplayName("validateCallerIsVerified allows system user without remote lookup")
    void validateCallerIsVerified_SystemUser_Allowed() {
        RequestInfo system = RequestInfo.builder()
                .userInfo(User.builder().uuid(FamilyConstants.SYSTEM_USER).build())
                .build();
        assertEquals(null, userClient.validateCallerIsVerified(system));
    }

    @Test
    @DisplayName("validateCallerIsVerified allows employee without remote lookup")
    void validateCallerIsVerified_Employee_Allowed() {
        RequestInfo employee = RequestInfo.builder()
                .userInfo(User.builder().uuid("emp-1").type(FamilyConstants.USER_TYPE_EMPLOYEE).build())
                .build();
        assertEquals(null, userClient.validateCallerIsVerified(employee));
    }
}