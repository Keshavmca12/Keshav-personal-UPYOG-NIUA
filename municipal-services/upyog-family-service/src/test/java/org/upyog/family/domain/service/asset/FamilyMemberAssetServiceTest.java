package org.upyog.family.domain.service.asset;

import org.egov.common.contract.request.RequestInfo;
import org.egov.common.contract.request.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.upyog.family.domain.model.asset.PropertyOwner;
import org.upyog.family.domain.model.asset.RuralPropertyDetail;
import org.upyog.family.domain.model.asset.UrbanPropertyDetail;
import org.upyog.family.domain.model.asset.UserIncome;
import org.upyog.family.domain.model.asset.UserProperty;
import org.upyog.family.domain.model.asset.UserVehicle;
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
import org.upyog.family.web.contract.UserDocument;
import org.upyog.family.web.contract.UserIncomeDetail;
import org.upyog.family.web.contract.UserVehicleDetail;
import org.upyog.family.web.contract.FamilyMemberBankDetail;
import org.upyog.family.web.contract.FamilyMemberRelationDetail;
import org.upyog.family.web.contract.FamilyDocument;
import org.upyog.family.util.FamilyConstants;
import org.egov.tracer.model.CustomException;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * Unit tests verifying local asset persistence and batch family member enrichment
 * in {@link FamilyMemberAssetService}.
 */
@ExtendWith(MockitoExtension.class)
class FamilyMemberAssetServiceTest {

    @Mock
    private UserPropertyRepository propertyRepository;

    @Mock
    private UserIncomeRepository incomeRepository;

    @Mock
    private UserVehicleRepository vehicleRepository;

    @Mock
    private IdGenRepository idGenRepository;

    @Mock
    private UrbanPropertyService urbanPropertyService;

    @Mock
    private UserClient userClient;

    @Mock
    private FamilyRepository familyRepository;

    @Mock
    private FamilyMemberDetailRepository memberDetailRepository;

    @Mock
    private FamilyDocumentRepository familyDocumentRepository;

    private FamilyMemberAssetService service;
    private RequestInfo requestInfo;

    @BeforeEach
    void setUp() {
        AssetAuthorizationService authService = new AssetAuthorizationService(userClient, familyRepository, null, familyDocumentRepository);
        service = new FamilyMemberAssetService(
                propertyRepository,
                incomeRepository,
                vehicleRepository,
                authService,
                idGenRepository,
                urbanPropertyService,
                userClient,
                memberDetailRepository
        );
        requestInfo = RequestInfo.builder()
                .userInfo(User.builder().uuid("actor-uuid-1").type("EMPLOYEE").build())
                .build();
    }

    @Test
    @DisplayName("persistMemberAssets should save rural property, income, and vehicle declarations locally")
    void persistMemberAssets_Success() {
        when(idGenRepository.generateRuralPropertyId(any(), eq("pg.citya"))).thenReturn("RP-2026-0001");
        when(vehicleRepository.findVehicleIdByUserAndNumber("member-uuid-1", "DL01AB1234")).thenReturn(null);

        org.upyog.family.web.contract.UserProperty ruralProp = org.upyog.family.web.contract.UserProperty.builder()
                .localityType(AssetConstants.LOCALITY_TYPE_RURAL)
                .ownershipType("INDIVIDUAL")
                .ruralPropertyDetail(org.upyog.family.web.contract.RuralPropertyDetail.builder()
                        .gramPanchayat("Rampur")
                        .villageName("Fatehpur")
                        .surveyNumber("KHASRA-42")
                        .build())
                .owners(Collections.singletonList(org.upyog.family.web.contract.PropertyOwner.builder()
                        .userUuid("member-uuid-1")
                        .build()))
                .document(UserDocument.builder().filestoreId("fs-prop-1").documentType("PATTA").build())
                .build();

        UserIncomeDetail income = UserIncomeDetail.builder()
                .sourceOfIncome("FARMER")
                .annualIncome(new BigDecimal("180000"))
                .identifierType("PAN")
                .identifierValue("ABCDE1234F")
                .build();

        UserVehicleDetail vehicle = UserVehicleDetail.builder()
                .vehicleNumber("DL01AB1234")
                .vehicleType("2_WHEELER")
                .makerModel("Honda")
                .build();

        FamilyMember member = FamilyMember.builder()
                .userUuid("member-uuid-1")
                .tenantId("pg.citya")
                .properties(Collections.singletonList(ruralProp))
                .incomes(Collections.singletonList(income))
                .vehicles(Collections.singletonList(vehicle))
                .build();

        service.persistMemberAssets(Collections.singletonList(member), "pg.citya", requestInfo);

        org.mockito.ArgumentCaptor<UserProperty> propCaptor = org.mockito.ArgumentCaptor.forClass(UserProperty.class);
        verify(propertyRepository).saveProperty(propCaptor.capture());
        assertEquals("RP-2026-0001", propCaptor.getValue().getRuralPropertyDetail().getPropertyId());
        assertEquals(1, propCaptor.getValue().getOwners().size());
        verify(incomeRepository).saveIncome(any(UserIncome.class));
        verify(vehicleRepository).saveVehicle(any(UserVehicle.class));
        assertNotNull(propCaptor.getValue().getDocumentId());
        assertEquals(AssetConstants.DOC_REF_TYPE_PROPERTY, propCaptor.getValue().getDocument().getReferenceType());
        assertEquals(propCaptor.getValue().getId(), propCaptor.getValue().getDocument().getReferenceId());
        verifyNoInteractions(userClient);
    }

