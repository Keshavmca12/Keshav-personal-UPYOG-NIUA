package org.upyog.family.domain.validator;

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
import org.upyog.family.domain.service.master.FamilyMasterDataService;
import org.upyog.family.persistence.repository.FamilyRepository;
import org.upyog.family.persistence.repository.FileStoreClient;
import org.upyog.family.persistence.repository.UserClient;
import org.upyog.family.util.FamilyConstants;
import org.upyog.family.web.contract.CitizenProfile;
import org.upyog.family.web.contract.Family;
import org.upyog.family.web.contract.FamilyMember;
import org.upyog.family.web.contract.FamilyMergeRequest;
import org.upyog.family.web.contract.FamilyRequest;
import org.upyog.family.web.contract.FamilySplitRequest;
import org.upyog.family.web.contract.RuralPropertyDetail;
import org.upyog.family.web.contract.UrbanPropertyDetail;
import org.upyog.family.web.contract.UserDocument;
import org.upyog.family.web.contract.UserProperty;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class FamilyValidatorBranchCoverageTest {

    @Mock private FamilyRepository familyRepository;
    @Mock private FileStoreClient fileStoreClient;
    @Mock private FamilyMasterDataService familyMasterDataService;
    @Mock private UserClient userClient;
    @Mock private FamilyConfiguration configuration;

    private FamilyValidator validator;
    private Family parentFamily;
    private RequestInfo hofRequestInfo;

    @BeforeEach
    void setUp() {
        FamilyValidator.resetCachedWorkflowEnabled();
        validator = new FamilyValidator(familyRepository, fileStoreClient, familyMasterDataService, userClient, null, configuration);
        lenient().when(fileStoreClient.validateFileExists(anyString(), anyString())).thenReturn(true);
        lenient().when(userClient.validatePropertyConsentToken(anyString(), anyString(), any())).thenReturn(true);
        lenient().when(userClient.validateCallerIsVerified(any())).thenReturn(null);
        lenient().when(userClient.validateUserIsVerified(anyString(), any())).thenReturn(null);

        FamilyMember head = FamilyMember.builder().userUuid("hof").isHead(true).active(true).build();
        FamilyMember spouse = FamilyMember.builder().userUuid("spouse").active(true).build();
        FamilyMember child = FamilyMember.builder().userUuid("child").active(true).build();
        parentFamily = Family.builder()
                .familyId("FAM-P")
                .tenantId("pg.citya")
                .headUserUuid("hof")
                .status(FamilyStatus.ACTIVE)
                .members(new ArrayList<>(List.of(head, spouse, child)))
                .build();

        hofRequestInfo = RequestInfo.builder().userInfo(User.builder().uuid("hof").build()).build();
    }

    @Test
    void isMinorOrDependent_reflectionBranches() {
        assertFalse(bool(ReflectionTestUtils.invokeMethod(validator, "isMinorOrDependent", new Object[]{null})));
        FamilyMember dependent = FamilyMember.builder().relationshipWithHead("DEPENDENT").build();
        assertTrue(bool(ReflectionTestUtils.invokeMethod(validator, "isMinorOrDependent", dependent)));
        FamilyMember minor = FamilyMember.builder()
                .dob(System.currentTimeMillis() - (5L * 365L * 24L * 60L * 60L * 1000L))
                .build();
        assertTrue(bool(ReflectionTestUtils.invokeMethod(validator, "isMinorOrDependent", minor)));
        FamilyMember withConsent = FamilyMember.builder().consentToken("tok").build();
        assertTrue(bool(ReflectionTestUtils.invokeMethod(validator, "isMinorOrDependent", withConsent)));
        FamilyMember adult = FamilyMember.builder()
                .relationshipWithHead("SPOUSE")
                .dob(System.currentTimeMillis() - (30L * 365L * 24L * 60L * 60L * 1000L))
                .build();
        assertFalse(bool(ReflectionTestUtils.invokeMethod(validator, "isMinorOrDependent", adult)));
    }

    @Test
    void validateSplit_unauthorizedCallerAndInactiveParent() {
        FamilySplitRequest split = FamilySplitRequest.builder()
                .requestInfo(RequestInfo.builder().userInfo(User.builder().uuid("stranger").build()).build())
                .tenantId("pg.citya")
                .parentFamilyId("FAM-P")
                .newFamilyHeadUserUuid("spouse")
                .splittingMemberUserUuids(List.of("spouse"))
                .build();
        assertThrows(CustomException.class, () -> validator.validateSplit(split, parentFamily));

        parentFamily.setStatus(FamilyStatus.INACTIVE);
        assertThrows(CustomException.class, () -> validator.validateSplit(
                FamilySplitRequest.builder()
                        .requestInfo(hofRequestInfo)
                        .tenantId("pg.citya")
                        .parentFamilyId("FAM-P")
                        .newFamilyHeadUserUuid("spouse")
                        .splittingMemberUserUuids(List.of("spouse"))
                        .build(),
                parentFamily));
    }

    @Test
    void validateSplit_systemUserBypassesHofCheck() {
        parentFamily.setStatus(FamilyStatus.ACTIVE);
        FamilySplitRequest split = FamilySplitRequest.builder()
                .requestInfo(RequestInfo.builder().userInfo(User.builder().uuid(FamilyConstants.SYSTEM_USER).build()).build())
                .tenantId("pg.citya")
                .parentFamilyId("FAM-P")
                .newFamilyHeadUserUuid("spouse")
                .splittingMemberUserUuids(List.of("spouse"))
                .build();
        assertDoesNotThrow(() -> validator.validateSplit(split, parentFamily));
    }

    @Test
    void validateMerge_unauthorizedAndInvalidCommonHead() {
        Family merging = Family.builder()
                .familyId("FAM-M")
                .tenantId("pg.citya")
                .headUserUuid("other-hof")
                .status(FamilyStatus.ACTIVE)
                .members(List.of(FamilyMember.builder().userUuid("other-hof").active(true).build()))
                .build();
        FamilyMergeRequest unauthorizedMerge = FamilyMergeRequest.builder()
                .requestInfo(RequestInfo.builder().userInfo(User.builder().uuid("nobody").build()).build())
                .tenantId("pg.citya")
                .survivingFamilyId("FAM-P")
                .mergingFamilyId("FAM-M")
                .commonHeadUserUuid("hof")
                .build();
        assertThrows(CustomException.class, () -> validator.validateMerge(unauthorizedMerge, parentFamily, merging));

        FamilyMergeRequest badHeadMerge = FamilyMergeRequest.builder()
                .requestInfo(RequestInfo.builder().userInfo(User.builder().uuid("hof").build()).build())
                .tenantId("pg.citya")
                .survivingFamilyId("FAM-P")
                .mergingFamilyId("FAM-M")
                .commonHeadUserUuid("missing-head")
                .build();
        assertThrows(CustomException.class, () -> validator.validateMerge(badHeadMerge, parentFamily, merging));
    }

    @Test
    void validateMemberProperties_ruralUrbanAndInvalidLocality() {
        FamilyRequest req = FamilyRequest.builder().requestInfo(hofRequestInfo).build();
        FamilyMember member = FamilyMember.builder().userUuid("hof").build();

        UserProperty rural = UserProperty.builder()
                .localityType("RURAL")
                .ownershipType("INDIVIDUAL")
                .ruralPropertyDetail(RuralPropertyDetail.builder().gramPanchayat("GP").villageName("V").surveyNumber("S1").build())
                .build();
        member.setProperties(List.of(rural));
        assertDoesNotThrow(() -> ReflectionTestUtils.invokeMethod(validator, "validateMemberProperties",
                member, req, "pg.citya", new java.util.HashSet<String>()));

        UserProperty urbanMissingConsent = UserProperty.builder()
                .localityType("URBAN")
                .ownershipType("INDIVIDUAL")
                .urbanPropertyDetail(UrbanPropertyDetail.builder().upyogPropertyId("PT-1").build())
                .build();
        member.setProperties(List.of(urbanMissingConsent));
        assertThrows(CustomException.class, () -> ReflectionTestUtils.invokeMethod(validator, "validateMemberProperties",
                member, req, "pg.citya", new java.util.HashSet<String>()));

        UserProperty badLocality = UserProperty.builder().localityType("SUBURB").ownershipType("X").build();
        member.setProperties(List.of(badLocality));
        assertThrows(CustomException.class, () -> ReflectionTestUtils.invokeMethod(validator, "validateMemberProperties",
                member, req, "pg.citya", new java.util.HashSet<String>()));
    }

    @Test
    void validateCitizenDetails_andUserDocument_viaReflection() {
        FamilyRequest req = FamilyRequest.builder().requestInfo(hofRequestInfo).build();
        FamilyMember noDetails = FamilyMember.builder().build();
        assertDoesNotThrow(() -> ReflectionTestUtils.invokeMethod(validator, "validateCitizenDetails", noDetails, req, "pg.citya"));

        FamilyMember withCaste = FamilyMember.builder()
                .citizenDetails(CitizenProfile.builder()
                        .caste("OBC")
                        .documents(List.of(UserDocument.builder().filestoreId("fs-1").build()))
                        .build())
                .build();
        assertDoesNotThrow(() -> ReflectionTestUtils.invokeMethod(validator, "validateCitizenDetails", withCaste, req, "pg.citya"));

        when(fileStoreClient.validateFileExists("pg.citya", "bad")).thenReturn(false);
        assertThrows(CustomException.class, () -> ReflectionTestUtils.invokeMethod(validator, "validateUserDocument",
                "pg.citya", UserDocument.builder().filestoreId("bad").build()));
    }

    @Test
    void validateCreate_residencePropertyLinkageMismatch() {
        FamilyMember head = FamilyMember.builder().userUuid("hof").isHead(true).relationshipWithHead("SELF").build();
        Family family = Family.builder()
                .tenantId("pg.citya")
                .headUserUuid("hof")
                .familyAddressPropertyId("UNKNOWN-PT")
                .members(new ArrayList<>(List.of(head)))
                .build();
        head.setProperties(List.of(UserProperty.builder()
                .localityType("RURAL")
                .ownershipType("INDIVIDUAL")
                .ruralPropertyDetail(RuralPropertyDetail.builder().gramPanchayat("G").villageName("V").propertyId("R-1").build())
                .build()));
        FamilyRequest createReq = FamilyRequest.builder().requestInfo(hofRequestInfo).family(family).build();
        when(familyRepository.findActiveFamilyIdsByMemberUuid(anyString())).thenReturn(Collections.emptyList());
        when(configuration.getMemberVerificationMandatoryForAll()).thenReturn(false);

        assertThrows(CustomException.class, () -> validator.validateCreate(createReq));
    }

    private static boolean bool(Object result) {
        return Boolean.TRUE.equals(result);
    }
}