package org.upyog.family.util;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.upyog.family.web.contract.AuditDetails;
import org.upyog.family.web.contract.Family;
import org.upyog.family.web.contract.FamilyAddressDetail;
import org.upyog.family.web.contract.FamilyDocument;
import org.upyog.family.web.contract.FamilyMember;
import org.upyog.family.web.contract.FamilyMemberAgricultureLandDetail;
import org.upyog.family.web.contract.FamilyMemberBankDetail;
import org.upyog.family.web.contract.FamilyMemberRelationDetail;

import java.util.ArrayList;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FamilyDetailEnricherTest {

    @Test
    @DisplayName("enrichFamilyAddressDetails should stamp ids, familyId, and audit")
    void enrichFamilyAddressDetails() {
        FamilyAddressDetail addr = FamilyAddressDetail.builder().houseNo("1").build();
        Family family = Family.builder().addressDetails(new ArrayList<>(java.util.List.of(addr))).build();
        AuditDetails audit = AuditDetails.builder().createdBy("sys").build();

        FamilyDetailEnricher.enrichFamilyAddressDetails(family, "FAM-1", audit);

        assertNotNull(addr.getId());
        assertEquals("FAM-1", addr.getFamilyId());
        assertEquals(audit, addr.getAuditDetails());
    }

    @Test
    @DisplayName("enrichMemberChildLists should stamp bank/relation docs and dedupe death cert documents")
    void enrichMemberChildLists_StampAndDedupeDocuments() {
        FamilyMember member = FamilyMember.builder()
                .userUuid("u-1")
                .memberId("MEM-1")
                .bankDetails(new ArrayList<>(java.util.List.of(FamilyMemberBankDetail.builder().accountNo("123").build())))
                .relationDetails(new ArrayList<>(java.util.List.of(FamilyMemberRelationDetail.builder()
                        .relationType("SPOUSE")
                        .isAlive(false)
                        .firstName("X")
                        .deathCertificateFilestoreId("fs-death")
                        .build())))
                .voterIdDocFilestoreId("fs-voter")
                .build();

        FamilyDetailEnricher.enrichMemberChildLists(member, "pg.citya", null);

        assertEquals("MEM-1", member.getBankDetails().get(0).getMemberId());
        assertNotNull(member.getBankDetails().get(0).getId());
        assertEquals(2, member.getDocuments().size());
        assertTrue(member.getDocuments().stream().anyMatch(d -> FamilyConstants.DOC_OWNER_DEATH_CERT.equals(d.getOwnerType())));

        FamilyDetailEnricher.enrichMemberChildLists(member, "pg.citya", null);
        assertEquals(2, member.getDocuments().size());
    }

    @Test
    @DisplayName("enrichDocument should apply defaults for owner type and active flag")
    void enrichDocument_Defaults() {
        FamilyDocument doc = FamilyDocument.builder().filestoreId("fs-1").build();
        FamilyDetailEnricher.enrichDocument(doc, "MEM-2", FamilyConstants.DOC_OWNER_FAMILY_MEMBER, "pg.citya", null);
        assertNotNull(doc.getId());
        assertEquals("MEM-2", doc.getOwnerId());
        assertEquals(FamilyConstants.DOC_OWNER_FAMILY_MEMBER, doc.getOwnerType());
        assertEquals("pg.citya", doc.getTenantId());
        assertTrue(doc.getActive());
    }

    @Test
    @DisplayName("enrichMemberChildLists stamps assets and detail lists")
    void enrichMemberChildLists_FullMember() {
        AuditDetails audit = AuditDetails.builder().createdBy("sys").build();
        FamilyMember member = FamilyMember.builder()
                .userUuid("u-2")
                .id("row-id")
                .properties(new ArrayList<>(java.util.List.of(
                        org.upyog.family.web.contract.UserProperty.builder().build())))
                .incomes(new ArrayList<>(java.util.List.of(
                        org.upyog.family.web.contract.UserIncomeDetail.builder().build())))
                .vehicles(new ArrayList<>(java.util.List.of(
                        org.upyog.family.web.contract.UserVehicleDetail.builder().build())))
                .educationalDetails(new ArrayList<>(java.util.List.of(
                        org.upyog.family.web.contract.FamilyMemberEducationalDetail.builder().educationQualification("GRAD").build())))
                .agricultureLandDetails(new ArrayList<>(java.util.List.of(
                        FamilyMemberAgricultureLandDetail.builder().ownsAgriculturalLand(true).landUnit("ACRE").build())))
                .pobDetails(new ArrayList<>(java.util.List.of(
                        org.upyog.family.web.contract.FamilyMemberPobDetail.builder().city("X").build())))
                .divyangDocFilestoreId("fs-divyang")
                .documents(new ArrayList<>(java.util.List.of(FamilyDocument.builder().filestoreId("fs-member").build())))
                .build();

        FamilyDetailEnricher.enrichMemberChildLists(member, "pg.citya", audit);

        assertEquals("pg.citya", member.getProperties().get(0).getTenantId());
        assertEquals("u-2", member.getProperties().get(0).getUserUuid());
        assertNotNull(member.getEducationalDetails().get(0).getId());
        assertTrue(member.getDocuments().stream().anyMatch(d -> FamilyConstants.DOC_OWNER_DIVYANG_CERT.equals(d.getOwnerType())));
    }

    @Test
    @DisplayName("enrichFamilyAddressDetails no-ops on null family or addresses")
    void enrichFamilyAddressDetails_NullSafe() {
        FamilyDetailEnricher.enrichFamilyAddressDetails(null, "FAM", null);
        FamilyDetailEnricher.enrichFamilyAddressDetails(Family.builder().build(), "FAM", null);
    }
}