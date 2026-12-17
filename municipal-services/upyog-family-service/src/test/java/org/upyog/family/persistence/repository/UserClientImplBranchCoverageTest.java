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

    @Test
    @DisplayName("searchUsersByUuids returns empty for null or empty input")
    void searchUsersByUuids_EmptyInput() {
        assertTrue(userClient.searchUsersByUuids(null, requestInfo).isEmpty());
        assertTrue(userClient.searchUsersByUuids(Collections.emptyList(), requestInfo).isEmpty());
    }

    @Test
    @DisplayName("searchUsersByMobile returns empty for blank mobile")
    void searchUsersByMobile_BlankMobile() {
        assertTrue(userClient.searchUsersByMobile("  ", "pg.citya", requestInfo).isEmpty());
    }

    @Test
    @DisplayName("validatePropertyConsentToken fails when token blank")
    void validatePropertyConsentToken_BlankArgs() {
        assertFalse(userClient.validatePropertyConsentToken("", "tok", requestInfo));
        assertFalse(userClient.validatePropertyConsentToken("PT", "", requestInfo));
    }

    @Test
    @DisplayName("updateCitizenProfile returns null when profile not updatable")
    void updateCitizenProfile_NoUpdatableFields_ReturnsNull() {
        CitizenProfile bare = CitizenProfile.builder().uuid("u-1").build();
        assertEquals(null, userClient.updateCitizenProfile(bare, "pg.citya", requestInfo));
    }

    @Test
    @DisplayName("validateUserIsVerified rejects blank uuid")
    void validateUserIsVerified_BlankUuid() {
        assertThrows(CustomException.class, () -> userClient.validateUserIsVerified(" ", requestInfo));
    }

    @Test
    @DisplayName("searchFullProfilesByUuids returns empty when host not configured")
    void searchFullProfilesByUuids_MissingConfig() {
        UserClientImpl bare = new UserClientImpl(serviceRequestRepository, FamilyConfiguration.builder().build());
        assertTrue(bare.searchFullProfilesByUuids(Collections.singletonList("u-1"), "pg", requestInfo).isEmpty());
    }

    @Test
    @DisplayName("mapToCitizenProfile maps alternate guardian keys from user service payload")
    @SuppressWarnings("unchecked")
    void searchUsersByUuids_MapsLegacyGuardianKeys() {
        when(serviceRequestRepository.fetchResult(eq("http://localhost:8181/user/profile/_search"), any(HttpEntity.class)))
                .thenReturn(Map.of("user", List.of(Map.of(
                        "uuid", "u-legacy",
                        "name", "Legacy",
                        "fatherOrHusbandName", "Guard Name",
                        "relationship", "FATHER",
                        "alternatemobilenumber", "9999888877",
                        "isIdentityVerified", "true",
                        "dob", 631152000000L
                ))));

        Map<String, CitizenProfile> profiles = userClient.searchUsersByUuids(Collections.singletonList("u-legacy"), requestInfo);
        CitizenProfile profile = profiles.get("u-legacy");
        assertNotNull(profile);
        assertEquals("Guard Name", profile.getGuardian());
        assertEquals("FATHER", profile.getGuardianRelation());
        assertEquals("9999888877", profile.getAlternateMobileNumber());
        assertTrue(Boolean.TRUE.equals(profile.getIsIdentityVerified()));
    }

    @Test
    @DisplayName("createCitizenProfile returns local UUID when remote create fails")
    @SuppressWarnings("unchecked")
    void createCitizenProfile_RemoteFailure_FallbackLocalUuid() {
        when(serviceRequestRepository.fetchResult(eq("http://localhost:8181/user/profile/_create"), any(HttpEntity.class)))
                .thenThrow(new RuntimeException("down"));
        CitizenProfile input = CitizenProfile.builder().mobileNumber("9876501234").name("New User").gender("MALE").build();
        CitizenProfile created = userClient.createCitizenProfile(input, requestInfo);
        assertNotNull(created.getUuid());
        assertEquals("New User", created.getName());
    }

    @Test
    @DisplayName("createCitizenProfile null profile returns null")
    void createCitizenProfile_NullProfile() {
        assertEquals(null, userClient.createCitizenProfile(null, requestInfo));
    }

    @Test
    @DisplayName("createCitizenProfile rejects missing create path")
    void createCitizenProfile_MissingCreatePath() {
        FamilyConfiguration cfg = FamilyConfiguration.builder().userHost("http://localhost:8181").build();
        UserClientImpl bare = new UserClientImpl(serviceRequestRepository, cfg);
        assertThrows(CustomException.class,
                () -> bare.createCitizenProfile(CitizenProfile.builder().mobileNumber("9876500000").build(), requestInfo));
    }

    @Test
    @DisplayName("searchUserByAadhaar returns null when aadhaar blank")
    void searchUserByAadhaar_Blank() {
        assertEquals(null, userClient.searchUserByAadhaar(" ", "pg", requestInfo));
    }

    @Test
    @DisplayName("loginV2 throws when login path not configured")
    void loginV2_MissingPath() {
        UserClientImpl bare = new UserClientImpl(serviceRequestRepository, FamilyConfiguration.builder().userHost("http://h").build());
        assertThrows(CustomException.class, () -> bare.loginV2(Map.of("u", "1")));
    }

    @Test
    @DisplayName("mapToCitizenProfile parses dob from ISO and legacy date strings")
    @SuppressWarnings("unchecked")
    void searchUsersByUuids_ParsesMultipleDobFormats() {
        when(serviceRequestRepository.fetchResult(eq("http://localhost:8181/user/profile/_search"), any(HttpEntity.class)))
                .thenReturn(Map.of("user", List.of(
                        Map.of("uuid", "u-dob-1", "name", "A", "dob", "1990-05-15"),
                        Map.of("uuid", "u-dob-2", "name", "B", "dob", "15-05-1990"),
                        Map.of("uuid", "u-dob-3", "name", "C", "dob", 631152000000L)
                )));

        Map<String, CitizenProfile> profiles = userClient.searchUsersByUuids(List.of("u-dob-1", "u-dob-2", "u-dob-3"), requestInfo);
        assertNotNull(profiles.get("u-dob-1").getDob());
        assertNotNull(profiles.get("u-dob-2").getDob());
        assertEquals(631152000000L, profiles.get("u-dob-3").getDob());
    }

    @Test
    @DisplayName("validateUserIsVerified allows system user without lookup")
    void validateUserIsVerified_SystemUser() {
        assertEquals(null, userClient.validateUserIsVerified(FamilyConstants.SYSTEM_USER, requestInfo));
    }

    @Test
    @DisplayName("validateUserIsVerified throws when profile not identity verified")
    @SuppressWarnings("unchecked")
    void validateUserIsVerified_NotVerified() {
        when(serviceRequestRepository.fetchResult(eq("http://localhost:8181/user/profile/_search"), any(HttpEntity.class)))
                .thenReturn(Map.of("user", List.of(Map.of("uuid", "u-unver", "isIdentityVerified", false))));
        assertThrows(CustomException.class, () -> userClient.validateUserIsVerified("u-unver", requestInfo));
    }
}