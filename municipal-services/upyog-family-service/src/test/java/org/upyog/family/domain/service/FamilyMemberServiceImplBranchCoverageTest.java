package org.upyog.family.domain.service;

import org.egov.common.contract.request.RequestInfo;
import org.egov.common.contract.request.User;
import org.egov.tracer.model.CustomException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.test.util.ReflectionTestUtils;
import org.upyog.family.config.FamilyConfiguration;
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
import org.upyog.family.web.contract.UserProperty;
import org.upyog.family.web.contract.UserVehicleDetail;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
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

    private FamilyMemberServiceImpl memberService;
    private Family activeFamily;
    private RequestInfo requestInfo;

    @BeforeEach
    void setUp() {
        memberService = new FamilyMemberServiceImpl(
                familyRepository, addMemberValidator, joinFamilyValidator, leaveFamilyValidator,
                userClient, kafkaProducer, configuration, idGenRepository, memberAssetService);
        requestInfo = RequestInfo.builder().userInfo(User.builder().uuid("head-uuid-1").build()).build();
        activeFamily = Family.builder()
                .familyId("FAM-1")
                .tenantId("pg.citya")
                .status(FamilyStatus.ACTIVE)
                .headUserUuid("head-uuid-1")
                .members(new ArrayList<>(List.of(FamilyMember.builder()
                        .userUuid("head-uuid-1").isHead(true).active(true).build())))
                .auditDetails(AuditDetails.builder().createdBy("system").createdTime(1L).lastModifiedTime(1L).build())
                .build();
        lenient().when(configuration.getUpdateFamilyTopic()).thenReturn("update-ug-family");
        lenient().when(familyRepository.findByFamilyIdAndTenantId(anyString(), anyString()))
                .thenReturn(Optional.of(activeFamily));
        lenient().when(userClient.searchUsersByUuids(anyList(), any())).thenReturn(Collections.emptyMap());
    }

    @Test
    void hasDeclaredAssets_andMaskOrHashConsentToken_privateBranches() {
        assertFalse(bool(ReflectionTestUtils.invokeMethod(memberService, "hasDeclaredAssets", new Object[]{null})));
        FamilyMember empty = FamilyMember.builder().build();
        assertFalse(bool(ReflectionTestUtils.invokeMethod(memberService, "hasDeclaredAssets", empty)));
        FamilyMember docs = FamilyMember.builder()
                .citizenDetails(CitizenProfile.builder().caste("OBC").build()).build();
        assertTrue(bool(ReflectionTestUtils.invokeMethod(memberService, "hasDeclaredAssets", docs)));
        FamilyMember incomes = FamilyMember.builder()
                .incomes(List.of(UserIncomeDetail.builder().sourceOfIncome("X").build())).build();
        assertTrue(bool(ReflectionTestUtils.invokeMethod(memberService, "hasDeclaredAssets", incomes)));

        assertNull(ReflectionTestUtils.invokeMethod(memberService, "maskOrHashConsentToken", ""));
        assertEquals("REF-123", ReflectionTestUtils.invokeMethod(memberService, "maskOrHashConsentToken", "REF-123"));
        String hashed = ReflectionTestUtils.invokeMethod(memberService, "maskOrHashConsentToken", "1234");
        assertTrue(hashed.startsWith("CONSENT-REF-"));
    }

    @Test
    void mergeRequestedMemberAssets_andBuildProfileForCreate() {
        AddMemberRequest req = AddMemberRequest.builder()
                .citizenDetails(CitizenProfile.builder().name("N").build())
                .properties(List.of(UserProperty.builder().localityType("RURAL").build()))
                .incomes(List.of(UserIncomeDetail.builder().sourceOfIncome("S").build()))
                .vehicles(List.of(UserVehicleDetail.builder().vehicleNumber("DL01").build()))
                .build();
        FamilyMember member = FamilyMember.builder().mobileNumber("9999999999").name("M").build();
        ReflectionTestUtils.invokeMethod(memberService, "mergeRequestedMemberAssets", member, req);
        assertNotNull(member.getCitizenDetails());
        assertEquals(1, member.getProperties().size());

        CitizenProfile built = ReflectionTestUtils.invokeMethod(memberService, "buildProfileForCreate", member, "pg.citya");
        assertEquals("pg.citya", built.getTenantId());
        assertEquals("9999999999", built.getMobileNumber());
    }

    @Test
    void generateMemberIdOrDefault_idGenAndFallback() {
        when(idGenRepository.generateMemberId(any(), anyString())).thenReturn("MEM-FMT");
        assertEquals("MEM-FMT", ReflectionTestUtils.invokeMethod(memberService, "generateMemberIdOrDefault", requestInfo, "pg.citya"));
        when(idGenRepository.generateMemberId(any(), anyString())).thenThrow(new RuntimeException("down"));
        String fallback = ReflectionTestUtils.invokeMethod(memberService, "generateMemberIdOrDefault", requestInfo, "pg.citya");
        assertNotNull(fallback);
    }

    @Test
    void addMember_persistsAssetsWhenServicePresent() {
        FamilyMember newMember = FamilyMember.builder()
                .userUuid("member-2")
                .incomes(List.of(UserIncomeDetail.builder().sourceOfIncome("SALARIED").build()))
                .build();
        AddMemberRequest request = AddMemberRequest.builder()
                .requestInfo(requestInfo)
                .familyId("FAM-1")
                .tenantId("pg.citya")
                .member(newMember)
                .consentToken("VERIFIED-LONG-TOKEN-12345")
                .build();

        Family result = memberService.addMember(request);
        assertEquals(2, result.getMembers().size());
        verify(memberAssetService).persistMemberAssets(anyList(), eq("pg.citya"), eq(requestInfo));
        verify(kafkaProducer).push(eq("update-ug-family"), any());
    }

    @Test
    void addMember_createsRemoteProfileWhenMobileOnly() {
        FamilyMember newMember = FamilyMember.builder().mobileNumber("9876543210").name("New").build();
        AddMemberRequest request = AddMemberRequest.builder()
                .requestInfo(requestInfo)
                .familyId("FAM-1")
                .tenantId("pg.citya")
                .member(newMember)
                .build();
        when(userClient.searchUsersByMobile(eq("9876543210"), anyString(), any())).thenReturn(Collections.emptyList());
        when(userClient.createCitizenProfile(any(), any())).thenReturn(CitizenProfile.builder().uuid("new-uuid").build());
        when(familyRepository.findActiveFamilyIdsByMemberUuid("new-uuid")).thenReturn(Collections.emptyList());

        Family result = memberService.addMember(request);
        assertTrue(result.getMembers().stream().anyMatch(m -> "new-uuid".equals(m.getUserUuid())));
        verify(userClient).createCitizenProfile(any(), eq(requestInfo));
    }

    @Test
    void joinFamily_withDeclaredAssets() {
        JoinFamilyRequest request = JoinFamilyRequest.builder()
                .requestInfo(requestInfo)
                .familyId("FAM-1")
                .tenantId("pg.citya")
                .applicantUserUuid("applicant-1")
                .relationshipWithHead("SON")
                .txnId("TXN-12345678901234567890")
                .citizenDetails(CitizenProfile.builder().name("A").mobileNumber("9876500000").build())
                .properties(List.of(UserProperty.builder().localityType("URBAN").build()))
                .build();

        Family result = memberService.joinFamily(request);
        assertTrue(result.getMembers().stream().anyMatch(m -> "applicant-1".equals(m.getUserUuid())));
        verify(memberAssetService).persistMemberAssets(anyList(), eq("pg.citya"), eq(requestInfo));
    }

    @Test
    void leaveFamily_setsExitFields() {
        activeFamily.getMembers().add(FamilyMember.builder().userUuid("leaver").active(true).build());
        LeaveFamilyRequest request = LeaveFamilyRequest.builder()
                .requestInfo(requestInfo)
                .familyId("FAM-1")
                .tenantId("pg.citya")
                .memberUserUuid("leaver")
                .build();

        Family result = memberService.leaveFamily(request);
        FamilyMember leaver = result.getMembers().stream().filter(m -> "leaver".equals(m.getUserUuid())).findFirst().orElseThrow();
        assertFalse(leaver.getActive());
        assertEquals(MemberStatus.EXITED, leaver.getStatus());
    }

    @Test
    void enrichCitizenDemographics_withAssetEnrichment() {
        activeFamily.getMembers().get(0).setUserUuid("head-uuid-1");
        Map<String, CitizenProfile> profiles = new HashMap<>();
        profiles.put("head-uuid-1", CitizenProfile.builder().uuid("head-uuid-1").name("Head").build());
        when(userClient.searchUsersByUuids(anyList(), any())).thenReturn(profiles);

        ReflectionTestUtils.invokeMethod(memberService, "enrichCitizenDemographics", List.of(activeFamily), requestInfo);
        verify(memberAssetService).enrichFamilyMemberAssets(anyList(), eq(requestInfo));
    }

    @Test
    void getFamilyByIdAndTenant_throwsWhenMissing() {
        when(familyRepository.findByFamilyIdAndTenantId("X", "pg.citya")).thenReturn(Optional.empty());
        assertThrows(CustomException.class, () -> memberService.addMember(AddMemberRequest.builder()
                .familyId("X").tenantId("pg.citya").member(FamilyMember.builder().userUuid("u").build())
                .requestInfo(requestInfo).build()));
    }

  @Test
  void addMember_skipsAssetPersistWhenNoAssets() {
    FamilyMember newMember = FamilyMember.builder().userUuid("plain-member").build();
    AddMemberRequest request = AddMemberRequest.builder()
        .requestInfo(requestInfo)
        .familyId("FAM-1")
        .tenantId("pg.citya")
        .member(newMember)
        .build();
    memberService.addMember(request);
    verify(memberAssetService, never()).persistMemberAssets(anyList(), anyString(), any());
  }

    private static boolean bool(Object result) {
        return Boolean.TRUE.equals(result);
    }
}