package org.egov.nationaldashboardingest.support;

import org.egov.common.contract.request.RequestInfo;
import org.egov.common.contract.request.Role;
import org.egov.common.contract.request.User;
import org.egov.nationaldashboardingest.web.models.Data;
import org.egov.nationaldashboardingest.web.models.IngestRequest;
import org.egov.nationaldashboardingest.web.models.MasterData;
import org.egov.nationaldashboardingest.web.models.MasterDataRequest;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Shared fixtures for ingest validator and service unit tests.
 */
public final class IngestTestFixtures {

    public static final String SUPER_UUID = "b3177c56-a9f2-4b59-a00c-9e9c38b5f28f";
    public static final String PUNJAB_UUID = "3c9e3f73-6345-4c5d-803b-67c0ec09eaff";

    private IngestTestFixtures() {
    }

    public static RequestInfo requestInfoWithUuid(String uuid, String tenantId) {
        User user = User.builder()
                .uuid(uuid)
                .tenantId(tenantId)
                .roles(Collections.singletonList(Role.builder().code("EMPLOYEE").build()))
                .build();
        return RequestInfo.builder()
                .apiId("national-dashboard")
                .ver("1.0")
                .ts(System.currentTimeMillis())
                .msgId("msg-1")
                .userInfo(user)
                .build();
    }

    public static Map<String, String> nationalDashboardUsers() {
        Map<String, String> map = new HashMap<>();
        map.put("SUPERUUID", SUPER_UUID);
        map.put("Punjab", PUNJAB_UUID);
        map.put("PG", SUPER_UUID);
        return map;
    }

    public static Data validCommonData() {
        HashMap<String, Object> metrics = new HashMap<>();
        metrics.put("onboardedUlbsCount", 5);
        metrics.put("totalCitizensCount", 100);
        metrics.put("slaAchievement", 90);
        metrics.put("status", "live");
        metrics.put("totalLiveUlbsCount", 4);
        metrics.put("totalUlbCount", 10);
        metrics.put("liveUlbsCount", List.of(Map.of(
                "groupBy", "serviceModuleCode",
                "buckets", List.of(Map.of("name", "PGR", "value", 2))
        )));

        return Data.builder()
                .date("01-01-2020")
                .module("COMMON")
                .ward("Ward-One")
                .ulb("pg.citya")
                .region("RegionA")
                .state("Punjab")
                .metrics(metrics)
                .build();
    }

    public static IngestRequest ingestRequest(Data data, RequestInfo requestInfo) {
        return IngestRequest.builder()
                .requestInfo(requestInfo)
                .ingestData(List.of(data))
                .build();
    }

    public static MasterData validMasterData() {
        HashMap<String, Object> metrics = new HashMap<>();
        metrics.put("snoForMunicipalCorporation", "1");
        metrics.put("ulbName", "CityA");
        metrics.put("date", "01-01-2020");
        metrics.put("budgetProposedForMunicipalCorporation", 1000);
        metrics.put("StateGDP", 200);
        metrics.put("statePopulation", 300);
        metrics.put("stateHousehold", 400);
        metrics.put("noOfProperties", 500);

        return MasterData.builder()
                .module("PT")
                .region("RegionA")
                .state("Punjab")
                .ulb("pg.citya")
                .financialYear("2020-21")
                .metrics(metrics)
                .build();
    }

    public static MasterDataRequest masterDataRequest(MasterData masterData, RequestInfo requestInfo) {
        return MasterDataRequest.builder()
                .masterData(masterData)
                .requestInfo(requestInfo)
                .build();
    }

    public static Map<String, Map<String, String>> moduleFieldsMappingCommon() {
        Map<String, String> commonFields = Map.of(
                "onboardedUlbsCount", "NUMBER",
                "totalCitizensCount", "NUMBER",
                "slaAchievement", "NUMBER",
                "status", "STRING",
                "totalLiveUlbsCount", "NUMBER",
                "totalUlbCount", "NUMBER",
                "liveUlbsCount", "array::NUMBER"
        );
        Map<String, Map<String, String>> mapping = new HashMap<>();
        mapping.put("COMMON", new HashMap<>(commonFields));
        return mapping;
    }

    public static Map<String, List<String>> groupByMappingCommon() {
        return Map.of("COMMON", List.of("serviceModuleCode"));
    }
}