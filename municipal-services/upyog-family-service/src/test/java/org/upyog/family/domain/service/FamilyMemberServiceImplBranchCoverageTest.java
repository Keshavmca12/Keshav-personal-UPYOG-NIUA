package org.upyog.family.domain.service;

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
import org.upyog.family.config.FamilyConfiguration;
import org.upyog.family.domain.model.ExitReason;
import org.upyog.family.domain.model.FamilyStatus;
import org.upyog.family.domain.model.MemberStatus;
import org.upyog.family.domain.service.asset.FamilyMemberAssetService;
import org.upyog.family.domain.validator.AddMemberValidator;
import org.upyog.family.domain.validator.JoinFamilyValidator;
import org.upyog.family.domain.validator.LeaveFamilyValidator;
import org.upyog.family.persistence.repository.FamilyRepository;
import org.upyog.family.persistence.repository.IdGenRepository;
import org.upyog.family.persistence.repository.UserClient;
import org.upyog.family.util.FamilyConstants;
import org.upyog.family.util.KafkaProducer;
import org.upyog.family.web.contract.AddMemberRequest;
import org.upyog.family.web.contract.AuditDetails;
import org.upyog.family.web.contract.CitizenProfile;
import org.upyog.family.web.contract.Family;
import org.upyog.family.web.contract.FamilyMember;
import org.upyog.family.web.contract.JoinFamilyRequest;
import org.upyog.family.web.contract.LeaveFamilyRequest;
import org.upyog.family.web.contract.UserIncomeDetail;
import org.upyog.family.web.contract.UserVehicleDetail;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class FamilyMemberServiceImplBranchCoverageTest {

    @Mock private FamilyRepository familyRepository;
    @Mock private AddMemberValidator addMemberValidator;
    @Mock private JoinFamilyValidator joinFamilyValidator;
    @Mock private LeaveFamilyValidator leaveFamilyValidator;
    @Mock private UserClient userClient;
    @Mock private KafkaProducer kafkaProducer;
    @Mock private FamilyConfiguration configuration;
    @Mock private IdGenRepository idGenRepository;
    @Mock private FamilyMemberAssetService memberAssetService;

    private FamilyMemberServiceImpl service;
    private Family activeFamily;

    @BeforeEach
    void setUp() {
        service = new FamilyMemberServiceImpl(
                familyRepository, addMemberValidator, joinFamilyValidator, leaveFamilyValidator,
                userClient, kafkaProducer, configuration, idGenRepository, memberAssetService);
        when(configuration.getUpdateFamilyTopic()).thenReturn("update-ug-family");

        FamilyMember head = FamilyMember.builder()
                .userUuid("head-uuid")
                .isHead(true)
                .active(true)
                .status(MemberStatus.ACTIVE)
                .build();
        activeFamily = Family.builder()
                .familyId("FAM-1")
                .tenantId("pg.citya")
                .status(FamilyStatus.ACTIVE)
                .headUserUuid("head-uuid")
                .members(new ArrayList<>(Collections.singletonList(head)))
                .auditDetails(AuditDetails.builder().createdBy("sys").createdTime(1L).build())
                .build();
    }

    @Test
    @DisplayName("addMember links existing citizen found by mobile and persists assets")
    void addMember_ExistingMobileProfile_PersistsAssets() {
        when(familyRepository.findByFamilyIdAndTenantId("FAM-1", "pg.citya")).thenReturn(Optional.of(activeFamily));
        when(userClient.searchUsersByMobile(eq("9876511111"), any(), any()))
                .thenReturn(Collections.singletonList(CitizenProfile.builder().uuid("found-uuid").build()));
        when(familyRepository.findActiveFamilyIdsByMemberUuid("found-uuid")).thenReturn(Collections.emptyList());
        when(userClient.searchUsersByUuids(anyList(), any())).thenReturn(Map.of());
        when(idGenRepository.generateMemberId(any(), any())).thenReturn("MEM-GEN-1");

        FamilyMember draft = FamilyMember.builder().mobileNumber("9876511111").relationshipWithHead("SON").build();
        AddMemberRequest request = AddMemberRequest.builder()
                .requestInfo(RequestInfo.builder().userInfo(User.builder().uuid("head-uuid").build()).build())
                .familyId("FAM-1")
                .tenantId("pg.citya")
                .member(draft)
                .consentToken("token-1")
                .build();
        draft.setIncomes(Collections.singletonList(UserIncomeDetail.builder()
                .annualIncome(BigDecimal.TEN).sourceOfIncome("OTHER").build()));

        Family result = service.addMember(request);
        assertEquals(2, result.getMembers().size());
        assertEquals("found-uuid", result.getMembers().get(1).getUserUuid());
        verify(memberAssetService).persistMemberAssets(anyList(), eq("pg.citya"), any());
    }

    @Test
    @DisplayName("addMember rejects when mobile resolves to citizen already active in same family")
    void addMember_DuplicateActiveMember_Throws() {
        FamilyMember duplicate = FamilyMember.builder().userUuid("dup-uuid").active(true).build();
        activeFamily.getMembers().add(duplicate);
        when(familyRepository.findByFamilyIdAndTenantId("FAM-1", "pg.citya")).thenReturn(Optional.of(activeFamily));
        when(userClient.searchUsersByMobile(any(), any(), any()))
                .thenReturn(Collections.singletonList(CitizenProfile.builder().uuid("dup-uuid").build()));

        AddMemberRequest request = AddMemberRequest.builder()
                .requestInfo(new RequestInfo())
                .familyId("FAM-1")
                .tenantId("pg.citya")
                .member(FamilyMember.builder().mobileNumber("9876522222").relationshipWithHead("SON").build())
                .consentToken("t")
                .build();

        assertThrows(CustomException.class, () -> service.addMember(request));
    }

    @Test
    @DisplayName("addMember throws when remote profile creation returns null uuid")
    void addMember_CreateProfileFails_Throws() {
        when(familyRepository.findByFamilyIdAndTenantId("FAM-1", "pg.citya")).thenReturn(Optional.of(activeFamily));
        when(userClient.searchUsersByMobile(any(), any(), any())).thenReturn(Collections.emptyList());
        when(userClient.createCitizenProfile(any(), any())).thenReturn(CitizenProfile.builder().build());

        AddMemberRequest request = AddMemberRequest.builder()
                .requestInfo(new RequestInfo())
                .familyId("FAM-1")
                .tenantId("pg.citya")
                .member(FamilyMember.builder().mobileNumber("9876533333").name("X").relationshipWithHead("SON").build())
                .consentToken("t")
                .build();

        assertThrows(CustomException.class, () -> service.addMember(request));
    }

    @Test
    @DisplayName("joinFamily with nested member payload uses buildJoinedMember branches")
    void joinFamily_WithMemberPayload_UsesNestedDemographics() {
        when(familyRepository.findByFamilyIdAndTenantId("FAM-1", "pg.citya")).thenReturn(Optional.of(activeFamily));
        when(userClient.searchUsersByUuids(anyList(), any())).thenReturn(Map.of());

        FamilyMember nested = FamilyMember.builder()
                .name("Nested Name")
                .mobileNumber("9876540000")
                .gender("FEMALE")
                .build();

        JoinFamilyRequest request = JoinFamilyRequest.builder()
                .requestInfo(new RequestInfo())
                .familyId("FAM-1")
                .tenantId("pg.citya")
                .applicantUserUuid("joiner-uuid")
                .relationshipWithHead("DAUGHTER")
                .txnId("TXN-1")
                .member(nested)
                .citizenDetails(CitizenProfile.builder().caste("SC").build())
                .vehicles(Collections.singletonList(UserVehicleDetail.builder().vehicleNumber("KA-01-XX-1").build()))
                .build();

        Family result = service.joinFamily(request);
        FamilyMember joined = result.getMembers().get(1);
        assertEquals("joiner-uuid", joined.getUserUuid());
        assertEquals(MemberStatus.JOINED, joined.getStatus());
        verify(memberAssetService).persistMemberAssets(anyList(), eq("pg.citya"), any());
    }

    @Test
    @DisplayName("leaveFamily sets explicit exitDate when provided")
    void leaveFamily_CustomExitDate_Applied() {
        activeFamily.getMembers().add(FamilyMember.builder()
                .userUuid("leaver-uuid")
                .active(true)
                .isHead(false)
                .build());
        when(familyRepository.findByFamilyIdAndTenantId("FAM-1", "pg.citya")).thenReturn(Optional.of(activeFamily));
        when(userClient.searchUsersByUuids(anyList(), any())).thenReturn(Map.of());

        long exitDate = 1_700_000_000_000L;
        LeaveFamilyRequest request = LeaveFamilyRequest.builder()
                .requestInfo(new RequestInfo())
                .familyId("FAM-1")
                .tenantId("pg.citya")
                .memberUserUuid("leaver-uuid")
                .exitReason(ExitReason.RELOCATION)
                .exitDate(exitDate)
                .build();

        Family result = service.leaveFamily(request);
        FamilyMember left = result.getMembers().stream()
                .filter(m -> "leaver-uuid".equals(m.getUserUuid()))
                .findFirst().orElseThrow();
        assertEquals(exitDate, left.getExitDate());
        assertNotNull(left.getEffectiveTo());
    }

    @Test
    @DisplayName("addMember provisions new citizen when mobile not found and persists assets")
    void addMember_CreateNewProfile_Success() {
        when(familyRepository.findByFamilyIdAndTenantId("FAM-1", "pg.citya")).thenReturn(Optional.of(activeFamily));
        when(userClient.searchUsersByMobile(any(), any(), any())).thenReturn(Collections.emptyList());
        when(userClient.createCitizenProfile(any(), any())).thenReturn(CitizenProfile.builder()
                .uuid("created-uuid")
                .mobileNumber("9876543210")
                .build());
        when(familyRepository.findActiveFamilyIdsByMemberUuid("created-uuid")).thenReturn(Collections.emptyList());
        when(idGenRepository.generateMemberId(any(), any())).thenReturn("MEM-NEW");

        AddMemberRequest request = AddMemberRequest.builder()
                .requestInfo(RequestInfo.builder().userInfo(User.builder().uuid("head-uuid").build()).build())
                .familyId("FAM-1")
                .tenantId("pg.citya")
                .member(FamilyMember.builder()
                        .mobileNumber("9876543210")
                        .name("New Member")
                        .relationshipWithHead("SON")
                        .properties(Collections.singletonList(org.upyog.family.web.contract.UserProperty.builder()
                                .localityType(FamilyConstants.LOCALITY_TYPE_RURAL)
                                .ownershipType("INDIVIDUAL")
                                .ruralPropertyDetail(org.upyog.family.web.contract.RuralPropertyDetail.builder()
                                        .gramPanchayat("GP")
                                        .villageName("V")
                                        .build())
                                .build()))
                        .build())
                .consentToken("consent-hash")
                .build();

        Family result = service.addMember(request);
        assertEquals(2, result.getMembers().size());
        verify(memberAssetService).persistMemberAssets(anyList(), eq("pg.citya"), any());
    }

    @Test
    @DisplayName("addMember merges citizenDetails into member before provisioning")
    void addMember_MergesCitizenDetails() {
        when(familyRepository.findByFamilyIdAndTenantId("FAM-1", "pg.citya")).thenReturn(Optional.of(activeFamily));
        when(userClient.searchUsersByUuids(anyList(), any())).thenReturn(Map.of());
        when(idGenRepository.generateMemberId(any(), any())).thenReturn("MEM-CD");

        FamilyMember draft = FamilyMember.builder()
                .userUuid("known-uuid")
                .relationshipWithHead("DAUGHTER")
                .citizenDetails(CitizenProfile.builder().name("From Profile").gender("FEMALE").dob(1000L).build())
                .build();

        AddMemberRequest request = AddMemberRequest.builder()
                .requestInfo(new RequestInfo())
                .familyId("FAM-1")
                .tenantId("pg.citya")
                .member(draft)
                .consentToken("t")
                .build();

        Family result = service.addMember(request);
        FamilyMember added = result.getMembers().get(1);
        assertEquals("From Profile", added.getName());
        assertEquals("FEMALE", added.getGender());
        assertEquals(1000L, added.getDob());
    }

    @Test
    @DisplayName("getFamilyByIdAndTenant throws when family missing")
    void addMember_FamilyNotFound_Throws() {
        when(familyRepository.findByFamilyIdAndTenantId("MISSING", "pg.citya")).thenReturn(Optional.empty());
        AddMemberRequest request = AddMemberRequest.builder()
                .familyId("MISSING")
                .tenantId("pg.citya")
                .member(FamilyMember.builder().userUuid("u").build())
                .build();
        assertThrows(CustomException.class, () -> service.addMember(request));
    }
}