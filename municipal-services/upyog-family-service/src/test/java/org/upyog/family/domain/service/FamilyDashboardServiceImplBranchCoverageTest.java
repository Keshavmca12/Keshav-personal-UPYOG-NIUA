package org.upyog.family.domain.service;

import org.egov.common.contract.request.RequestInfo;
import org.egov.common.contract.response.ResponseInfo;
import org.egov.tracer.model.CustomException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.upyog.family.domain.model.FamilyStatus;
import org.upyog.family.domain.model.MemberStatus;
import org.upyog.family.persistence.repository.FamilyRepository;
import org.upyog.family.persistence.repository.UserClient;
import org.upyog.family.util.ResponseInfoFactory;
import org.upyog.family.web.contract.CitizenProfile;
import org.upyog.family.web.contract.Family;
import org.upyog.family.web.contract.FamilyDashboardResponse;
import org.upyog.family.web.contract.FamilyDocument;
import org.upyog.family.web.contract.FamilyMember;
import org.upyog.family.web.contract.UserIncomeDetail;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FamilyDashboardServiceImplBranchCoverageTest {

    @Mock private FamilyRepository familyRepository;
    @Mock private UserClient userClient;
    @Mock private ResponseInfoFactory responseInfoFactory;

    @Test
    @DisplayName("getFamilyDashboard throws when family is not found")
    void getFamilyDashboard_NotFound() {
        FamilyDashboardServiceImpl dashboard = new FamilyDashboardServiceImpl(
                familyRepository, userClient, responseInfoFactory);
        when(familyRepository.findByFamilyIdAndTenantId("X", "pg")).thenReturn(Optional.empty());
        assertThrows(CustomException.class,
                () -> dashboard.getFamilyDashboard("X", "pg", new RequestInfo()));
    }

    @Test
    @DisplayName("getFamilyDashboard counts inactive members and inactive documents separately")
    void getFamilyDashboard_InactiveMembersAndDocs() {
        FamilyDashboardServiceImpl dashboard = new FamilyDashboardServiceImpl(
                familyRepository, userClient, responseInfoFactory);

        FamilyMember active = FamilyMember.builder()
                .userUuid("u-active")
                .active(true)
                .isVerified(true)
                .isHead(true)
                .incomes(Collections.singletonList(UserIncomeDetail.builder().annualIncome(new BigDecimal("1000")).build()))
                .build();
        FamilyMember inactive = FamilyMember.builder()
                .userUuid("u-inactive")
                .active(false)
                .isVerified(false)
                .documents(Collections.singletonList(FamilyDocument.builder().active(false).build()))
                .build();

        Family family = Family.builder()
                .familyId("FAM-D")
                .tenantId("pg.citya")
                .status(FamilyStatus.ACTIVE)
                .headUserUuid("u-active")
                .headName("Head Name")
                .members(new ArrayList<>(java.util.Arrays.asList(active, inactive)))
                .documents(new ArrayList<>(Collections.singletonList(
                        FamilyDocument.builder().active(true).build())))
                .build();

        when(familyRepository.findByFamilyIdAndTenantId("FAM-D", "pg.citya")).thenReturn(Optional.of(family));
        when(familyRepository.findLineageByFamilyId("FAM-D")).thenReturn(Collections.emptyList());
        when(userClient.searchUsersByUuids(anyList(), any())).thenReturn(Map.of(
                "u-active", CitizenProfile.builder().name("Head Name").isIdentityVerified(true).build()));
        when(responseInfoFactory.createResponseInfoFromRequestInfo(any(), any(Boolean.class)))
                .thenReturn(new ResponseInfo());

        FamilyDashboardResponse response = dashboard.getFamilyDashboard("FAM-D", "pg.citya", new RequestInfo());
        assertEquals(2, response.getDashboard().getTotalMembersCount());
        assertEquals(1, response.getDashboard().getActiveMembersCount());
        assertEquals(1, response.getDashboard().getDocumentsCount());
        assertEquals(new BigDecimal("1000"), response.getDashboard().getTotalAnnualIncome());
    }

    @Test
    @DisplayName("getFamilyDashboard resolves headName from member citizenDetails when name blank")
    void getFamilyDashboard_HeadNameFromCitizenDetails() {
        FamilyDashboardServiceImpl dashboard = new FamilyDashboardServiceImpl(
                familyRepository, userClient, responseInfoFactory);

        FamilyMember headInList = FamilyMember.builder()
                .userUuid("hof-uuid")
                .active(true)
                .isHead(true)
                .status(MemberStatus.ACTIVE)
                .citizenDetails(CitizenProfile.builder().name("From Profile").build())
                .build();
        Family family = Family.builder()
                .familyId("FAM-H")
                .tenantId("pg.citya")
                .status(FamilyStatus.ACTIVE)
                .headUserUuid("hof-uuid")
                .members(new ArrayList<>(Collections.singletonList(headInList)))
                .build();

        when(familyRepository.findByFamilyIdAndTenantId("FAM-H", "pg.citya")).thenReturn(Optional.of(family));
        when(familyRepository.findLineageByFamilyId("FAM-H")).thenReturn(Collections.emptyList());
        when(userClient.searchUsersByUuids(anyList(), any())).thenReturn(Map.of(
                "hof-uuid", CitizenProfile.builder().name("From Profile").build()));
        when(responseInfoFactory.createResponseInfoFromRequestInfo(any(), any(Boolean.class)))
                .thenReturn(new ResponseInfo());

        FamilyDashboardResponse response = dashboard.getFamilyDashboard("FAM-H", "pg.citya", new RequestInfo());
        assertEquals("From Profile", response.getDashboard().getHeadName());
    }
}