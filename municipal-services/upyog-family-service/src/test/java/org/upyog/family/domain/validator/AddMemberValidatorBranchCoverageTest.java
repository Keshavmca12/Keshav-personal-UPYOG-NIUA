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
import org.upyog.family.web.contract.AddMemberRequest;
import org.upyog.family.web.contract.CitizenProfile;
import org.upyog.family.web.contract.Family;
import org.upyog.family.web.contract.FamilyMember;
import org.upyog.family.web.contract.RuralPropertyDetail;
import org.upyog.family.web.contract.UrbanPropertyDetail;
import org.upyog.family.web.contract.UserIncomeDetail;
import org.upyog.family.web.contract.UserProperty;
import org.upyog.family.web.contract.UserVehicleDetail;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AddMemberValidatorBranchCoverageTest {

    @Mock private FamilyRepository familyRepository;
    @Mock private FamilyMasterDataService masterDataService;
    @Mock private RequesterDxClient requesterDxClient;
    @Mock private UserClient userClient;
    @Mock private FileStoreClient fileStoreClient;
    @InjectMocks private AddMemberValidator validator;

    private Family activeFamily;
    private RequestInfo hofRequest;

    @BeforeEach
    void setUp() {
        hofRequest = RequestInfo.builder().userInfo(User.builder().uuid("hof-uuid").build()).build();
        activeFamily = Family.builder()
                .familyId("FAM-1")
                .tenantId("pg.citya")
                .status(FamilyStatus.ACTIVE)
                .headUserUuid("hof-uuid")
                .members(new ArrayList<>(Collections.singletonList(
                        FamilyMember.builder().userUuid("hof-uuid").isHead(true).active(true).build())))
                .build();
    }

    @Test
    @DisplayName("validate rejects non-HoF caller")
    void validate_UnauthorizedCaller() {
        AddMemberRequest request = AddMemberRequest.builder()
                .requestInfo(RequestInfo.builder().userInfo(User.builder().uuid("other-uuid").build()).build())
                .familyId("FAM-1")
                .tenantId("pg.citya")
                .member(FamilyMember.builder().userUuid("new-uuid").relationshipWithHead("SON").build())
                .consentToken("token")
                .build();
        assertThrows(CustomException.class, () -> validator.validate(request, activeFamily));
    }

    @Test
    @DisplayName("validate rejects member declared as head during add")
    void validate_CannotAddAsHead() {
        when(familyRepository.findActiveFamilyIdsByMemberUuid(any())).thenReturn(Collections.emptyList());
        when(requesterDxClient.verifyConsentToken(any(), any(), any(), any(), any())).thenReturn(true);

        AddMemberRequest request = AddMemberRequest.builder()
                .requestInfo(hofRequest)
                .familyId("FAM-1")
                .tenantId("pg.citya")
                .member(FamilyMember.builder().userUuid("new-uuid").relationshipWithHead("SON").isHead(true).build())
                .consentToken("token")
                .build();
        CustomException ex = assertThrows(CustomException.class, () -> validator.validate(request, activeFamily));
        assertEquals(FamilyConstants.ERROR_INVALID_HOF_ASSIGNMENT, ex.getCode());
    }

    @Test
    @DisplayName("validate rejects adult without consent token")
    void validate_AdultMissingConsent() {
        when(familyRepository.findActiveFamilyIdsByMemberUuid(any())).thenReturn(Collections.emptyList());

        AddMemberRequest request = AddMemberRequest.builder()
                .requestInfo(hofRequest)
                .familyId("FAM-1")
                .tenantId("pg.citya")
                .member(FamilyMember.builder().userUuid("adult-uuid").relationshipWithHead("BROTHER").build())
                .build();
        assertThrows(CustomException.class, () -> validator.validate(request, activeFamily));
    }

    @Test
    @DisplayName("validate rejects missing relationship with head")
    void validate_MissingRelationship() {
        when(familyRepository.findActiveFamilyIdsByMemberUuid(any())).thenReturn(Collections.emptyList());

        AddMemberRequest request = AddMemberRequest.builder()
                .requestInfo(hofRequest)
                .familyId("FAM-1")
                .tenantId("pg.citya")
                .member(FamilyMember.builder().userUuid("adult-uuid").build())
                .consentToken("token")
                .build();
        assertThrows(CustomException.class, () -> validator.validate(request, activeFamily));
    }

    @Test
    @DisplayName("validate rejects rural property without gram panchayat")
    void validate_RuralPropertyMissingGp() {
        when(familyRepository.findActiveFamilyIdsByMemberUuid(any())).thenReturn(Collections.emptyList());
        when(requesterDxClient.verifyConsentToken(any(), any(), any(), any(), any())).thenReturn(true);

        UserProperty rural = UserProperty.builder()
                .localityType(FamilyConstants.LOCALITY_TYPE_RURAL)
                .ownershipType("INDIVIDUAL")
                .ruralPropertyDetail(RuralPropertyDetail.builder().villageName("V1").build())
                .build();

        AddMemberRequest request = AddMemberRequest.builder()
                .requestInfo(hofRequest)
                .familyId("FAM-1")
                .tenantId("pg.citya")
                .member(FamilyMember.builder()
                        .userUuid("m-uuid")
                        .relationshipWithHead("SON")
                        .properties(Collections.singletonList(rural))
                        .build())
                .consentToken("token")
                .build();
        assertThrows(CustomException.class, () -> validator.validate(request, activeFamily));
    }

    @Test
    @DisplayName("validate rejects urban property without upyog property id")
    void validate_UrbanMissingPropertyId() {
        when(familyRepository.findActiveFamilyIdsByMemberUuid(any())).thenReturn(Collections.emptyList());
        when(requesterDxClient.verifyConsentToken(any(), any(), any(), any(), any())).thenReturn(true);

        UserProperty urban = UserProperty.builder()
                .localityType(FamilyConstants.LOCALITY_TYPE_URBAN)
                .ownershipType("INDIVIDUAL")
                .urbanPropertyDetail(UrbanPropertyDetail.builder().build())
                .build();

        AddMemberRequest request = AddMemberRequest.builder()
                .requestInfo(hofRequest)
                .familyId("FAM-1")
                .tenantId("pg.citya")
                .member(FamilyMember.builder()
                        .userUuid("m-uuid")
                        .relationshipWithHead("SON")
                        .properties(Collections.singletonList(urban))
                        .build())
                .consentToken("token")
                .build();
        assertThrows(CustomException.class, () -> validator.validate(request, activeFamily));
    }

    @Test
    @DisplayName("validate binds demographics from citizenDetails onto member")
    void validate_EnrichesMemberFromCitizenDetails() {
        when(familyRepository.findActiveFamilyIdsByMemberUuid("m-uuid")).thenReturn(Collections.emptyList());
        when(requesterDxClient.verifyConsentToken(any(), eq("m-uuid"), any(), any(), any())).thenReturn(true);

        CitizenProfile profile = CitizenProfile.builder()
                .name("Citizen Name")
                .mobileNumber("9876501234")
                .gender("MALE")
                .build();

        AddMemberRequest request = AddMemberRequest.builder()
                .requestInfo(hofRequest)
                .familyId("FAM-1")
                .tenantId("pg.citya")
                .member(FamilyMember.builder().userUuid("m-uuid").relationshipWithHead("SON").citizenDetails(profile).build())
                .consentToken("token")
                .build();

        assertDoesNotThrow(() -> validator.validate(request, activeFamily));
        assertEquals("Citizen Name", request.getMember().getName());
        assertEquals("9876501234", request.getMember().getMobileNumber());
    }

    @Test
    @DisplayName("validate rejects duplicate active member in same family")
    void validate_DuplicateInSameFamily() {
        activeFamily.getMembers().add(FamilyMember.builder().userUuid("dup-uuid").active(true).build());

        AddMemberRequest request = AddMemberRequest.builder()
                .requestInfo(hofRequest)
                .familyId("FAM-1")
                .tenantId("pg.citya")
                .member(FamilyMember.builder().userUuid("dup-uuid").relationshipWithHead("SON").build())
                .consentToken("token")
                .build();
        assertThrows(CustomException.class, () -> validator.validate(request, activeFamily));
    }

    @Test
    @DisplayName("validate merges root-level vehicles onto member")
    void validate_RootLevelVehiclesMerged() {
        when(familyRepository.findActiveFamilyIdsByMemberUuid("m-uuid")).thenReturn(Collections.emptyList());
        when(requesterDxClient.verifyConsentToken(any(), any(), any(), any(), any())).thenReturn(true);

        AddMemberRequest request = AddMemberRequest.builder()
                .requestInfo(hofRequest)
                .familyId("FAM-1")
                .tenantId("pg.citya")
                .userUuid("m-uuid")
                .relationshipWithHead("SON")
                .consentToken("token")
                .vehicles(Collections.singletonList(UserVehicleDetail.builder().vehicleNumber("KA01AB1111").build()))
                .incomes(Collections.singletonList(UserIncomeDetail.builder().annualIncome(BigDecimal.TEN).sourceOfIncome("OTHER").build()))
                .build();

        assertDoesNotThrow(() -> validator.validate(request, activeFamily));
        assertEquals(1, request.getMember().getVehicles().size());
        assertEquals(1, request.getMember().getIncomes().size());
    }
}