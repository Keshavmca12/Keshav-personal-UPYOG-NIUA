package org.upyog.family.util;

import org.egov.common.contract.request.RequestInfo;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.upyog.family.persistence.repository.UserClient;
import org.upyog.family.web.contract.CitizenProfile;
import org.upyog.family.web.contract.Family;
import org.upyog.family.web.contract.FamilyMember;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CitizenProfileEnricherTest {

    @Mock
    private UserClient userClient;

    private final RequestInfo requestInfo = RequestInfo.builder().build();

    @Test
    @DisplayName("enrichFamilies should no-op on null or empty input")
    void enrichFamilies_EmptyInput() {
        CitizenProfileEnricher.enrichFamilies(null, userClient, "pg.citya", requestInfo, false);
        CitizenProfileEnricher.enrichFamilies(Collections.emptyList(), userClient, "pg.citya", requestInfo, false);
        verify(userClient, never()).searchUsersByUuids(any(), any());
    }

    @Test
    @DisplayName("enrichFamilies full mode should use searchFullProfilesByUuids with basic fallback")
    void enrichFamilies_FullModeWithFallback() {
        FamilyMember member = FamilyMember.builder().userUuid("m-1").build();
        Family family = Family.builder()
                .tenantId("pg.citya")
                .headUserUuid("hof-1")
                .members(new ArrayList<>(List.of(member)))
                .build();

        when(userClient.searchFullProfilesByUuids(any(), eq("pg.citya"), eq(requestInfo)))
                .thenReturn(Collections.emptyMap());
        when(userClient.searchUsersByUuids(any(), eq(requestInfo)))
                .thenReturn(Map.of(
                        "m-1", CitizenProfile.builder().uuid("m-1").name("Member One").build(),
                        "hof-1", CitizenProfile.builder().uuid("hof-1").name("Head One").build()
                ));

        CitizenProfileEnricher.enrichFamilies(List.of(family), userClient, null, requestInfo, true);

        assertEquals("Member One", member.getName());
        assertEquals("Head One", family.getHeadName());
        verify(userClient).searchFullProfilesByUuids(any(), eq("pg.citya"), eq(requestInfo));
        verify(userClient).searchUsersByUuids(any(), eq(requestInfo));
    }

    @Test
    @DisplayName("syncMemberProfiles should push citizenDetails back to user service")
    void syncMemberProfiles_UpdatesUserClient() {
        FamilyMember member = FamilyMember.builder()
                .userUuid("u-1")
                .tenantId("pg.citya")
                .photo("photo-1")
                .citizenDetails(CitizenProfile.builder().name("Asha").emailId("a@example.com").build())
                .build();

        CitizenProfileEnricher.syncMemberProfiles(List.of(member), userClient, "pg.citya", requestInfo);

        verify(userClient).updateCitizenProfile(
                org.mockito.ArgumentMatchers.argThat(p -> "u-1".equals(p.getUuid()) && "photo-1".equals(p.getPhoto())),
                eq("pg.citya"),
                eq(requestInfo));
    }

    @Test
    @DisplayName("resolveProfilesByUuids should return empty map when client or UUID list missing")
    void resolveProfilesByUuids_Guards() {
        assertTrue(CitizenProfileEnricher.resolveProfilesByUuids(null, List.of("a"), "pg.citya", requestInfo, false).isEmpty());
        assertTrue(CitizenProfileEnricher.resolveProfilesByUuids(userClient, null, "pg.citya", requestInfo, false).isEmpty());
    }
}