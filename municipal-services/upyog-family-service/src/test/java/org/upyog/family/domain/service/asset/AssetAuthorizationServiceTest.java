package org.upyog.family.domain.service.asset;

import org.egov.common.contract.request.RequestInfo;
import org.egov.common.contract.request.Role;
import org.egov.common.contract.request.User;
import org.egov.tracer.model.CustomException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.upyog.family.config.FamilyConfiguration;
import org.upyog.family.persistence.repository.FamilyDocumentRepository;
import org.upyog.family.persistence.repository.FamilyRepository;
import org.upyog.family.persistence.repository.UserClient;
import org.upyog.family.util.AssetConstants;
import org.upyog.family.web.contract.CitizenProfile;
import org.upyog.family.web.contract.Family;
import org.upyog.family.web.contract.FamilyMember;
import org.upyog.family.web.contract.FamilySearchCriteria;
import org.upyog.family.web.contract.UserDocument;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.when;

/**
 * Unit tests verifying role-based and tenant-scoped access enforcement in {@link AssetAuthorizationService}.
 */
@ExtendWith(MockitoExtension.class)
class AssetAuthorizationServiceTest {

    @Mock
    private UserClient userClient;

    @Mock
    private FamilyRepository familyRepository;

    @Mock
    private FamilyDocumentRepository familyDocumentRepository;

    private AssetAuthorizationService authService;

    @BeforeEach
    void setUp() {
        FamilyConfiguration config = FamilyConfiguration.builder()
                .stateLevelTenantId("pg")
                .assetPrivilegedRoles("FAMILY_APPROVER,SUPERUSER,ADMIN")
                .build();
        authService = new AssetAuthorizationService(userClient, familyRepository, config);
    }

    @Test
    @DisplayName("EMPLOYEE user without configured asset privileged role is denied cross-user access")
    void validateAssetAccess_EmployeeWithoutPrivilegedRole_Denied() {
        RequestInfo empWithoutRole = RequestInfo.builder()
                .userInfo(User.builder()
                        .uuid("emp-1")
                        .type("EMPLOYEE")
                        .tenantId("pg.citya")
                        .roles(Collections.singletonList(Role.builder().code("GRO").build()))
                        .build())
                .build();

        assertFalse(authService.isPrivilegedCaller(empWithoutRole));
        CustomException ex = assertThrows(CustomException.class, () ->
                authService.validateAssetAccess("emp-1", "citizen-1", "pg.citya", empWithoutRole));
        assertEquals(AssetConstants.ERROR_UNAUTHORIZED_ACCESS, ex.getCode());
    }

    @Test
    @DisplayName("Privileged employee from different ULB tenant is denied cross-tenant access")
    void validateAssetAccess_PrivilegedEmployeeCrossTenant_Denied() {
        RequestInfo crossTenantEmp = RequestInfo.builder()
                .userInfo(User.builder()
                        .uuid("emp-admin")
                        .type("EMPLOYEE")
                        .tenantId("pg.cityb")
                        .roles(Collections.singletonList(Role.builder().code("ADMIN").build()))
                        .build())
                .build();

        assertTrue(authService.isPrivilegedCaller(crossTenantEmp));
        CustomException ex = assertThrows(CustomException.class, () ->
                authService.validateAssetAccess("emp-admin", "citizen-1", "pg.citya", crossTenantEmp));
        assertEquals(AssetConstants.ERROR_UNAUTHORIZED_ACCESS, ex.getCode());
    }

