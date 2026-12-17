package org.upyog.family.domain.service.impl;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.upyog.family.domain.model.MemberStatus;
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
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StateFamilySyncServiceImplJitBranchesTest {

    @Mock private StateFamilySyncRepository stateFamilySyncRepository;
    @Mock private FamilyRepository familyRepository;
    @Mock private ResponseInfoFactory responseInfoFactory;
    @Mock private FamilyConfigurationService familyConfigurationService;

    private StateFamilySyncServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new StateFamilySyncServiceImpl(
                stateFamilySyncRepository, familyRepository, responseInfoFactory,
                new com.fasterxml.jackson.databind.ObjectMapper(), familyConfigurationService);
    }

    @Test
    @DisplayName("JIT placeholder match by Aadhaar updates member in place")
    void jitProvision_MatchByAadhaar_UpdatesPlaceholder() {
        String stateFamilyId = "HR-FAM-AADHAAR";
        String tenantId = "pg.citya";
        String aadhaar = "123412341234";

        Map<String, Object> placeholderDetails = new HashMap<>();
        placeholderDetails.put("memberId", "MEM-AAD");
        placeholderDetails.put("maskedAadhaar", "XXXXXXXX1234");

        FamilyMember placeholder = FamilyMember.builder()
                .id("row-aad")
                .userUuid(FamilyConstants.PREFIX_EXT + "placeholder")
                .active(true)
                .additionalDetails(placeholderDetails)
                .build();

        Family existing = Family.builder()
                .familyId(stateFamilyId)
                .tenantId(tenantId)
                .headUserUuid(FamilyConstants.PREFIX_EXT + "head")
                .members(new ArrayList<>(Collections.singletonList(placeholder)))
                .auditDetails(AuditDetails.builder().createdTime(1L).build())
                .build();

        when(familyRepository.search(any(FamilySearchCriteria.class))).thenReturn(Collections.singletonList(existing));
        when(familyRepository.update(any(Family.class))).thenAnswer(inv -> inv.getArgument(0));

        StateFamilyJitProvisionRequest request = StateFamilyJitProvisionRequest.builder()
                .stateFamilyId(stateFamilyId)
                .tenantId(tenantId)
                .userUuid("citizen-uuid-aadhaar")
                .aadhaarNumber(aadhaar)
                .selectedMemberId("MEM-AAD")
                .build();

        Family result = service.jitProvisionFamilyAndMember(request);

        FamilyMember updated = result.getMembers().get(0);
        assertEquals("citizen-uuid-aadhaar", updated.getUserUuid());
        assertTrue(updated.getIsVerified());
        assertEquals(MemberStatus.ACTIVE, updated.getStatus());
        verify(familyRepository).update(any(Family.class));
    }

    @Test
    @DisplayName("JIT adds new member when family exists but no placeholder slot matches")
    void jitProvision_NoPlaceholder_AddsNewMember() {
        String stateFamilyId = "HR-FAM-ADD";
        String tenantId = "pg.citya";

        FamilyMember verified = FamilyMember.builder()
                .id("row-1")
                .userUuid("existing-user")
                .active(true)
                .isVerified(true)
                .build();

        Family existing = Family.builder()
                .familyId(stateFamilyId)
                .tenantId(tenantId)
                .headUserUuid("existing-user")
                .members(new ArrayList<>(Collections.singletonList(verified)))
                .auditDetails(AuditDetails.builder().createdTime(1L).build())
                .build();

        StateFamily staged = StateFamily.builder()
                .stateFamilyId(stateFamilyId)
                .tenantId(tenantId)
                .members(Collections.singletonList(StateFamilyMember.builder()
                        .memberId("MEM-NEW")
                        .name("New Citizen")
                        .mobileNumber("9999888877")
                        .relationshipWithHead("SON")
                        .build()))
                .build();

        when(familyRepository.search(any(FamilySearchCriteria.class))).thenReturn(Collections.singletonList(existing));
        when(stateFamilySyncRepository.findByStateFamilyId(stateFamilyId)).thenReturn(staged);
        when(familyRepository.update(any(Family.class))).thenAnswer(inv -> inv.getArgument(0));

        StateFamilyJitProvisionRequest request = StateFamilyJitProvisionRequest.builder()
                .stateFamilyId(stateFamilyId)
                .tenantId(tenantId)
                .userUuid("brand-new-uuid")
                .mobileNumber("9999888877")
                .selectedMemberId("MEM-NEW")
                .build();

        Family result = service.jitProvisionFamilyAndMember(request);
        assertEquals(2, result.getMembers().size());
        assertTrue(result.getMembers().stream().anyMatch(m -> "brand-new-uuid".equals(m.getUserUuid())));
    }

    @Test
    @DisplayName("JIT branch B creates family when selected by mobile match")
    void jitProvision_BranchB_SelectedByMobile() {
        String stateFamilyId = "HR-FAM-NEW-MOB";
        String tenantId = "pg.citya";

        when(familyRepository.search(any(FamilySearchCriteria.class))).thenReturn(Collections.emptyList());

        StateFamily staged = StateFamily.builder()
                .stateFamilyId(stateFamilyId)
                .tenantId(tenantId)
                .stateCode("HR")
                .familyName("Mobile Select Family")
                .members(List.of(
                        StateFamilyMember.builder().memberId("M1").mobileNumber("9876512345").isHead(true).name("Head").build(),
                        StateFamilyMember.builder().memberId("M2").mobileNumber("9876512346").name("Spouse").build()
                ))
                .build();
        when(stateFamilySyncRepository.findByStateFamilyId(stateFamilyId)).thenReturn(staged);
        when(familyRepository.save(any(Family.class))).thenAnswer(inv -> inv.getArgument(0));

        StateFamilyJitProvisionRequest request = StateFamilyJitProvisionRequest.builder()
                .stateFamilyId(stateFamilyId)
                .tenantId(tenantId)
                .userUuid("login-user-uuid")
                .mobileNumber("9876512345")
                .build();

        Family created = service.jitProvisionFamilyAndMember(request);
        assertNotNull(created);
        assertEquals(2, created.getMembers().size());
        assertTrue(created.getMembers().stream().anyMatch(m -> "login-user-uuid".equals(m.getUserUuid())));
        verify(familyRepository).save(any(Family.class));
    }

    @Test
    @DisplayName("JIT updates EXT head when verified member is head")
    void jitProvision_PlaceholderHead_UpdatesFamilyHeadUuid() {
        String stateFamilyId = "HR-FAM-HEAD";
        String tenantId = "pg.citya";

        Map<String, Object> details = new HashMap<>();
        details.put("memberId", "MEM-HOF");

        FamilyMember placeholderHead = FamilyMember.builder()
                .id("row-hof")
                .userUuid(FamilyConstants.PREFIX_EXT + "hof")
                .active(true)
                .isHead(true)
                .additionalDetails(details)
                .build();

        Family existing = Family.builder()
                .familyId(stateFamilyId)
                .tenantId(tenantId)
                .headUserUuid(FamilyConstants.PREFIX_EXT + "hof")
                .members(new ArrayList<>(Collections.singletonList(placeholderHead)))
                .auditDetails(AuditDetails.builder().createdTime(1L).build())
                .build();

        when(familyRepository.search(any(FamilySearchCriteria.class))).thenReturn(Collections.singletonList(existing));
        when(familyRepository.update(any(Family.class))).thenAnswer(inv -> inv.getArgument(0));

        StateFamilyJitProvisionRequest request = StateFamilyJitProvisionRequest.builder()
                .stateFamilyId(stateFamilyId)
                .tenantId(tenantId)
                .userUuid("real-hof-uuid")
                .selectedMemberId("MEM-HOF")
                .mobileNumber("9876501234")
                .build();

        Family result = service.jitProvisionFamilyAndMember(request);
        assertEquals("real-hof-uuid", result.getHeadUserUuid());
    }

    @Test
    @DisplayName("JIT returns existing family when user already mapped")
    void jitProvision_AlreadyMapped_ReturnsExisting() {
        String stateFamilyId = "HR-FAM-MAPPED";
        FamilyMember mapped = FamilyMember.builder().userUuid("mapped-user").active(true).build();
        Family existing = Family.builder()
                .familyId(stateFamilyId)
                .tenantId("pg.citya")
                .members(new ArrayList<>(Collections.singletonList(mapped)))
                .build();
        when(familyRepository.search(any(FamilySearchCriteria.class))).thenReturn(Collections.singletonList(existing));

        StateFamilyJitProvisionRequest request = StateFamilyJitProvisionRequest.builder()
                .stateFamilyId(stateFamilyId)
                .tenantId("pg.citya")
                .userUuid("mapped-user")
                .build();

        Family result = service.jitProvisionFamilyAndMember(request);
        assertEquals(existing, result);
    }

    @Test
    @DisplayName("JIT rejects when citizen already active in another family")
    void jitProvision_MultiFamilyExclusivity() {
        when(familyRepository.findActiveFamilyIdsByMemberUuid("busy-user"))
                .thenReturn(Collections.singletonList("OTHER-FAM"));
        StateFamilyJitProvisionRequest request = StateFamilyJitProvisionRequest.builder()
                .stateFamilyId("HR-FAM-BUSY")
                .tenantId("pg.citya")
                .userUuid("busy-user")
                .build();
        org.junit.jupiter.api.Assertions.assertThrows(org.egov.tracer.model.CustomException.class,
                () -> service.jitProvisionFamilyAndMember(request));
    }

    @Test
    @DisplayName("JIT matches placeholder by mobile on member field")
    void jitProvision_MatchByMobileOnMember() {
        String stateFamilyId = "HR-FAM-MOB";
        FamilyMember placeholder = FamilyMember.builder()
                .id("row-mob")
                .userUuid(FamilyConstants.PREFIX_EXT + "ph")
                .active(true)
                .mobileNumber("9000011111")
                .build();
        Family existing = Family.builder()
                .familyId(stateFamilyId)
                .tenantId("pg.citya")
                .headUserUuid(FamilyConstants.PREFIX_EXT + "head")
                .members(new ArrayList<>(Collections.singletonList(placeholder)))
                .auditDetails(AuditDetails.builder().createdTime(1L).build())
                .build();
        when(familyRepository.search(any(FamilySearchCriteria.class))).thenReturn(Collections.singletonList(existing));
        when(familyRepository.update(any(Family.class))).thenAnswer(inv -> inv.getArgument(0));

        StateFamilyJitProvisionRequest request = StateFamilyJitProvisionRequest.builder()
                .stateFamilyId(stateFamilyId)
                .tenantId("pg.citya")
                .userUuid("uuid-from-mobile")
                .mobileNumber("9000011111")
                .build();

        Family result = service.jitProvisionFamilyAndMember(request);
        assertEquals("uuid-from-mobile", result.getMembers().get(0).getUserUuid());
    }

    @Test
    @DisplayName("JIT branch B selects member by Aadhaar and creates staged household")
    void jitProvision_BranchB_SelectedByAadhaar() {
        String stateFamilyId = "HR-FAM-AAD";
        when(familyRepository.search(any(FamilySearchCriteria.class))).thenReturn(Collections.emptyList());
        StateFamily staged = StateFamily.builder()
                .stateFamilyId(stateFamilyId)
                .tenantId("pg.citya")
                .category("SC")
                .members(List.of(
                        StateFamilyMember.builder().memberId("M-AAD").aadhaarNumber("123412341234").isHead(true).name("Head").build(),
                        StateFamilyMember.builder().memberId("M-2").aadhaarNumber("999988887777").name("Other").build()
                ))
                .build();
        when(stateFamilySyncRepository.findByStateFamilyId(stateFamilyId)).thenReturn(staged);
        when(familyRepository.save(any(Family.class))).thenAnswer(inv -> inv.getArgument(0));

        StateFamilyJitProvisionRequest request = StateFamilyJitProvisionRequest.builder()
                .stateFamilyId(stateFamilyId)
                .tenantId("pg.citya")
                .userUuid("verified-uuid")
                .aadhaarNumber("123412341234")
                .build();

        Family created = service.jitProvisionFamilyAndMember(request);
        assertEquals(2, created.getMembers().size());
        assertTrue(created.getMembers().stream().anyMatch(m -> "verified-uuid".equals(m.getUserUuid()) && Boolean.TRUE.equals(m.getIsHead())));
    }

    @Test
    @DisplayName("JIT branch B creates HoF-only family when staging has no members")
    void jitProvision_BranchB_NoStagedMembers_CreatesHofOnly() {
        String stateFamilyId = "HR-FAM-SOLO";
        when(familyRepository.search(any(FamilySearchCriteria.class))).thenReturn(Collections.emptyList());
        when(stateFamilySyncRepository.findByStateFamilyId(stateFamilyId)).thenReturn(
                StateFamily.builder().stateFamilyId(stateFamilyId).tenantId("pg.citya").members(Collections.emptyList()).build());
        when(familyRepository.save(any(Family.class))).thenAnswer(inv -> inv.getArgument(0));

        StateFamilyJitProvisionRequest request = StateFamilyJitProvisionRequest.builder()
                .stateFamilyId(stateFamilyId)
                .tenantId("pg.citya")
                .userUuid("solo-uuid")
                .build();

        Family created = service.jitProvisionFamilyAndMember(request);
        assertEquals(1, created.getMembers().size());
        assertEquals("solo-uuid", created.getHeadUserUuid());
    }
}