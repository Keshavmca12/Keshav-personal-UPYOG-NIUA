package org.upyog.family.domain.validator;

import org.egov.common.contract.request.RequestInfo;
import org.egov.tracer.model.CustomException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.upyog.family.domain.service.master.FamilyMasterDataService;
import org.upyog.family.persistence.repository.FileStoreClient;
import org.upyog.family.util.AssetConstants;
import org.upyog.family.util.FamilyConstants;
import org.upyog.family.web.contract.FamilyAddressDetail;
import org.upyog.family.web.contract.FamilyDocument;
import org.upyog.family.web.contract.FamilyMember;
import org.upyog.family.web.contract.FamilyMemberAgricultureLandDetail;
import org.upyog.family.web.contract.FamilyMemberEducationalDetail;
import org.upyog.family.web.contract.FamilyMemberPobDetail;
import org.upyog.family.web.contract.FamilyMemberRelationDetail;
import org.upyog.family.web.contract.UserDocument;
import org.upyog.family.web.contract.UserIncomeDetail;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class FamilyDetailValidatorSupportBranchCoverageTest {

    @Mock private FamilyMasterDataService masterDataService;
    @Mock private FileStoreClient fileStoreClient;

    private FamilyDetailValidatorSupport support;
    private RequestInfo requestInfo;

    @BeforeEach
    void setUp() {
        support = new FamilyDetailValidatorSupport(masterDataService, fileStoreClient);
        requestInfo = new RequestInfo();
        when(fileStoreClient.validateFileExists(anyString(), anyString())).thenReturn(true);
    }

    @Test
    @DisplayName("static validateAddressDetails rejects incomplete mandatory fields")
    void validateAddressDetails_Static_MandatoryFields() {
        FamilyAddressDetail addr = FamilyAddressDetail.builder().houseNo("1").build();
        assertThrows(CustomException.class,
                () -> FamilyDetailValidatorSupport.validateAddressDetails(Collections.singletonList(addr)));
    }

    @Test
    @DisplayName("validateAddressDetails invokes MDMS and optional filestore checks")
    void validateAddressDetails_WithMdmsAndFiles() {
        FamilyAddressDetail addr = FamilyAddressDetail.builder()
                .houseNo("12")
                .addressLine1("Street 1")
                .city("City")
                .locality("Loc")
                .pincode("110001")
                .propertyOwnership("OWNED")
                .electricityConsumerSource("METER")
                .electricityBillFilestoreId("fs-elec")
                .addressProofFilestoreId("fs-addr")
                .build();
        assertDoesNotThrow(() -> support.validateAddressDetails(Collections.singletonList(addr), requestInfo, "pg.citya"));
        verify(masterDataService).validateHouseholdPropertyOwnership(any(), eq("pg.citya"), eq("OWNED"));
    }

    @Test
    @DisplayName("validateIncomes rejects non-positive annual income")
    void validateIncomes_NonPositiveAmount() {
        UserIncomeDetail income = UserIncomeDetail.builder().annualIncome(BigDecimal.ZERO).build();
        assertThrows(CustomException.class,
                () -> support.validateIncomes(Collections.singletonList(income), requestInfo, "pg.citya"));
    }

    @Test
    @DisplayName("validateIncomes skips MDMS for unemployed source")
    void validateIncomes_UnemployedSkipsMdms() {
        UserIncomeDetail income = UserIncomeDetail.builder()
                .sourceOfIncome(AssetConstants.SOURCE_UNEMPLOYED)
                .build();
        assertDoesNotThrow(() -> support.validateIncomes(Collections.singletonList(income), requestInfo, "pg.citya"));
    }

    @Test
    @DisplayName("validateMemberDetails rejects invalid voter id format")
    void validateMemberDetails_InvalidVoterId() {
        FamilyMember member = FamilyMember.builder().voterIdNumber("bad-format").build();
        assertThrows(CustomException.class,
                () -> support.validateMemberDetailsAndDocuments(member, "pg.citya", requestInfo));
    }

    @Test
    @DisplayName("validateMemberDetails normalizes valid voter id to uppercase")
    void validateMemberDetails_ValidVoterId() {
        FamilyMember member = FamilyMember.builder().voterIdNumber("xyz1234567").build();
        assertDoesNotThrow(() -> support.validateMemberDetailsAndDocuments(member, "pg.citya", requestInfo));
        assertEquals("XYZ1234567", member.getVoterIdNumber());
    }

    @Test
    @DisplayName("validateMemberDetails requires education qualification when list present")
    void validateMemberDetails_MissingEducationQualification() {
        FamilyMember member = FamilyMember.builder()
                .educationalDetails(Collections.singletonList(FamilyMemberEducationalDetail.builder().build()))
                .build();
        assertThrows(CustomException.class,
                () -> support.validateMemberDetailsAndDocuments(member, "pg.citya", requestInfo));
    }

    @Test
    @DisplayName("validateMemberDetails rejects invalid place-of-birth area type")
    void validateMemberDetails_InvalidPobArea() {
        FamilyMember member = FamilyMember.builder()
                .pobDetails(Collections.singletonList(FamilyMemberPobDetail.builder()
                        .areaType("SUBURB")
                        .district("D1")
                        .build()))
                .build();
        assertThrows(CustomException.class,
                () -> support.validateMemberDetailsAndDocuments(member, "pg.citya", requestInfo));
    }

    @Test
    @DisplayName("validateMemberDetails strips empty spouse stub when divorced")
    void validateMemberDetails_RemovesEmptySpouseWhenDivorced() {
        FamilyMember member = FamilyMember.builder()
                .maritalStatus(FamilyConstants.MARITAL_STATUS_DIVORCED)
                .relationDetails(new ArrayList<>(Collections.singletonList(FamilyMemberRelationDetail.builder()
                        .relationType(FamilyConstants.RELATION_SPOUSE)
                        .build())))
                .build();
        assertDoesNotThrow(() -> support.validateMemberDetailsAndDocuments(member, "pg.citya", requestInfo));
        assertEquals(0, member.getRelationDetails().size());
    }

    @Test
    @DisplayName("validateMemberDetails validates relation aadhaar format")
    void validateMemberDetails_InvalidRelationAadhaar() {
        FamilyMember member = FamilyMember.builder()
                .relationDetails(Collections.singletonList(FamilyMemberRelationDetail.builder()
                        .relationType(FamilyConstants.RELATION_FATHER)
                        .isAlive(true)
                        .firstName("Ram")
                        .aadhaarNumber("1234")
                        .build()))
                .build();
        assertThrows(CustomException.class,
                () -> support.validateMemberDetailsAndDocuments(member, "pg.citya", requestInfo));
    }

    @Test
    @DisplayName("validateFamilyDocuments rejects blank filestore id")
    void validateFamilyDocuments_BlankFilestore() {
        assertThrows(CustomException.class,
                () -> support.validateFamilyDocuments(Collections.singletonList(FamilyDocument.builder().build()), "pg.citya"));
    }

    @Test
    @DisplayName("validateIncomes validates attached salary proof document")
    void validateIncomes_SalaryProofRequiresFilestore() {
        UserIncomeDetail income = UserIncomeDetail.builder()
                .sourceOfIncome("SALARIED")
                .annualIncome(BigDecimal.TEN)
                .salaryProofDocument(UserDocument.builder().build())
                .build();
        assertThrows(CustomException.class,
                () -> support.validateIncomes(Collections.singletonList(income), requestInfo, "pg.citya"));
    }

    @Test
    @DisplayName("validateMemberDetails validates agriculture land MDMS codes")
    void validateMemberDetails_AgricultureLand() {
        FamilyMember member = FamilyMember.builder()
                .agricultureLandDetails(Collections.singletonList(FamilyMemberAgricultureLandDetail.builder()
                        .landUnit("ACRE")
                        .district("DIST-1")
                        .build()))
                .build();
        assertDoesNotThrow(() -> support.validateMemberDetailsAndDocuments(member, "pg.citya", requestInfo));
        verify(masterDataService).validateLandUnit(any(), eq("pg.citya"), eq("ACRE"));
    }
}