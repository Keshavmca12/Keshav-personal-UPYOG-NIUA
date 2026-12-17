package org.upyog.family.domain.service.asset;

import org.egov.common.contract.request.RequestInfo;
import org.egov.common.contract.request.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.upyog.family.persistence.repository.FamilyDocumentRepository;
import org.upyog.family.persistence.repository.FamilyMemberDetailRepository;
import org.upyog.family.persistence.repository.FamilyRepository;
import org.upyog.family.persistence.repository.IdGenRepository;
import org.upyog.family.persistence.repository.UserClient;
import org.upyog.family.persistence.repository.UserIncomeRepository;
import org.upyog.family.persistence.repository.UserPropertyRepository;
import org.upyog.family.persistence.repository.UserVehicleRepository;
import org.upyog.family.util.AssetConstants;
import org.upyog.family.web.contract.Family;
import org.upyog.family.web.contract.FamilyMember;
import org.upyog.family.web.contract.UserIncomeDetail;
import org.upyog.family.web.contract.UserVehicleDetail;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FamilyMemberAssetServiceBranchCoverageTest {

    @Mock private UserPropertyRepository propertyRepository;
    @Mock private UserIncomeRepository incomeRepository;
    @Mock private UserVehicleRepository vehicleRepository;
    @Mock private IdGenRepository idGenRepository;
    @Mock private UrbanPropertyService urbanPropertyService;
    @Mock private UserClient userClient;
    @Mock private FamilyRepository familyRepository;
    @Mock private FamilyMemberDetailRepository memberDetailRepository;
    @Mock private FamilyDocumentRepository familyDocumentRepository;

    private FamilyMemberAssetService service;
    private RequestInfo requestInfo;

    @BeforeEach
    void setUp() {
        AssetAuthorizationService auth = new AssetAuthorizationService(userClient, familyRepository, null, familyDocumentRepository);
        service = new FamilyMemberAssetService(
                propertyRepository, incomeRepository, vehicleRepository, auth, idGenRepository,
                urbanPropertyService, userClient, memberDetailRepository);
        requestInfo = RequestInfo.builder()
                .userInfo(User.builder().uuid("actor").type("EMPLOYEE").build())
                .build();
    }

    @Test
    @DisplayName("persistMemberAssets skips null members in list")
    void persistMemberAssets_NullMember_Skipped() {
        service.persistMemberAssets(Collections.singletonList(null), "pg.citya", requestInfo);
        verify(propertyRepository, never()).saveProperty(any());
    }

    @Test
    @DisplayName("persistMemberAssets updates existing vehicle by id lookup")
    void persistMemberAssets_ExistingVehicle_Updates() {
        when(vehicleRepository.findVehicleIdByUserAndNumber("u-1", "KA01AB9999")).thenReturn("veh-existing");

        UserVehicleDetail vehicle = UserVehicleDetail.builder()
                .vehicleNumber("KA01AB9999")
                .vehicleType("2_WHEELER")
                .build();
        FamilyMember member = FamilyMember.builder().userUuid("u-1").vehicles(Collections.singletonList(vehicle)).build();

        service.persistMemberAssets(Collections.singletonList(member), "pg.citya", requestInfo);
        verify(vehicleRepository).saveVehicle(any());
    }

    @Test
    @DisplayName("persistMemberAssets persists urban property without consent when record already linked")
    void persistMemberAssets_UrbanExistingLink_SkipsConsent() {
        when(propertyRepository.findUrbanPropertyId(anyString(), eq("PT-LINKED"))).thenReturn("urban-row-1");

        org.upyog.family.web.contract.UserProperty urban = org.upyog.family.web.contract.UserProperty.builder()
                .localityType(AssetConstants.LOCALITY_TYPE_URBAN)
                .consentToken("should-not-be-used")
                .urbanPropertyDetail(org.upyog.family.web.contract.UrbanPropertyDetail.builder()
                        .upyogPropertyId("PT-LINKED")
                        .build())
                .build();
        FamilyMember member = FamilyMember.builder().userUuid("u-1").properties(Collections.singletonList(urban)).build();

        service.persistMemberAssets(Collections.singletonList(member), "pg.citya", requestInfo);
        verify(urbanPropertyService, never()).consumeConsentToken(anyString(), anyString(), anyString(), anyString());
        verify(propertyRepository).saveProperty(any());
    }

    @Test
    @DisplayName("persistMemberAssets persists unemployed income without PAN")
    void persistMemberAssets_UnemployedIncome_Saved() {
        UserIncomeDetail income = UserIncomeDetail.builder()
                .sourceOfIncome("UNEMPLOYED")
                .annualIncome(BigDecimal.ZERO)
                .identifierType("NONE")
                .build();
        FamilyMember member = FamilyMember.builder()
                .userUuid("u-1")
                .incomes(Collections.singletonList(income))
                .build();

        service.persistMemberAssets(Collections.singletonList(member), "pg.citya", requestInfo);
        verify(incomeRepository).saveIncome(any());
    }

    @Test
    @DisplayName("enrichFamilyMemberAssets no-ops for empty family list")
    void enrichFamilyMemberAssets_EmptyFamilies() {
        service.enrichFamilyMemberAssets(Collections.emptyList(), requestInfo);
        verify(propertyRepository, never()).findPropertiesByUserUuids(anyList(), anyBoolean());
    }

    @Test
    @DisplayName("enrichFamilyMemberAssets hydrates multiple members in one family")
    void enrichFamilyMemberAssets_MultipleMembers() {
        when(propertyRepository.findPropertiesByUserUuids(anyList(), anyBoolean())).thenReturn(Map.of(
                "u-1", Collections.emptyList(),
                "u-2", Collections.emptyList()));
        when(incomeRepository.findActiveIncomeListsByUserUuids(anyList(), anyBoolean())).thenReturn(Map.of(
                "u-1", Collections.emptyList(),
                "u-2", Collections.emptyList()));
        when(vehicleRepository.findVehiclesByUserUuids(anyList(), anyBoolean())).thenReturn(Map.of(
                "u-1", Collections.emptyList(),
                "u-2", Collections.emptyList()));
        when(memberDetailRepository.findBankDetailsByMemberIds(anyList())).thenReturn(Collections.emptyMap());
        when(memberDetailRepository.findAgricultureLandDetailsByMemberIds(anyList())).thenReturn(Collections.emptyMap());
        when(memberDetailRepository.findEducationalDetailsByMemberIds(anyList())).thenReturn(Collections.emptyMap());
        when(memberDetailRepository.findPobDetailsByMemberIds(anyList())).thenReturn(Collections.emptyMap());
        when(memberDetailRepository.findRelationDetailsByMemberIds(anyList())).thenReturn(Collections.emptyMap());

        Family family = Family.builder()
                .tenantId("pg.citya")
                .members(List.of(
                        FamilyMember.builder().memberId("M1").userUuid("u-1").build(),
                        FamilyMember.builder().memberId("M2").userUuid("u-2").build()))
                .build();

        service.enrichFamilyMemberAssets(Collections.singletonList(family), requestInfo);
        verify(propertyRepository).findPropertiesByUserUuids(anyList(), anyBoolean());
    }
}