    @Test
    @DisplayName("Privileged employee in matching tenant or state tenant is allowed")
    void validateAssetAccess_PrivilegedEmployeeSameOrStateTenant_Allowed() {
        RequestInfo sameTenantEmp = RequestInfo.builder()
                .userInfo(User.builder()
                        .uuid("emp-admin")
                        .type("EMPLOYEE")
                        .tenantId("pg.citya")
                        .roles(Collections.singletonList(Role.builder().code("ADMIN").build()))
                        .build())
                .build();
        RequestInfo stateTenantEmp = RequestInfo.builder()
                .userInfo(User.builder()
                        .uuid("state-admin")
                        .type("EMPLOYEE")
                        .tenantId("pg")
                        .roles(Collections.singletonList(Role.builder().code("SUPERUSER").build()))
                        .build())
                .build();

        assertDoesNotThrow(() -> authService.validateAssetAccess("emp-admin", "citizen-1", "pg.citya", sameTenantEmp));
        assertDoesNotThrow(() -> authService.validateAssetAccess("state-admin", "citizen-1", "pg.citya", stateTenantEmp));
    }

    @Test
    @DisplayName("Head of Family should access active member assets in same household")
    void validateAssetAccess_HeadOfFamilyMember_Allowed() {
        RequestInfo hof = RequestInfo.builder()
                .userInfo(User.builder().uuid("hof-uuid").type("CITIZEN").tenantId("pg.citya").build())
                .build();
        Family family = Family.builder()
                .headUserUuid("hof-uuid")
                .members(List.of(FamilyMember.builder().userUuid("child-uuid").active(true).build()))
                .build();
        when(familyRepository.search(any(FamilySearchCriteria.class))).thenReturn(List.of(family));

        assertDoesNotThrow(() -> authService.validateAssetAccess("hof-uuid", "child-uuid", "pg.citya", hof));
        assertTrue(authService.isAuthorizedToViewAssets("child-uuid", "pg.citya", hof));
    }

    @Test
    @DisplayName("persistAssetDocument should stamp server-side id and metadata")
    void persistAssetDocument_StampsMetadata() {
        authService = new AssetAuthorizationService(userClient, familyRepository, FamilyConfiguration.builder().build(), familyDocumentRepository);
        UserDocument doc = UserDocument.builder().filestoreId("fs-1").documentType("RC").userId(9L).build();
        String id = authService.persistAssetDocument(doc, "citizen-1", "pg.citya",
                AssetConstants.DOC_REF_TYPE_VEHICLE_RC, "veh-1", "actor-1", RequestInfo.builder().build());
        assertNotNull(id);
        assertEquals(id, doc.getId());
        assertEquals("veh-1", doc.getReferenceId());
        assertEquals(AssetConstants.DOC_REF_TYPE_VEHICLE_RC, doc.getReferenceType());
        assertNotNull(doc.getAdditionalDetails());
    }

    @Test
    @DisplayName("validateCitizenExists should resolve profile from user client")
    void validateCitizenExists_Success() {
        when(userClient.searchUsersByUuids(anyList(), any()))
                .thenReturn(Map.of("citizen-1", CitizenProfile.builder().uuid("citizen-1").name("Citizen").build()));
        CitizenProfile profile = authService.validateCitizenExists("citizen-1", RequestInfo.builder().build());
        assertEquals("Citizen", profile.getName());
    }

    @Test
    @DisplayName("scopeSearchCriteria should auto-scope citizen searches to caller UUID")
    void scopeSearchCriteria_CitizenAutoScope() {
        RequestInfo citizen = RequestInfo.builder()
                .userInfo(User.builder().uuid("self-uuid").type("CITIZEN").tenantId("pg.citya").build())
                .build();
        AtomicReference<String> scoped = new AtomicReference<>();
        authService.scopeSearchCriteria("self-uuid", null, null, "pg.citya", citizen, scoped::set);
        assertEquals("self-uuid", scoped.get());
    }

    @Test
    @DisplayName("searchAssetDocumentsByIds should delegate to document repository")
    void searchAssetDocumentsByIds_Delegates() {
        authService = new AssetAuthorizationService(userClient, familyRepository, FamilyConfiguration.builder().build(), familyDocumentRepository);
        when(familyDocumentRepository.findDocumentsByIds(anyList()))
                .thenReturn(Map.of("d1", UserDocument.builder().id("d1").filestoreId("fs").build()));
        Map<String, UserDocument> docs = authService.searchAssetDocumentsByIds(List.of("d1"));
        assertEquals(1, docs.size());
    }
}
