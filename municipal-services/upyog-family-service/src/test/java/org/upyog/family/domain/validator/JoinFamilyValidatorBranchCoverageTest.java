package org.upyog.family.domain.validator;

import org.egov.common.contract.request.RequestInfo;
import org.egov.common.contract.request.User;
import org.egov.tracer.model.CustomException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.upyog.family.domain.model.FamilyStatus;
import org.upyog.family.domain.service.master.FamilyMasterDataService;
import org.upyog.family.persistence.repository.FamilyRepository;
import org.upyog.family.persistence.repository.FileStoreClient;
import org.upyog.family.persistence.repository.RequesterDxClient;
import org.upyog.family.persistence.repository.UserClient;
import org.upyog.family.util.FamilyConstants;
import org.upyog.family.web.contract.Family;
import org.upyog.family.web.contract.JoinFamilyRequest;
import org.upyog.family.web.contract.RuralPropertyDetail;
import org.upyog.family.web.contract.UrbanPropertyDetail;
import org.upyog.family.web.contract.UserProperty;

import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class JoinFamilyValidatorBranchCoverageTest {

    @Mock private FamilyRepository familyRepository;
    @Mock private FamilyMasterDataService masterDataService;
    @Mock private RequesterDxClient requesterDxClient;
    @Mock private UserClient userClient;
    @Mock private FileStoreClient fileStoreClient;
    @InjectMocks private JoinFamilyValidator validator;

    private Family activeFamily;
    private RequestInfo applicantRequest;

    @BeforeEach
    void setUp() {
        applicantRequest = RequestInfo.builder().userInfo(User.builder().uuid("applicant-uuid").build()).build();
        activeFamily = Family.builder()
                .familyId("FAM-JOIN")
                .tenantId("pg.citya")
                .status(FamilyStatus.ACTIVE)
                .headUserUuid("hof-uuid")
                .build();
        when(familyRepository.findActiveFamilyIdsByMemberUuid("applicant-uuid")).thenReturn(Collections.emptyList());
    }

    @Test
    @DisplayName("validate rejects inactive target family")
    void validate_InactiveFamily() {
        activeFamily.setStatus(FamilyStatus.INACTIVE);
        assertThrows(CustomException.class, () -> validator.validate(baseJoinRequest(), activeFamily));
    }

    @Test
    @DisplayName("validate rejects impersonated applicant UUID")
    void validate_CallerApplicantMismatch() {
        JoinFamilyRequest req = baseJoinRequest();
        req.setRequestInfo(RequestInfo.builder().userInfo(User.builder().uuid("other-user").build()).build());
        assertThrows(CustomException.class, () -> validator.validate(req, activeFamily));
    }

    @Test
    @DisplayName("validate rejects urban property without consent token")
    void validate_UrbanPropertyMissingConsent() {
        JoinFamilyRequest req = baseJoinRequest();
        req.setProperties(Collections.singletonList(UserProperty.builder()
                .localityType(FamilyConstants.LOCALITY_TYPE_URBAN)
                .ownershipType("INDIVIDUAL")
                .urbanPropertyDetail(UrbanPropertyDetail.builder().upyogPropertyId("PT-JOIN-1").build())
                .build()));
        CustomException ex = assertThrows(CustomException.class, () -> validator.validate(req, activeFamily));
        assertEquals(FamilyConstants.ERROR_PROPERTY_CONSENT_TOKEN_REQUIRED, ex.getCode());
    }

    @Test
    @DisplayName("validate succeeds for rural property declaration")
    void validate_RuralPropertyDeclaration() {
        JoinFamilyRequest req = baseJoinRequest();
        req.setProperties(Collections.singletonList(UserProperty.builder()
                .localityType(FamilyConstants.LOCALITY_TYPE_RURAL)
                .ownershipType("INDIVIDUAL")
                .ruralPropertyDetail(RuralPropertyDetail.builder()
                        .gramPanchayat("GP-A")
                        .villageName("Village-A")
                        .surveyNumber("S-42")
                        .propertyType("AGRICULTURAL")
                        .propertyUsage("FARMING")
                        .build())
                .build()));
        assertDoesNotThrow(() -> validator.validate(req, activeFamily));
    }

    @Test
    @DisplayName("validate rejects invalid urban consent token")
    void validate_UrbanInvalidConsent() {
        when(userClient.validatePropertyConsentToken(eq("PT-JOIN-2"), eq("BAD"), any())).thenReturn(false);
        JoinFamilyRequest req = baseJoinRequest();
        req.setProperties(Collections.singletonList(UserProperty.builder()
                .localityType(FamilyConstants.LOCALITY_TYPE_URBAN)
                .ownershipType("INDIVIDUAL")
                .consentToken("BAD")
                .urbanPropertyDetail(UrbanPropertyDetail.builder().upyogPropertyId("PT-JOIN-2").consentToken("BAD").build())
                .build()));
        assertThrows(CustomException.class, () -> validator.validate(req, activeFamily));
    }

    private JoinFamilyRequest baseJoinRequest() {
        return JoinFamilyRequest.builder()
                .requestInfo(applicantRequest)
                .familyId("FAM-JOIN")
                .tenantId("pg.citya")
                .applicantUserUuid("applicant-uuid")
                .relationshipWithHead("COUSIN")
                .txnId("OTP-TXN-1")
                .build();
    }
}