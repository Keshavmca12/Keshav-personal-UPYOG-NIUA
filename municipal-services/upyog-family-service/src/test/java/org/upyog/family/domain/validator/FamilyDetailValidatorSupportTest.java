package org.upyog.family.domain.validator;

import org.egov.common.contract.request.RequestInfo;
import org.egov.tracer.model.CustomException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.upyog.family.domain.service.master.FamilyMasterDataService;
import org.upyog.family.persistence.repository.FileStoreClient;
import org.upyog.family.util.FamilyConstants;
import org.upyog.family.web.contract.FamilyAddressDetail;
import org.upyog.family.web.contract.FamilyDocument;
import org.upyog.family.web.contract.FamilyMember;
import org.upyog.family.web.contract.FamilyMemberEducationalDetail;
import org.upyog.family.web.contract.FamilyMemberPobDetail;
import org.upyog.family.web.contract.FamilyMemberRelationDetail;
import org.upyog.family.web.contract.UserDocument;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class FamilyDetailValidatorSupportTest {

    private FamilyMasterDataService masterDataService;
    private FileStoreClient fileStoreClient;
    private FamilyDetailValidatorSupport support;

    @BeforeEach
    void setUp() {
        masterDataService = mock(FamilyMasterDataService.class);
        fileStoreClient = mock(FileStoreClient.class);
        support = new FamilyDetailValidatorSupport(masterDataService, fileStoreClient);
    }

    @Test
    @DisplayName("validateAddressDetails static helper should reject incomplete mandatory fields")
    void validateAddressDetails_StaticMandatoryFields() {
        FamilyAddressDetail incomplete = FamilyAddressDetail.builder()
                .houseNo("1")
                .addressLine1("line")
                .city("city")
                .build();
        assertThrows(CustomException.class,
                () -> FamilyDetailValidatorSupport.validateAddressDetails(List.of(incomplete)));
    }

    @Test
    @DisplayName("validateMemberDetailsAndDocuments should reject invalid POB area type and missing education")
    void memberDetails_PobAndEducationValidation() {
        FamilyMember badPob = FamilyMember.builder()
                .pobDetails(List.of(FamilyMemberPobDetail.builder().areaType("INVALID").district("D1").build()))
                .build();
        assertThrows(CustomException.class,
                () -> support.validateMemberDetailsAndDocuments(badPob, "pg.citya", new RequestInfo()));

        FamilyMember badEdu = FamilyMember.builder()
                .educationalDetails(List.of(FamilyMemberEducationalDetail.builder().build()))
                .build();
        assertThrows(CustomException.class,
                () -> support.validateMemberDetailsAndDocuments(badEdu, "pg.citya", new RequestInfo()));
    }

    @Test
    @DisplayName("validateFamilyDocuments and validateIncomes should require filestore on attachments")
    void documents_RequireFilestoreId() {
        assertThrows(CustomException.class, () -> support.validateFamilyDocuments(
                List.of(FamilyDocument.builder().documentType("X").build()), "pg.citya"));

        when(fileStoreClient.validateFileExists(eq("pg.citya"), eq("fs-ok"))).thenReturn(true);
        support.validateFamilyDocuments(List.of(FamilyDocument.builder().filestoreId("fs-ok").build()), "pg.citya");
        verify(fileStoreClient).validateFileExists("pg.citya", "fs-ok");

        assertThrows(CustomException.class, () -> support.validateIncomes(
                List.of(org.upyog.family.web.contract.UserIncomeDetail.builder()
                        .salaryProofDocument(UserDocument.builder().build())
                        .build()),
                new RequestInfo(), "pg.citya"));
    }

    @Test
    @DisplayName("validateRelationDetails should reject invalid relation types")
    void relationDetails_InvalidType() {
        FamilyMember member = FamilyMember.builder()
                .maritalStatus("MARRIED")
                .relationDetails(List.of(FamilyMemberRelationDetail.builder()
                        .relationType("BROTHER")
                        .isAlive(true)
                        .firstName("Ravi")
                        .build()))
                .build();
        CustomException ex = assertThrows(CustomException.class,
                () -> support.validateMemberDetailsAndDocuments(member, "pg.citya", new RequestInfo()));
        assertEquals(FamilyConstants.ERROR_INVALID_REQUEST, ex.getCode());
    }

    @Test
    @DisplayName("validateAddressDetails instance method should invoke MDMS and optional filestore checks")
    void validateAddressDetails_InstanceChecks() {
        FamilyAddressDetail addr = FamilyAddressDetail.builder()
                .houseNo("10").addressLine1("Street 1").city("CityA").locality("Loc1").pincode("110001")
                .propertyOwnership("OWNED")
                .electricityConsumerSource("METERED")
                .build();
        support.validateAddressDetails(List.of(addr), new RequestInfo(), "pg.citya");
        verify(masterDataService).validateHouseholdPropertyOwnership(any(), eq("pg.citya"), eq("OWNED"));
        verify(masterDataService).validateElectricityConsumerSource(any(), eq("pg.citya"), eq("METERED"));
    }
}