    @Test
    @DisplayName("enrichFamilyMemberAssets should hydrate properties, income, and vehicles onto family members")
    void enrichFamilyMemberAssets_Success() {
        UserProperty prop = UserProperty.builder()
                .id("prop-1")
                .userUuid("member-uuid-1")
                .tenantId("pg.citya")
                .localityType(AssetConstants.LOCALITY_TYPE_URBAN)
                .ownershipType("INDIVIDUAL")
                .documentId("doc-1")
                .urbanPropertyDetail(UrbanPropertyDetail.builder()
                        .propertyRecordId("prop-1")
                        .upyogPropertyId("PT-101")
                        .urbanAddress("Sector 10")
                        .build())
                .build();

        UserIncome income = UserIncome.builder()
                .id("inc-1")
                .userUuid("member-uuid-1")
                .tenantId("pg.citya")
                .sourceOfIncome("ENGINEER")
                .annualIncome(new BigDecimal("750000"))
                .identifierType("PAN")
                .identifierValue("ABCDE1234F")
                .build();

        UserVehicle vehicle = UserVehicle.builder()
                .id("veh-1")
                .userUuid("member-uuid-1")
                .tenantId("pg.citya")
                .vehicleNumber("PB02CD5678")
                .vehicleType("4_WHEELER")
                .build();

        when(propertyRepository.findPropertiesByUserUuids(anyList(), anyBoolean()))
                .thenReturn(Collections.singletonMap("member-uuid-1", Collections.singletonList(prop)));
        when(incomeRepository.findActiveIncomeListsByUserUuids(anyList(), anyBoolean()))
                .thenReturn(Collections.singletonMap("member-uuid-1", Collections.singletonList(income)));
        when(vehicleRepository.findVehiclesByUserUuids(anyList(), anyBoolean()))
                .thenReturn(Collections.singletonMap("member-uuid-1", Collections.singletonList(vehicle)));

        UserDocument hydratedDoc = UserDocument.builder()
                .id("doc-1")
                .filestoreId("fs-1")
                .documentType("SALE_DEED")
                .build();
        when(familyDocumentRepository.findDocumentsByIds(anyList()))
                .thenReturn(Map.of("doc-1", hydratedDoc));

        FamilyMember member = FamilyMember.builder().id("m-1").memberId("MEM-1").userUuid("member-uuid-1").build();
        Family family = Family.builder()
                .familyId("FAM-1")
                .tenantId("pg.citya")
                .members(List.of(member))
                .build();

        service.enrichFamilyMemberAssets(List.of(family), requestInfo);

        assertNotNull(member.getProperties());
        assertEquals(1, member.getProperties().size());
        assertEquals("PT-101", member.getProperties().get(0).getUrbanPropertyDetail().getUpyogPropertyId());
        assertEquals("fs-1", member.getProperties().get(0).getDocument().getFilestoreId());

        assertNotNull(member.getIncomes());
        assertEquals(1, member.getIncomes().size());
        assertEquals("ENGINEER", member.getIncomes().get(0).getSourceOfIncome());

        assertNotNull(member.getVehicles());
        assertEquals(1, member.getVehicles().size());
        assertEquals("PB02CD5678", member.getVehicles().get(0).getVehicleNumber());
    }

