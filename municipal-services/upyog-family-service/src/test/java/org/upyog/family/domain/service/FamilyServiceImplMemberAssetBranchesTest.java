package org.upyog.family.domain.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.egov.common.contract.request.RequestInfo;
import org.egov.common.contract.request.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.upyog.family.config.FamilyConfiguration;
import org.upyog.family.domain.model.FamilyStatus;
import org.upyog.family.domain.service.asset.FamilyMemberAssetService;
import org.upyog.family.domain.validator.FamilyValidator;
import org.upyog.family.persistence.repository.FamilyRepository;
import org.upyog.family.persistence.repository.IdGenRepository;
import org.upyog.family.persistence.repository.UserClient;
import org.upyog.family.util.FamilyConstants;
import org.upyog.family.util.KafkaProducer;
import org.upyog.family.web.contract.AuditDetails;
import org.upyog.family.web.contract.CitizenProfile;
import org.upyog.family.web.contract.Family;
import org.upyog.family.web.contract.FamilyMember;
import org.upyog.family.web.contract.FamilyRequest;
import org.upyog.family.web.contract.FamilySearchCriteria;
import org.upyog.family.web.contract.UserDocument;
import org.upyog.family.web.contract.UserIncomeDetail;
import org.upyog.family.web.contract.UserProperty;
import org.upyog.family.web.contract.UserVehicleDetail;
import org.upyog.family.web.contract.UrbanPropertyDetail;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Targets branch coverage for member asset diffing and selective persistence in {@link FamilyServiceImpl}.
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class FamilyServiceImplMemberAssetBranchesTest {

    @Mock private FamilyRepository familyRepository;
    @Mock private FamilyValidator familyValidator;
    @Mock private IdGenRepository idGenRepository;
    @Mock private UserClient userClient;
    @Mock private KafkaProducer kafkaProducer;
    @Mock private FamilyConfiguration configuration;
    @Mock private WorkflowService workflowService;
    @Mock private FamilyMemberAssetService memberAssetService;

    private FamilyServiceImpl familyService;
    private RequestInfo requestInfo;

    @BeforeEach
    void setUp() {
        familyService = new FamilyServiceImpl(
                familyRepository, familyValidator, idGenRepository, userClient,
                kafkaProducer, configuration, workflowService, new ObjectMapper(), memberAssetService);
        requestInfo = RequestInfo.builder()
                .userInfo(User.builder().uuid("hof-uuid").build())
                .build();
        when(configuration.getUpdateFamilyTopic()).thenReturn("update-ug-family");
        when(configuration.getCreateFamilyTopic()).thenReturn("save-ug-family");
    }

    @Test
    @DisplayName("updateFamily syncs when properties change for an existing member")
    void updateFamily_PropertyChanged_RecordsSuccessAndPersists() {
        UserProperty existingProp = UserProperty.builder()
                .localityType(FamilyConstants.LOCALITY_TYPE_URBAN)
                .urbanPropertyDetail(UrbanPropertyDetail.builder().upyogPropertyId("PT-OLD").build())
                .build();
        UserProperty incomingProp = UserProperty.builder()
                .localityType(FamilyConstants.LOCALITY_TYPE_URBAN)
                .urbanPropertyDetail(UrbanPropertyDetail.builder().upyogPropertyId("PT-NEW").build())
                .build();

        FamilyMember existingSon = member("son-uuid", false, existingProp, null, null, null);
        Family existing = familyWithMembers("FAM-1", head(), existingSon);

        FamilyMember updatedSon = member("son-uuid", false, incomingProp, null, null, null);
        FamilyRequest request = updateRequest("FAM-1", head(), updatedSon);

        when(familyRepository.search(any())).thenReturn(Collections.singletonList(existing));

        Family result = familyService.updateFamily(request);

        assertSyncStatus(result, FamilyConstants.STATUS_SUCCESS);
        verify(memberAssetService).persistMemberAssets(anyList(), eq("pg.citya"), eq(requestInfo));
    }

    @Test
    @DisplayName("updateFamily syncs when incomes are newly declared")
    void updateFamily_IncomeDeclared_RecordsSuccess() {
        FamilyMember existingSon = member("son-uuid", false, null, null, null, null);
        Family existing = familyWithMembers("FAM-1", head(), existingSon);

        UserIncomeDetail income = UserIncomeDetail.builder()
                .sourceOfIncome("BUSINESS")
                .annualIncome(BigDecimal.valueOf(400000))
                .build();
        FamilyMember updatedSon = member("son-uuid", false, null, Collections.singletonList(income), null, null);
        FamilyRequest request = updateRequest("FAM-1", head(), updatedSon);

        when(familyRepository.search(any())).thenReturn(Collections.singletonList(existing));

        Family result = familyService.updateFamily(request);
        assertSyncStatus(result, FamilyConstants.STATUS_SUCCESS);
        verify(memberAssetService).persistMemberAssets(anyList(), any(), any());
    }

    @Test
    @DisplayName("updateFamily syncs when citizenDetails are added to existing member")
    void updateFamily_CitizenDetailsAdded_RecordsSuccess() {
        FamilyMember existingSon = member("son-uuid", false, null, null, null, null);
        Family existing = familyWithMembers("FAM-1", head(), existingSon);

        CitizenProfile details = CitizenProfile.builder().caste("SC").fatherName("Ram").build();
        FamilyMember updatedSon = FamilyMember.builder()
                .userUuid("son-uuid")
                .isHead(false)
                .active(true)
                .citizenDetails(details)
                .build();
        FamilyRequest request = updateRequest("FAM-1", head(), updatedSon);

        when(familyRepository.search(any())).thenReturn(Collections.singletonList(existing));

        Family result = familyService.updateFamily(request);
        assertSyncStatus(result, FamilyConstants.STATUS_SUCCESS);
    }

    @Test
    @DisplayName("updateFamily syncs when member audit lastModifiedTime is newer")
    void updateFamily_AuditTimestampNewer_RecordsSuccess() {
        UserVehicleDetail vehicle = UserVehicleDetail.builder().vehicleNumber("KA01AB1111").build();
        AuditDetails oldAudit = AuditDetails.builder().lastModifiedTime(100L).build();
        FamilyMember existingSon = FamilyMember.builder()
                .userUuid("son-uuid")
                .active(true)
                .isHead(false)
                .vehicles(Collections.singletonList(vehicle))
                .auditDetails(oldAudit)
                .build();
        Family existing = familyWithMembers("FAM-1", head(), existingSon);

        AuditDetails newAudit = AuditDetails.builder().lastModifiedTime(500L).build();
        FamilyMember updatedSon = FamilyMember.builder()
                .userUuid("son-uuid")
                .active(true)
                .isHead(false)
                .vehicles(Collections.singletonList(vehicle))
                .auditDetails(newAudit)
                .build();
        FamilyRequest request = updateRequest("FAM-1", head(), updatedSon);

        when(familyRepository.search(any())).thenReturn(Collections.singletonList(existing));

        Family result = familyService.updateFamily(request);
        assertSyncStatus(result, FamilyConstants.STATUS_SUCCESS);
    }

    @Test
    @DisplayName("updateFamily does not sync when update payload omits previously declared assets")
    void updateFamily_PropertyRemoved_NotApplicable() {
        UserProperty existingProp = UserProperty.builder()
                .localityType(FamilyConstants.LOCALITY_TYPE_URBAN)
                .urbanPropertyDetail(UrbanPropertyDetail.builder().upyogPropertyId("PT-OLD").build())
                .build();
        FamilyMember existingSon = member("son-uuid", false, existingProp, null, null, null);
        Family existing = familyWithMembers("FAM-1", head(), existingSon);

        FamilyMember updatedSon = member("son-uuid", false, null, null, null, null);
        FamilyRequest request = updateRequest("FAM-1", head(), updatedSon);

        when(familyRepository.search(any())).thenReturn(Collections.singletonList(existing));

        Family result = familyService.updateFamily(request);
        assertSyncStatus(result, FamilyConstants.ASSET_SYNC_STATUS_NOT_APPLICABLE);
        verify(memberAssetService, never()).persistMemberAssets(anyList(), any(), any());
    }

    @Test
    @DisplayName("updateFamily syncs brand-new member with declared vehicles")
    void updateFamily_NewMemberWithAssets_RecordsSuccess() {
        Family existing = familyWithMembers("FAM-1", head());

        FamilyMember newMember = FamilyMember.builder()
                .userUuid("new-uuid")
                .active(true)
                .isHead(false)
                .vehicles(Collections.singletonList(UserVehicleDetail.builder().vehicleNumber("HR26AB1234").build()))
                .build();
        FamilyRequest request = updateRequest("FAM-1", head(), newMember);

        when(familyRepository.search(any())).thenReturn(Collections.singletonList(existing));

        Family result = familyService.updateFamily(request);
        assertSyncStatus(result, FamilyConstants.STATUS_SUCCESS);
    }

    @Test
    @DisplayName("createFamily with empty members marks asset sync NOT_APPLICABLE")
    void createFamily_EmptyMembers_NotApplicable() {
        when(idGenRepository.generateFamilyId(any(), any())).thenReturn("FAM-X");
        when(idGenRepository.generateApplicationNo(any(), any())).thenReturn("APP-X");

        Family family = Family.builder()
                .tenantId("pg.citya")
                .headUserUuid("hof-uuid")
                .status(FamilyStatus.ACTIVE)
                .members(Collections.emptyList())
                .build();
        FamilyRequest request = FamilyRequest.builder().requestInfo(requestInfo).family(family).build();

        Family created = familyService.createFamily(request);
        assertSyncStatus(created, FamilyConstants.ASSET_SYNC_STATUS_NOT_APPLICABLE);
        verify(memberAssetService, never()).persistMemberAssets(anyList(), any(), any());
    }

    @Test
    @DisplayName("createFamily treats caste on citizenDetails as declared assets")
    void createFamily_CasteOnMember_PersistsAssets() {
        when(idGenRepository.generateFamilyId(any(), any())).thenReturn("FAM-X");
        when(idGenRepository.generateApplicationNo(any(), any())).thenReturn("APP-X");
        when(idGenRepository.generateMemberIds(any(), any(), eq(1))).thenReturn(Collections.singletonList("MEM-1"));
        when(userClient.searchUsersByUuids(anyList(), any())).thenReturn(Map.of());

        FamilyMember head = head();
        head.setCitizenDetails(CitizenProfile.builder().caste("OBC").build());
        Family family = Family.builder()
                .tenantId("pg.citya")
                .headUserUuid("hof-uuid")
                .members(new ArrayList<>(Collections.singletonList(head)))
                .build();
        FamilyRequest request = FamilyRequest.builder().requestInfo(requestInfo).family(family).build();

        Family created = familyService.createFamily(request);
        assertSyncStatus(created, FamilyConstants.STATUS_SUCCESS);
        verify(memberAssetService).persistMemberAssets(anyList(), eq("pg.citya"), eq(requestInfo));
    }

    @Test
    @DisplayName("createFamily treats citizen proof documents as declared assets")
    void createFamily_CitizenDocuments_PersistsAssets() {
        when(idGenRepository.generateFamilyId(any(), any())).thenReturn("FAM-X");
        when(idGenRepository.generateApplicationNo(any(), any())).thenReturn("APP-X");
        when(idGenRepository.generateMemberIds(any(), any(), eq(1))).thenReturn(Collections.singletonList("MEM-1"));
        when(userClient.searchUsersByUuids(anyList(), any())).thenReturn(Map.of());

        FamilyMember head = head();
        head.setCitizenDetails(CitizenProfile.builder()
                .documents(Collections.singletonList(UserDocument.builder().filestoreId("fs-1").build()))
                .build());
        Family family = Family.builder()
                .tenantId("pg.citya")
                .headUserUuid("hof-uuid")
                .members(new ArrayList<>(Collections.singletonList(head)))
                .build();
        FamilyRequest request = FamilyRequest.builder().requestInfo(requestInfo).family(family).build();

        Family created = familyService.createFamily(request);
        assertSyncStatus(created, FamilyConstants.STATUS_SUCCESS);
    }

    @Test
    @DisplayName("searchFamilies resolves mobile to member UUID before repository search")
    void searchFamilies_MobileLookup_ResolvesUuid() {
        when(userClient.searchUsersByMobile(eq("9876500000"), eq("pg.citya"), any()))
                .thenReturn(Collections.singletonList(CitizenProfile.builder().uuid("resolved-uuid").build()));
        Family stored = Family.builder().familyId("FAM-M").tenantId("pg.citya").members(new ArrayList<>()).build();
        when(familyRepository.search(any(FamilySearchCriteria.class))).thenReturn(Collections.singletonList(stored));
        when(userClient.searchUsersByUuids(anyList(), any())).thenReturn(Map.of());

        FamilySearchCriteria criteria = FamilySearchCriteria.builder()
                .tenantId("pg.citya")
                .mobileNumber("9876500000")
                .build();

        List<Family> results = familyService.searchFamilies(criteria, requestInfo);
        assertEquals(1, results.size());
        assertEquals("resolved-uuid", criteria.getMemberUserUuid());
    }

    @Test
    @DisplayName("searchFamilies returns empty when mobile does not match any citizen")
    void searchFamilies_MobileNotFound_Empty() {
        when(userClient.searchUsersByMobile(any(), any(), any())).thenReturn(Collections.emptyList());

        FamilySearchCriteria criteria = FamilySearchCriteria.builder()
                .tenantId("pg.citya")
                .mobileNumber("0000000000")
                .build();

        assertTrue(familyService.searchFamilies(criteria, requestInfo).isEmpty());
        verify(familyRepository, never()).search(any());
    }

    @Test
    @DisplayName("updateFamily merges occupation and addressDetails from payload")
    void updateFamily_OccupationAndAddress_Merged() {
        Family existing = familyWithMembers("FAM-1", head());
        existing.setOccupation("FARMER");

        Family payload = Family.builder()
                .familyId("FAM-1")
                .tenantId("pg.citya")
                .occupation("ENGINEER")
                .addressDetails(new ArrayList<>(Collections.singletonList(
                        org.upyog.family.web.contract.FamilyAddressDetail.builder().houseNo("12").build())))
                .members(new ArrayList<>(Collections.singletonList(head())))
                .build();
        FamilyRequest request = FamilyRequest.builder().requestInfo(requestInfo).family(payload).build();

        when(familyRepository.search(any())).thenReturn(Collections.singletonList(existing));

        Family result = familyService.updateFamily(request);
        assertEquals("ENGINEER", result.getOccupation());
        assertNotNull(result.getAddressDetails());
        assertEquals(1, result.getAddressDetails().size());
    }

    private static void assertSyncStatus(Family family, String expected) {
        Map<String, Object> details = (Map<String, Object>) family.getAdditionalDetails();
        assertNotNull(details);
        assertEquals(expected, details.get(FamilyConstants.KEY_MEMBER_ASSET_SYNC_STATUS));
    }

    private FamilyRequest updateRequest(String familyId, FamilyMember... members) {
        Family payload = Family.builder()
                .familyId(familyId)
                .tenantId("pg.citya")
                .members(new ArrayList<>(Arrays.asList(members)))
                .build();
        return FamilyRequest.builder().requestInfo(requestInfo).family(payload).build();
    }

    private Family familyWithMembers(String familyId, FamilyMember... members) {
        return Family.builder()
                .familyId(familyId)
                .tenantId("pg.citya")
                .headUserUuid("hof-uuid")
                .status(FamilyStatus.ACTIVE)
                .members(new ArrayList<>(Arrays.asList(members)))
                .auditDetails(AuditDetails.builder().createdBy("sys").createdTime(1L).lastModifiedTime(1L).build())
                .build();
    }

    private static FamilyMember head() {
        return FamilyMember.builder().userUuid("hof-uuid").isHead(true).active(true).relationshipWithHead("SELF").build();
    }

    private static FamilyMember member(String uuid, boolean isHead, UserProperty prop,
                                       List<UserIncomeDetail> incomes, List<UserVehicleDetail> vehicles,
                                       CitizenProfile citizen) {
        return FamilyMember.builder()
                .userUuid(uuid)
                .isHead(isHead)
                .active(true)
                .properties(prop != null ? Collections.singletonList(prop) : null)
                .incomes(incomes)
                .vehicles(vehicles)
                .citizenDetails(citizen)
                .build();
    }
}