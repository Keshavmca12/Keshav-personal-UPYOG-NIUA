package org.upyog.family.domain.service.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.upyog.family.domain.service.config.FamilyConfigurationService;
import org.upyog.family.persistence.repository.FamilyRepository;
import org.upyog.family.persistence.repository.StateFamilySyncRepository;
import org.upyog.family.util.FamilyConstants;
import org.upyog.family.util.ResponseInfoFactory;
import org.upyog.family.web.contract.AuditDetails;
import org.upyog.family.web.contract.Family;
import org.upyog.family.web.contract.FamilyMember;
import org.upyog.family.web.contract.FamilySearchCriteria;
import org.upyog.family.web.contract.state.StateFamily;
import org.upyog.family.web.contract.state.StateFamilyJitProvisionRequest;
import org.upyog.family.web.contract.state.StateFamilyMember;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StateFamilySyncServiceImplJitBranchesExtendedTest {

    @Mock private StateFamilySyncRepository stateFamilySyncRepository;
    @Mock private FamilyRepository familyRepository;
    @Mock private ResponseInfoFactory responseInfoFactory;
    @Mock private FamilyConfigurationService familyConfigurationService;

    private StateFamilySyncServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new StateFamilySyncServiceImpl(
                stateFamilySyncRepository, familyRepository, responseInfoFactory,
                new ObjectMapper(), familyConfigurationService);
    }

    @Test
    @DisplayName("JIT allows exclusivity when active family is same state family id")
    void jitProvision_SameFamilyExclusivityAllowed() {
        when(familyRepository.findActiveFamilyIdsByMemberUuid("user-1"))
                .thenReturn(Collections.singletonList("HR-SAME"));
        when(familyRepository.search(any(FamilySearchCriteria.class))).thenReturn(Collections.emptyList());
        when(stateFamilySyncRepository.findByStateFamilyId("HR-SAME")).thenReturn(null);
        when(familyRepository.save(any(Family.class))).thenAnswer(inv -> inv.getArgument(0));

        StateFamilyJitProvisionRequest request = StateFamilyJitProvisionRequest.builder()
                .stateFamilyId("HR-SAME")
                .tenantId("pg.citya")
                .userUuid("user-1")
                .build();

        Family created = service.jitProvisionFamilyAndMember(request);
        assertNotNull(created);
    }

    @Test
    @DisplayName("JIT uses referenceId staging lookup before stateFamilyId")
    void jitProvision_ReferenceIdStagingLookup() {
        String ref = "REF-STAGE-1";
        when(familyRepository.search(any(FamilySearchCriteria.class))).thenReturn(Collections.emptyList());
        StateFamily staged = StateFamily.builder()
                .stateFamilyId("HR-REF-FAM")
                .tenantId("pg.citya")
                .members(Collections.singletonList(StateFamilyMember.builder()
                        .memberId("M-REF")
                        .mobileNumber("9999000011")
                        .isHead(true)
                        .name("Head")
                        .build()))
                .build();
        when(stateFamilySyncRepository.findByReferenceId(ref)).thenReturn(staged);
        when(familyRepository.save(any(Family.class))).thenAnswer(inv -> inv.getArgument(0));

        StateFamilyJitProvisionRequest request = StateFamilyJitProvisionRequest.builder()
                .referenceId(ref)
                .stateFamilyId("HR-REF-FAM")
                .tenantId("pg.citya")
                .userUuid("uuid-ref")
                .mobileNumber("9999000011")
                .build();

        Family created = service.jitProvisionFamilyAndMember(request);
        assertEquals("HR-REF-FAM", created.getFamilyId());
    }

    @Test
    @DisplayName("JIT placeholder match reads memberId from JsonNode additionalDetails")
    void jitProvision_PlaceholderMatch_JsonNodeAdditionalDetails() {
        String stateFamilyId = "HR-FAM-JSON";
        var node = JsonNodeFactory.instance.objectNode();
        node.put("memberId", "MEM-JSON");

        FamilyMember placeholder = FamilyMember.builder()
                .id("row-json")
                .userUuid(FamilyConstants.PREFIX_EXT + "ph")
                .active(true)
                .additionalDetails(node)
                .build();
        Family existing = Family.builder()
                .familyId(stateFamilyId)
                .tenantId("pg.citya")
                .headUserUuid(FamilyConstants.PREFIX_EXT + "hof")
                .members(new ArrayList<>(Collections.singletonList(placeholder)))
                .auditDetails(AuditDetails.builder().createdTime(1L).build())
                .build();

        when(familyRepository.search(any(FamilySearchCriteria.class))).thenReturn(Collections.singletonList(existing));
        when(familyRepository.update(any(Family.class))).thenAnswer(inv -> inv.getArgument(0));

        StateFamilyJitProvisionRequest request = StateFamilyJitProvisionRequest.builder()
                .stateFamilyId(stateFamilyId)
                .tenantId("pg.citya")
                .userUuid("real-user")
                .selectedMemberId("MEM-JSON")
                .build();

        Family updated = service.jitProvisionFamilyAndMember(request);
        assertEquals("real-user", updated.getMembers().get(0).getUserUuid());
    }

    @Test
    @DisplayName("JIT branch B maps staged HEAD relationship to SELF for selected head")
    void jitProvision_BranchB_HeadRelationshipNormalized() {
        String stateFamilyId = "HR-FAM-HEAD-REL";
        when(familyRepository.search(any(FamilySearchCriteria.class))).thenReturn(Collections.emptyList());
        StateFamily staged = StateFamily.builder()
                .stateFamilyId(stateFamilyId)
                .tenantId("pg.citya")
                .members(Collections.singletonList(StateFamilyMember.builder()
                        .memberId("MH")
                        .relationshipWithHead("HEAD")
                        .isHead(true)
                        .mobileNumber("9888777666")
                        .name("Head")
                        .build()))
                .build();
        when(stateFamilySyncRepository.findByStateFamilyId(stateFamilyId)).thenReturn(staged);
        when(familyRepository.save(any(Family.class))).thenAnswer(inv -> inv.getArgument(0));

        StateFamilyJitProvisionRequest request = StateFamilyJitProvisionRequest.builder()
                .stateFamilyId(stateFamilyId)
                .tenantId("pg.citya")
                .userUuid("hof-uuid")
                .mobileNumber("9888777666")
                .build();

        Family created = service.jitProvisionFamilyAndMember(request);
        assertEquals(FamilyConstants.RELATIONSHIP_SELF, created.getMembers().get(0).getRelationshipWithHead());
    }

    @Test
    @DisplayName("JIT enriches placeholder audit when auditDetails initially null")
    void jitProvision_PlaceholderMatch_CreatesAuditDetails() {
        String stateFamilyId = "HR-FAM-AUDIT";
        Map<String, Object> details = new HashMap<>();
        details.put("memberId", "MEM-AUD");

        FamilyMember placeholder = FamilyMember.builder()
                .id("row-aud")
                .userUuid(FamilyConstants.PREFIX_EXT + "ph")
                .active(true)
                .additionalDetails(details)
                .build();
        Family existing = Family.builder()
                .familyId(stateFamilyId)
                .tenantId("pg.citya")
                .headUserUuid("hof-uuid")
                .members(new ArrayList<>(Collections.singletonList(placeholder)))
                .auditDetails(AuditDetails.builder().createdTime(1L).build())
                .build();

        when(familyRepository.search(any(FamilySearchCriteria.class))).thenReturn(Collections.singletonList(existing));
        when(familyRepository.update(any(Family.class))).thenAnswer(inv -> inv.getArgument(0));

        StateFamilyJitProvisionRequest request = StateFamilyJitProvisionRequest.builder()
                .stateFamilyId(stateFamilyId)
                .tenantId("pg.citya")
                .userUuid("mapped-user")
                .selectedMemberId("MEM-AUD")
                .build();

        Family result = service.jitProvisionFamilyAndMember(request);
        assertNotNull(result.getMembers().get(0).getAuditDetails());
        assertTrue(result.getMembers().get(0).getIsVerified());
    }

    @Test
    @DisplayName("JIT branch B copies staged member gender and category onto new family")
    void jitProvision_BranchB_CopiesStagedMetadata() {
        String stateFamilyId = "HR-FAM-META";
        when(familyRepository.search(any(FamilySearchCriteria.class))).thenReturn(Collections.emptyList());
        when(stateFamilySyncRepository.findByStateFamilyId(stateFamilyId)).thenReturn(StateFamily.builder()
                .stateFamilyId(stateFamilyId)
                .tenantId("pg.citya")
                .stateCode("HR")
                .familyName("Meta Family")
                .category("OBC")
                .members(List.of(
                        StateFamilyMember.builder().memberId("M1").mobileNumber("9000000001").gender("MALE").isHead(true).build(),
                        StateFamilyMember.builder().memberId("M2").gender("FEMALE").build()
                ))
                .build());
        when(familyRepository.save(any(Family.class))).thenAnswer(inv -> inv.getArgument(0));

        Family created = service.jitProvisionFamilyAndMember(StateFamilyJitProvisionRequest.builder()
                .stateFamilyId(stateFamilyId)
                .tenantId("pg.citya")
                .userUuid("sel-uuid")
                .mobileNumber("9000000001")
                .build());

        assertEquals("OBC", created.getCategory());
        assertEquals(2, created.getMembers().size());
        assertTrue(created.getMembers().stream().anyMatch(m -> "MALE".equals(m.getGender())));
    }
}