    @Test
    @DisplayName("persistMemberAssets should ignore empty member lists safely")
    void persistMemberAssets_EmptyList_NoInteractions() {
        service.persistMemberAssets(Collections.emptyList(), "pg.citya", requestInfo);
        verifyNoInteractions(propertyRepository, incomeRepository, vehicleRepository);
    }

    @Test
    @DisplayName("persistMemberAssets should consume urban consent token for new PT links")
    void persistMemberAssets_UrbanNewLink_ConsumesConsent() {
        when(propertyRepository.findUrbanPropertyId(anyString(), anyString())).thenReturn(null);
        when(urbanPropertyService.consumeConsentToken(eq("PT-55"), eq("token-abc"), anyString(), eq("pg.citya")))
                .thenReturn(true);

        org.upyog.family.web.contract.UserProperty urban = org.upyog.family.web.contract.UserProperty.builder()
                .localityType(AssetConstants.LOCALITY_TYPE_URBAN)
                .consentToken("token-abc")
                .urbanPropertyDetail(org.upyog.family.web.contract.UrbanPropertyDetail.builder()
                        .upyogPropertyId("PT-55")
                        .build())
                .build();
        FamilyMember member = FamilyMember.builder()
                .userUuid("member-uuid-1")
                .properties(Collections.singletonList(urban))
                .build();

        service.persistMemberAssets(Collections.singletonList(member), "pg.citya", requestInfo);

        verify(urbanPropertyService).consumeConsentToken(eq("PT-55"), eq("token-abc"), anyString(), eq("pg.citya"));
        verify(propertyRepository).saveProperty(any(UserProperty.class));
    }

    @Test
    @DisplayName("persistMemberAssets should reject invalid urban consent token")
    void persistMemberAssets_InvalidConsent_Throws() {
        when(propertyRepository.findUrbanPropertyId(anyString(), anyString())).thenReturn(null);
        when(urbanPropertyService.consumeConsentToken(anyString(), anyString(), anyString(), anyString()))
                .thenReturn(false);

        org.upyog.family.web.contract.UserProperty urban = org.upyog.family.web.contract.UserProperty.builder()
                .localityType(AssetConstants.LOCALITY_TYPE_URBAN)
                .consentToken("bad-token")
                .urbanPropertyDetail(org.upyog.family.web.contract.UrbanPropertyDetail.builder()
                        .upyogPropertyId("PT-99")
                        .build())
                .build();
        FamilyMember member = FamilyMember.builder()
                .userUuid("member-uuid-1")
                .properties(Collections.singletonList(urban))
                .build();

        assertThrows(CustomException.class,
                () -> service.persistMemberAssets(Collections.singletonList(member), "pg.citya", requestInfo));
    }

