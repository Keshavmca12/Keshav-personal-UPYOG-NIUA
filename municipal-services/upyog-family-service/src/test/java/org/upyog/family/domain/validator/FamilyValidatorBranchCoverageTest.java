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
import org.upyog.family.persistence.repository.UserClient;
import org.upyog.family.util.FamilyConstants;
import org.upyog.family.web.contract.CitizenProfile;
import org.upyog.family.web.contract.Family;
import org.upyog.family.web.contract.FamilyMember;
import org.upyog.family.web.contract.FamilyRequest;
import org.upyog.family.web.contract.RuralPropertyDetail;
import org.upyog.family.web.contract.UrbanPropertyDetail;
import org.upyog.family.web.contract.UserDocument;
import org.upyog.family.web.contract.UserProperty;
import org.upyog.family.web.contract.UserVehicleDetail;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class FamilyValidatorBranchCoverageTest {

    @Mock private FamilyRepository familyRepository;
    @Mock private FileStoreClient fileStoreClient;
    @Mock private FamilyMasterDataService familyMasterDataService;
    @Mock private UserClient userClient;
    @InjectMocks private FamilyValidator validator;

    private Family family;
    private FamilyRequest request;

    @BeforeEach
    void setUp() {
        FamilyValidator.resetCachedWorkflowEnabled();
        FamilyMember head = FamilyMember.builder()
                .userUuid("hof-uuid")
                .relationshipWithHead("SELF")
                .isHead(true)
                .active(true)
                .build();
        family = Family.builder()
                .tenantId("pg.citya")
                .headUserUuid("hof-uuid")
                .status(FamilyStatus.ACTIVE)
                .members(new ArrayList<>(Collections.singletonList(head)))
                .build();
        request = FamilyRequest.builder()
                .family(family)
                .requestInfo(RequestInfo.builder()
                        .userInfo(User.builder().uuid("hof-uuid").build())
                        .build())
                .build();
        when(familyRepository.findActiveFamilyIdsByMemberUuid(anyString())).thenReturn(Collections.emptyList());
    }

    @Test
    @DisplayName("validateCreate rejects blank member user UUID")
    void validateCreate_BlankMemberUuid() {
        family.getMembers().get(0).setUserUuid("  ");
        assertThrows(CustomException.class, () -> validator.validateCreate(request));
    }

    @Test
    @DisplayName("validateCreate rejects duplicate member UUIDs in payload")
    void validateCreate_DuplicateMemberUuid() {
        FamilyMember duplicate = FamilyMember.builder()
                .userUuid("hof-uuid")
                .relationshipWithHead("SON")
                .isHead(false)
                .active(true)
                .build();
        family.getMembers().add(duplicate);
        CustomException ex = assertThrows(CustomException.class, () -> validator.validateCreate(request));
        assertEquals(FamilyConstants.ERROR_INVALID_REQUEST, ex.getCode());
    }

    @Test
    @DisplayName("validateCreate rejects property with blank locality type")
    void validateCreate_PropertyMissingLocality() {
        family.getMembers().get(0).setProperties(Collections.singletonList(UserProperty.builder().ownershipType("INDIVIDUAL").build()));
        assertThrows(CustomException.class, () -> validator.validateCreate(request));
    }

    @Test
    @DisplayName("validateCreate rejects unsupported locality type value")
    void validateCreate_InvalidLocalityType() {
        UserProperty prop = UserProperty.builder()
                .localityType("SEMI_URBAN")
                .ownershipType("INDIVIDUAL")
                .build();
        family.getMembers().get(0).setProperties(Collections.singletonList(prop));
        assertThrows(CustomException.class, () -> validator.validateCreate(request));
    }

    @Test
    @DisplayName("validateCreate rural property requires gram panchayat and village")
    void validateCreate_RuralMissingVillageFields() {
        UserProperty prop = UserProperty.builder()
                .localityType(FamilyConstants.LOCALITY_TYPE_RURAL)
                .ownershipType("INDIVIDUAL")
                .ruralPropertyDetail(RuralPropertyDetail.builder().gramPanchayat("GP-1").build())
                .build();
        family.getMembers().get(0).setProperties(Collections.singletonList(prop));
        assertThrows(CustomException.class, () -> validator.validateCreate(request));
    }

    @Test
    @DisplayName("validateCreate urban property requires UPYOG property id")
    void validateCreate_UrbanMissingPropertyId() {
        UserProperty prop = UserProperty.builder()
                .localityType(FamilyConstants.LOCALITY_TYPE_URBAN)
                .ownershipType("INDIVIDUAL")
                .consentToken("TOK")
                .urbanPropertyDetail(UrbanPropertyDetail.builder().urbanAddress("Addr").build())
                .build();
        family.getMembers().get(0).setProperties(Collections.singletonList(prop));
        assertThrows(CustomException.class, () -> validator.validateCreate(request));
    }

    @Test
    @DisplayName("validateCreate validates citizen caste when supplied")
    void validateCreate_CitizenCasteValidated() {
        family.getMembers().get(0).setCitizenDetails(CitizenProfile.builder().caste("GENERAL").build());
        assertDoesNotThrow(() -> validator.validateCreate(request));
        verify(familyMasterDataService).validateCategory(any(), eq("pg.citya"), eq("GENERAL"));
    }

    @Test
    @DisplayName("validateCreate validates citizen document filestore")
    void validateCreate_CitizenDocumentMissingInFilestore() {
        when(fileStoreClient.validateFileExists(anyString(), eq("fs-missing"))).thenReturn(false);
        family.getMembers().get(0).setCitizenDetails(CitizenProfile.builder()
                .documents(Collections.singletonList(UserDocument.builder().filestoreId("fs-missing").build()))
                .build());
        assertThrows(CustomException.class, () -> validator.validateCreate(request));
    }

    @Test
    @DisplayName("validateCreate validates property attachment document in filestore")
    void validateCreate_PropertyDocumentMissingInFilestore() {
        when(userClient.validatePropertyConsentToken(anyString(), anyString(), any())).thenReturn(true);
        when(fileStoreClient.validateFileExists(anyString(), eq("fs-prop-doc"))).thenReturn(false);
        UserProperty prop = UserProperty.builder()
                .localityType(FamilyConstants.LOCALITY_TYPE_URBAN)
                .ownershipType("INDIVIDUAL")
                .consentToken("PROP-OK")
                .document(UserDocument.builder().filestoreId("fs-prop-doc").build())
                .urbanPropertyDetail(UrbanPropertyDetail.builder()
                        .upyogPropertyId("PT-9001")
                        .consentToken("PROP-OK")
                        .build())
                .build();
        family.getMembers().get(0).setProperties(Collections.singletonList(prop));
        family.setFamilyAddressPropertyId("PT-9001");
        assertThrows(CustomException.class, () -> validator.validateCreate(request));
    }

    @Test
    @DisplayName("validateCreate rejects vehicle without registration number")
    void validateCreate_VehicleMissingNumber() {
        family.getMembers().get(0).setVehicles(Collections.singletonList(UserVehicleDetail.builder().vehicleType("2_WHEELER").build()));
        assertThrows(CustomException.class, () -> validator.validateCreate(request));
    }

    @Test
    @DisplayName("validateCreate treats minor by DOB as verification exempt when policy allows")
    void validateCreate_MinorByDob_ExemptVerification() {
        long seventeenYearsAgo = System.currentTimeMillis() - (17L * 365L * 24L * 60L * 60L * 1000L);
        FamilyMember child = FamilyMember.builder()
                .userUuid("child-uuid")
                .relationshipWithHead("SON")
                .isHead(false)
                .active(true)
                .dob(seventeenYearsAgo)
                .build();
        family.getMembers().add(child);
        assertDoesNotThrow(() -> validator.validateCreate(request));
    }

    @Test
    @DisplayName("validateUpdate rejects when another active family already holds member")
    void validateUpdate_MemberActiveElsewhere() {
        Family existing = Family.builder()
                .familyId("FAM-EXIST")
                .tenantId("pg.citya")
                .status(FamilyStatus.ACTIVE)
                .headUserUuid("hof-uuid")
                .members(new ArrayList<>(Collections.singletonList(
                        FamilyMember.builder().userUuid("hof-uuid").isHead(true).active(true).relationshipWithHead("SELF").build())))
                .build();
        FamilyMember outsider = FamilyMember.builder()
                .userUuid("other-uuid")
                .relationshipWithHead("BROTHER")
                .isHead(false)
                .active(true)
                .build();
        family.getMembers().add(outsider);
        when(familyRepository.findActiveFamilyIdsByMemberUuid("other-uuid")).thenReturn(Collections.singletonList("FAM-OTHER"));

        FamilyRequest update = FamilyRequest.builder()
                .family(family)
                .requestInfo(request.getRequestInfo())
                .build();
        assertThrows(CustomException.class, () -> validator.validateUpdate(update, existing));
    }

    @Test
    @DisplayName("validateUpdate rejects when head count is not exactly one")
    void validateUpdate_InvalidHeadCount() {
        Family existing = Family.builder()
                .familyId("FAM-EXIST")
                .tenantId("pg.citya")
                .status(FamilyStatus.ACTIVE)
                .headUserUuid("hof-uuid")
                .members(new ArrayList<>(family.getMembers()))
                .build();
        family.getMembers().add(FamilyMember.builder()
                .userUuid("second-head")
                .relationshipWithHead("SPOUSE")
                .isHead(true)
                .active(true)
                .build());
        FamilyRequest update = FamilyRequest.builder().family(family).requestInfo(request.getRequestInfo()).build();
        assertThrows(CustomException.class, () -> validator.validateUpdate(update, existing));
    }

    @Test
    @DisplayName("validateCreate accepts valid rural property and links residence by survey number")
    void validateCreate_RuralProperty_Success() {
        UserProperty rural = UserProperty.builder()
                .localityType(FamilyConstants.LOCALITY_TYPE_RURAL)
                .ownershipType("INDIVIDUAL")
                .ruralPropertyDetail(RuralPropertyDetail.builder()
                        .gramPanchayat("GP-1")
                        .villageName("Village")
                        .surveyNumber("SURV-88")
                        .propertyType("AGRICULTURAL")
                        .propertyUsage("FARMING")
                        .build())
                .build();
        family.getMembers().get(0).setProperties(Collections.singletonList(rural));
        family.setFamilyAddressPropertyId("SURV-88");
        assertDoesNotThrow(() -> validator.validateCreate(request));
    }

    @Test
    @DisplayName("validateCreate rejects null request body")
    void validateCreate_NullRequest() {
        assertThrows(CustomException.class, () -> validator.validateCreate(null));
    }

    @Test
    @DisplayName("validateUpdate validates family category when present")
    void validateUpdate_ValidatesFamilyCategory() {
        Family existing = Family.builder()
                .familyId("FAM-EXIST")
                .tenantId("pg.citya")
                .status(FamilyStatus.ACTIVE)
                .headUserUuid("hof-uuid")
                .members(new ArrayList<>(family.getMembers()))
                .build();
        family.setCategory("SC");
        FamilyRequest update = FamilyRequest.builder().family(family).requestInfo(request.getRequestInfo()).build();
        assertDoesNotThrow(() -> validator.validateUpdate(update, existing));
        verify(familyMasterDataService).validateCategory(any(), eq("pg.citya"), eq("SC"));
    }
}