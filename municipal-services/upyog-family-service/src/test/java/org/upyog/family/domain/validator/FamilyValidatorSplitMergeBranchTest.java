package org.upyog.family.domain.validator;

import org.egov.common.contract.request.RequestInfo;
import org.egov.common.contract.request.User;
import org.egov.tracer.model.CustomException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.upyog.family.domain.model.FamilyStatus;
import org.upyog.family.domain.service.master.FamilyMasterDataService;
import org.upyog.family.persistence.repository.FamilyRepository;
import org.upyog.family.persistence.repository.FileStoreClient;
import org.upyog.family.persistence.repository.UserClient;
import org.upyog.family.util.FamilyConstants;
import org.upyog.family.web.contract.Family;
import org.upyog.family.web.contract.FamilyMember;
import org.upyog.family.web.contract.FamilyMergeRequest;
import org.upyog.family.web.contract.FamilySplitRequest;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class FamilyValidatorSplitMergeBranchTest {

    @Mock private FamilyRepository familyRepository;
    @Mock private FileStoreClient fileStoreClient;
    @Mock private FamilyMasterDataService masterDataService;
    @Mock private UserClient userClient;
    @InjectMocks private FamilyValidator validator;

    private RequestInfo hofRequest;
    private Family activeParent;

    @BeforeEach
    void setUp() {
        FamilyValidator.resetCachedWorkflowEnabled();
        hofRequest = RequestInfo.builder().userInfo(User.builder().uuid("hof-uuid").build()).build();
        activeParent = Family.builder()
                .familyId("FAM-P")
                .tenantId("pg.citya")
                .status(FamilyStatus.ACTIVE)
                .headUserUuid("hof-uuid")
                .members(new ArrayList<>(Arrays.asList(
                        FamilyMember.builder().userUuid("hof-uuid").isHead(true).active(true).build(),
                        FamilyMember.builder().userUuid("son-uuid").isHead(false).active(true).build(),
                        FamilyMember.builder().userUuid("daughter-uuid").isHead(false).active(true).build()
                )))
                .build();
    }

    @Test
    @DisplayName("validateSplit succeeds for valid parent HoF and splitting subset")
    void validateSplit_ValidRequest() {
        FamilySplitRequest request = FamilySplitRequest.builder()
                .requestInfo(hofRequest)
                .tenantId("pg.citya")
                .parentFamilyId("FAM-P")
                .newFamilyHeadUserUuid("son-uuid")
                .splittingMemberUserUuids(Collections.singletonList("son-uuid"))
                .build();
        assertDoesNotThrow(() -> validator.validateSplit(request, activeParent));
    }

    @Test
    @DisplayName("validateSplit rejects inactive parent family")
    void validateSplit_InactiveParent() {
        activeParent.setStatus(FamilyStatus.INACTIVE);
        FamilySplitRequest request = FamilySplitRequest.builder()
                .requestInfo(hofRequest)
                .tenantId("pg.citya")
                .parentFamilyId("FAM-P")
                .newFamilyHeadUserUuid("son-uuid")
                .splittingMemberUserUuids(Collections.singletonList("son-uuid"))
                .build();
        CustomException ex = assertThrows(CustomException.class, () -> validator.validateSplit(request, activeParent));
        assertEquals(FamilyConstants.ERROR_INVALID_SPLIT, ex.getCode());
    }

    @Test
    @DisplayName("validateSplit rejects non-HoF caller")
    void validateSplit_UnauthorizedCaller() {
        RequestInfo other = RequestInfo.builder().userInfo(User.builder().uuid("random-user").build()).build();
        FamilySplitRequest request = FamilySplitRequest.builder()
                .requestInfo(other)
                .tenantId("pg.citya")
                .parentFamilyId("FAM-P")
                .newFamilyHeadUserUuid("son-uuid")
                .splittingMemberUserUuids(Collections.singletonList("son-uuid"))
                .build();
        assertThrows(CustomException.class, () -> validator.validateSplit(request, activeParent));
    }

    @Test
    @DisplayName("validateSplit rejects member not in parent roster")
    void validateSplit_UnknownSplittingMember() {
        FamilySplitRequest request = FamilySplitRequest.builder()
                .requestInfo(hofRequest)
                .tenantId("pg.citya")
                .parentFamilyId("FAM-P")
                .newFamilyHeadUserUuid("ghost-uuid")
                .splittingMemberUserUuids(Collections.singletonList("ghost-uuid"))
                .build();
        assertThrows(CustomException.class, () -> validator.validateSplit(request, activeParent));
    }

    @Test
    @DisplayName("validateSplit rejects when new head is not among splitting members")
    void validateSplit_NewHeadNotInSplitList() {
        FamilySplitRequest request = FamilySplitRequest.builder()
                .requestInfo(hofRequest)
                .tenantId("pg.citya")
                .parentFamilyId("FAM-P")
                .newFamilyHeadUserUuid("daughter-uuid")
                .splittingMemberUserUuids(Collections.singletonList("son-uuid"))
                .build();
        assertThrows(CustomException.class, () -> validator.validateSplit(request, activeParent));
    }

    @Test
    @DisplayName("validateSplit rejects splitting all active members")
    void validateSplit_AllMembersSplit() {
        FamilySplitRequest request = FamilySplitRequest.builder()
                .requestInfo(hofRequest)
                .tenantId("pg.citya")
                .parentFamilyId("FAM-P")
                .newFamilyHeadUserUuid("son-uuid")
                .splittingMemberUserUuids(Arrays.asList("hof-uuid", "son-uuid", "daughter-uuid"))
                .build();
        assertThrows(CustomException.class, () -> validator.validateSplit(request, activeParent));
    }

    @Test
    @DisplayName("validateMerge succeeds when caller is HoF of surviving family")
    void validateMerge_ValidRequest() {
        Family surviving = activeParent;
        Family merging = Family.builder()
                .familyId("FAM-M")
                .tenantId("pg.citya")
                .status(FamilyStatus.ACTIVE)
                .headUserUuid("merge-hof")
                .members(new ArrayList<>(Collections.singletonList(
                        FamilyMember.builder().userUuid("merge-hof").isHead(true).active(true).build())))
                .build();
        FamilyMergeRequest request = FamilyMergeRequest.builder()
                .requestInfo(hofRequest)
                .tenantId("pg.citya")
                .survivingFamilyId("FAM-P")
                .mergingFamilyId("FAM-M")
                .commonHeadUserUuid("hof-uuid")
                .build();
        assertDoesNotThrow(() -> validator.validateMerge(request, surviving, merging));
    }

    @Test
    @DisplayName("validateMerge rejects inactive merging family")
    void validateMerge_InactiveMerging() {
        Family merging = Family.builder()
                .familyId("FAM-M")
                .status(FamilyStatus.MERGED)
                .members(new ArrayList<>())
                .build();
        FamilyMergeRequest request = FamilyMergeRequest.builder()
                .requestInfo(hofRequest)
                .tenantId("pg.citya")
                .survivingFamilyId("FAM-P")
                .mergingFamilyId("FAM-M")
                .commonHeadUserUuid("hof-uuid")
                .build();
        assertThrows(CustomException.class, () -> validator.validateMerge(request, activeParent, merging));
    }

    @Test
    @DisplayName("validateMerge rejects common head not in combined roster")
    void validateMerge_InvalidCommonHead() {
        Family merging = Family.builder()
                .familyId("FAM-M")
                .status(FamilyStatus.ACTIVE)
                .headUserUuid("merge-hof")
                .members(new ArrayList<>(Collections.singletonList(
                        FamilyMember.builder().userUuid("merge-hof").active(true).build())))
                .build();
        FamilyMergeRequest request = FamilyMergeRequest.builder()
                .requestInfo(hofRequest)
                .tenantId("pg.citya")
                .survivingFamilyId("FAM-P")
                .mergingFamilyId("FAM-M")
                .commonHeadUserUuid("unknown-hof")
                .build();
        assertThrows(CustomException.class, () -> validator.validateMerge(request, activeParent, merging));
    }

    @Test
    @DisplayName("validateMerge rejects unauthorized caller")
    void validateMerge_UnauthorizedCaller() {
        Family merging = Family.builder()
                .familyId("FAM-M")
                .status(FamilyStatus.ACTIVE)
                .headUserUuid("merge-hof")
                .members(new ArrayList<>(Collections.singletonList(
                        FamilyMember.builder().userUuid("merge-hof").active(true).build())))
                .build();
        RequestInfo stranger = RequestInfo.builder().userInfo(User.builder().uuid("stranger").build()).build();
        FamilyMergeRequest request = FamilyMergeRequest.builder()
                .requestInfo(stranger)
                .tenantId("pg.citya")
                .survivingFamilyId("FAM-P")
                .mergingFamilyId("FAM-M")
                .commonHeadUserUuid("hof-uuid")
                .build();
        assertThrows(CustomException.class, () -> validator.validateMerge(request, activeParent, merging));
    }
}