    @Test
    @DisplayName("enrichFamilyMemberAssets should hydrate member detail lists and death certificate filestore ids")
    void enrichFamilyMemberAssets_MemberDetailsAndDeathCert() {
        when(propertyRepository.findPropertiesByUserUuids(anyList(), anyBoolean())).thenReturn(Collections.emptyMap());
        when(incomeRepository.findActiveIncomeListsByUserUuids(anyList(), anyBoolean())).thenReturn(Collections.emptyMap());
        when(vehicleRepository.findVehiclesByUserUuids(anyList(), anyBoolean())).thenReturn(Collections.emptyMap());

        FamilyMemberBankDetail bank = FamilyMemberBankDetail.builder().accountNo("111").build();
        FamilyMemberRelationDetail rel = FamilyMemberRelationDetail.builder()
                .id("rel-1")
                .relationType("FATHER")
                .isAlive(false)
                .firstName("Ram")
                .build();
        Map<String, Object> meta = new HashMap<>();
        meta.put(FamilyConstants.META_KEY_RELATION_ID, "rel-1");
        FamilyDocument deathDoc = FamilyDocument.builder()
                .ownerType(FamilyConstants.DOC_OWNER_DEATH_CERT)
                .filestoreId("fs-death")
                .additionalDetails(meta)
                .build();

        when(memberDetailRepository.findBankDetailsByMemberIds(anyList()))
                .thenReturn(Map.of("MEM-ENRICH", Collections.singletonList(bank)));
        when(memberDetailRepository.findAgricultureLandDetailsByMemberIds(anyList())).thenReturn(Collections.emptyMap());
        when(memberDetailRepository.findEducationalDetailsByMemberIds(anyList())).thenReturn(Collections.emptyMap());
        when(memberDetailRepository.findPobDetailsByMemberIds(anyList())).thenReturn(Collections.emptyMap());
        when(memberDetailRepository.findRelationDetailsByMemberIds(anyList()))
                .thenReturn(Map.of("MEM-ENRICH", Collections.singletonList(rel)));

        FamilyMember member = FamilyMember.builder()
                .memberId("MEM-ENRICH")
                .userUuid("member-uuid-1")
                .documents(new java.util.ArrayList<>(Collections.singletonList(deathDoc)))
                .build();
        Family family = Family.builder().tenantId("pg.citya").members(List.of(member)).build();

        service.enrichFamilyMemberAssets(List.of(family), requestInfo);

        assertEquals(1, member.getBankDetails().size());
        assertEquals("fs-death", member.getRelationDetails().get(0).getDeathCertificateFilestoreId());
    }

    @Test
    @DisplayName("enrichFamilyMemberAssets should throw when member id is missing")
    void enrichFamilyMemberAssets_MissingMemberId_Throws() {
        FamilyMember member = FamilyMember.builder().userUuid("u-1").build();
        Family family = Family.builder().tenantId("pg.citya").members(List.of(member)).build();
        assertThrows(CustomException.class, () -> service.enrichFamilyMemberAssets(List.of(family), requestInfo));
    }

    @Test
    @DisplayName("enrichFamilyMemberAssets should match death cert metadata from JsonNode additionalDetails")
    void enrichFamilyMemberAssets_DeathCertJsonNodeMeta() {
        when(propertyRepository.findPropertiesByUserUuids(anyList(), anyBoolean())).thenReturn(Collections.emptyMap());
        when(incomeRepository.findActiveIncomeListsByUserUuids(anyList(), anyBoolean())).thenReturn(Collections.emptyMap());
        when(vehicleRepository.findVehiclesByUserUuids(anyList(), anyBoolean())).thenReturn(Collections.emptyMap());
        when(memberDetailRepository.findBankDetailsByMemberIds(anyList())).thenReturn(Collections.emptyMap());
        when(memberDetailRepository.findAgricultureLandDetailsByMemberIds(anyList())).thenReturn(Collections.emptyMap());
        when(memberDetailRepository.findEducationalDetailsByMemberIds(anyList())).thenReturn(Collections.emptyMap());
        when(memberDetailRepository.findPobDetailsByMemberIds(anyList())).thenReturn(Collections.emptyMap());

        FamilyMemberRelationDetail rel = FamilyMemberRelationDetail.builder()
                .relationType("SPOUSE")
                .isAlive(false)
                .firstName("Sita")
                .build();
        when(memberDetailRepository.findRelationDetailsByMemberIds(anyList()))
                .thenReturn(Map.of("MEM-2", Collections.singletonList(rel)));

        var metaNode = JsonNodeFactory.instance.objectNode();
        metaNode.put(FamilyConstants.META_KEY_RELATION_TYPE, "SPOUSE");
        FamilyDocument deathDoc = FamilyDocument.builder()
                .ownerType(FamilyConstants.DOC_OWNER_DEATH_CERT)
                .filestoreId("fs-json-death")
                .additionalDetails(metaNode)
                .build();

        FamilyMember member = FamilyMember.builder()
                .memberId("MEM-2")
                .userUuid("u-2")
                .documents(new java.util.ArrayList<>(Collections.singletonList(deathDoc)))
                .build();
        Family family = Family.builder().tenantId("pg.citya").members(List.of(member)).build();

        service.enrichFamilyMemberAssets(List.of(family), requestInfo);
        assertEquals("fs-json-death", member.getRelationDetails().get(0).getDeathCertificateFilestoreId());
    }
}
