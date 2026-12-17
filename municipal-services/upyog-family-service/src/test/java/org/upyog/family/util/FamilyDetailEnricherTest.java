package org.upyog.family.util;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.upyog.family.web.contract.AuditDetails;
import org.upyog.family.web.contract.Family;
import org.upyog.family.web.contract.FamilyAddressDetail;
import org.upyog.family.web.contract.FamilyDocument;
import org.upyog.family.web.contract.FamilyMember;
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
}