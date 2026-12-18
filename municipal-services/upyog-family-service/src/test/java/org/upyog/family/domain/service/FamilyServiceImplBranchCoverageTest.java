package org.upyog.family.domain.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.egov.common.contract.request.RequestInfo;
import org.egov.common.contract.request.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.test.util.ReflectionTestUtils;
import org.upyog.family.config.FamilyConfiguration;
import org.upyog.family.domain.validator.FamilyValidator;
import org.upyog.family.domain.service.asset.FamilyMemberAssetService;
import org.upyog.family.persistence.repository.FamilyRepository;
import org.upyog.family.persistence.repository.IdGenRepository;
import org.upyog.family.persistence.repository.UserClient;
import org.upyog.family.util.FamilyConstants;
import org.upyog.family.util.KafkaProducer;
import org.upyog.family.web.contract.AuditDetails;
import org.upyog.family.web.contract.CitizenProfile;
import org.upyog.family.web.contract.Family;
import org.upyog.family.web.contract.FamilyMember;
import org.upyog.family.web.contract.FamilySearchCriteria;
import org.upyog.family.web.contract.UserIncomeDetail;
import org.upyog.family.web.contract.UserProperty;
import org.upyog.family.web.contract.UserVehicleDetail;
import org.upyog.family.web.contract.Workflow;
import org.upyog.family.web.contract.workflow.State;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class FamilyServiceImplBranchCoverageTest {

    @Mock
    private FamilyRepository familyRepository;
    @Mock
    private FamilyValidator familyValidator;
    @Mock
    private IdGenRepository idGenRepository;
    @Mock
    private UserClient userClient;
    @Mock
    private KafkaProducer kafkaProducer;
    @Mock
    private FamilyConfiguration configuration;
    @Mock
    private WorkflowService workflowService;
    @Mock
    private FamilyMemberAssetService familyMemberAssetService;

    @InjectMocks
    private FamilyServiceImpl familyService;

    @BeforeEach
    void setUp() {
        FamilyServiceImpl.resetCachedWorkflowEnabled();
        lenient().when(configuration.getIsWorkflowEnabled()).thenReturn(false);
    }

    @Test
    void hasDeclaredAssets_coversMemberAndListBranches() {
        @SuppressWarnings("unchecked")
        List<FamilyMember> nullList = null;
        assertFalse(booleanResult(ReflectionTestUtils.invokeMethod(familyService, "hasDeclaredAssets", nullList)));
        assertFalse(booleanResult(ReflectionTestUtils.invokeMethod(familyService, "hasDeclaredAssets", List.of())));
        FamilyMember empty = FamilyMember.builder().build();
        assertFalse(booleanResult(ReflectionTestUtils.invokeMethod(familyService, "hasDeclaredAssets", empty)));
        FamilyMember withProp = FamilyMember.builder()
                .properties(List.of(UserProperty.builder().build()))
                .build();
        assertTrue(booleanResult(ReflectionTestUtils.invokeMethod(familyService, "hasDeclaredAssets", withProp)));
        FamilyMember withCitizen = FamilyMember.builder()
                .citizenDetails(CitizenProfile.builder().caste("OBC").build())
                .build();
        assertTrue(booleanResult(ReflectionTestUtils.invokeMethod(familyService, "hasDeclaredAssets", List.of(withCitizen))));
    }

    @Test
    void isMemberAssetModified_coversAssetComparisons() {
        assertFalse(booleanResult(ReflectionTestUtils.invokeMethod(familyService, "isMemberAssetModified",
                null, FamilyMember.builder().build())));
        assertTrue(booleanResult(ReflectionTestUtils.invokeMethod(familyService, "isMemberAssetModified",
                FamilyMember.builder().userUuid("u").build(), null)));

        FamilyMember existing = FamilyMember.builder().userUuid("u").build();
        FamilyMember addedProps = FamilyMember.builder().userUuid("u")
                .properties(List.of(UserProperty.builder().id("p1").build()))
                .build();
        assertTrue(booleanResult(ReflectionTestUtils.invokeMethod(familyService, "isMemberAssetModified", addedProps, existing)));

        FamilyMember sameProps = FamilyMember.builder().userUuid("u")
                .properties(List.of(UserProperty.builder().id("p1").build()))
                .build();
        FamilyMember samePropsExisting = FamilyMember.builder().userUuid("u")
                .properties(List.of(UserProperty.builder().id("p1").build()))
                .build();
        assertFalse(booleanResult(ReflectionTestUtils.invokeMethod(familyService, "isMemberAssetModified", sameProps, samePropsExisting)));

        FamilyMember vehChange = FamilyMember.builder().userUuid("u")
                .vehicles(List.of(UserVehicleDetail.builder().vehicleNumber("DL01").build()))
                .build();
        assertTrue(booleanResult(ReflectionTestUtils.invokeMethod(familyService, "isMemberAssetModified", vehChange, existing)));

        FamilyMember incomeChange = FamilyMember.builder().userUuid("u")
                .incomes(List.of(UserIncomeDetail.builder().sourceOfIncome("X").build()))
                .build();
        assertTrue(booleanResult(ReflectionTestUtils.invokeMethod(familyService, "isMemberAssetModified", incomeChange, existing)));

        FamilyMember citizenNew = FamilyMember.builder().userUuid("u")
                .citizenDetails(CitizenProfile.builder().emailId("a@b.com").build())
                .build();
        assertTrue(booleanResult(ReflectionTestUtils.invokeMethod(familyService, "isMemberAssetModified", citizenNew, existing)));

        FamilyMember auditNewer = FamilyMember.builder().userUuid("u")
                .auditDetails(AuditDetails.builder().lastModifiedTime(200L).build())
                .build();
        FamilyMember auditOlder = FamilyMember.builder().userUuid("u")
                .auditDetails(AuditDetails.builder().lastModifiedTime(100L).build())
                .build();
        assertTrue(booleanResult(ReflectionTestUtils.invokeMethod(familyService, "isMemberAssetModified", auditNewer, auditOlder)));
    }

    private static boolean booleanResult(Object result) {
        return Boolean.TRUE.equals(result);
    }

    @Test
    void getMembersRequiringAssetSync_filtersCorrectly() {
        FamilyMember noAssets = FamilyMember.builder().userUuid("plain").build();
        FamilyMember newWithAssets = FamilyMember.builder().userUuid("new")
                .incomes(List.of(UserIncomeDetail.builder().sourceOfIncome("S").build()))
                .build();
        FamilyMember existingUser = FamilyMember.builder().userUuid("mod")
                .properties(List.of(UserProperty.builder().id("p2").build()))
                .build();
        FamilyMember existingDb = FamilyMember.builder().userUuid("mod")
                .properties(List.of(UserProperty.builder().id("p1").build()))
                .build();

        List<FamilyMember> incoming = new ArrayList<>();
        incoming.add(null);
        incoming.add(FamilyMember.builder().userUuid("").build());
        incoming.add(noAssets);
        incoming.add(newWithAssets);
        incoming.add(existingUser);

        @SuppressWarnings("unchecked")
        List<FamilyMember> sync = ReflectionTestUtils.invokeMethod(familyService,
                "getMembersRequiringAssetSync", incoming, List.of(existingDb));
        assertEquals(2, sync.size());
    }

    @Test
    void recordAssetSyncStatus_handlesAdditionalDetailsVariants() {
        Family family = Family.builder().familyId("F1").additionalDetails(Map.of("k", "v")).build();
        ReflectionTestUtils.invokeMethod(familyService, "recordAssetSyncStatus", family, "SUCCESS");
        assertNotNull(family.getAdditionalDetails());
        @SuppressWarnings("unchecked")
        Map<String, Object> details = (Map<String, Object>) family.getAdditionalDetails();
        assertEquals("SUCCESS", details.get(FamilyConstants.KEY_MEMBER_ASSET_SYNC_STATUS));

        Family nonMap = Family.builder().familyId("F2").additionalDetails("legacy").build();
        ReflectionTestUtils.invokeMethod(familyService, "recordAssetSyncStatus", nonMap, "FAILED");
        assertNotNull(nonMap.getAdditionalDetails());

        ReflectionTestUtils.invokeMethod(familyService, "recordAssetSyncStatus", (Family) null, "X");
    }

    @Test
    void searchAndStrip_helpers() {
        FamilyMember richMember = FamilyMember.builder().userUuid("u")
                .properties(List.of(UserProperty.builder().build()))
                .build();
        when(familyRepository.search(any(FamilySearchCriteria.class)))
                .thenReturn(List.of(Family.builder().familyId("F").tenantId("pg")
                        .members(List.of(richMember)).build()));

        FamilySearchCriteria detailed = FamilySearchCriteria.builder().tenantId("pg").familyId("F").build();
        List<Family> detailedResults = familyService.searchFamilies(detailed, RequestInfo.builder().build());
        assertEquals(1, detailedResults.size());
        assertNotNull(detailedResults.get(0).getMembers().get(0).getProperties());

        FamilySearchCriteria basic = FamilySearchCriteria.builder().tenantId("pg").build();
        List<Family> basicResults = familyService.searchFamilies(basic, RequestInfo.builder().build());
        assertTrue(basicResults.get(0).getMembers().get(0).getProperties().isEmpty());
    }

    @Test
    void handleWorkflowTransition_whenEnabled() {
        when(configuration.getIsWorkflowEnabled()).thenReturn(true);
        when(workflowService.updateWorkflowStatus(any())).thenReturn(
                State.builder().applicationStatus("APPROVED").build());
        Family family = Family.builder().familyId("F1").build();
        Workflow workflow = Workflow.builder().action(FamilyConstants.ACTION_APPROVE).build();
        RequestInfo ri = RequestInfo.builder().userInfo(User.builder().uuid("emp").build()).build();
        ReflectionTestUtils.invokeMethod(familyService, "handleWorkflowTransition",
                ri, family, workflow, "emp", 99L, true);
        assertEquals("APPROVED", family.getApplicationStatus());
        assertEquals("emp", family.getApprovedBy());
    }
}