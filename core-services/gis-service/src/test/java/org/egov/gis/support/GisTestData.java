package org.egov.gis.support;

import org.egov.common.contract.request.RequestInfo;
import org.egov.common.contract.request.User;
import org.egov.gis.models.Entity;
import org.egov.gis.models.GisRequest;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class GisTestData {

    private GisTestData() {
    }

    public static RequestInfo requestInfo() {
        RequestInfo requestInfo = new RequestInfo();
        requestInfo.setApiId("gis-tests");
        requestInfo.setMsgId("msg-1");
        requestInfo.setAuthToken("token");
        User user = new User();
        user.setUuid("user-1");
        requestInfo.setUserInfo(user);
        return requestInfo;
    }

    public static GisRequest gisRequest() {
        return GisRequest.builder()
                .requestInfo(requestInfo())
                .tenantId("pb.amritsar")
                .businessService("PT")
                .fromDate(1L)
                .toDate(2L)
                .build();
    }

    public static Map<String, Object> propertyResponse() {
        Map<String, Object> geo = new HashMap<>();
        geo.put("latitude", 31.6);
        geo.put("longitude", 74.8);

        Map<String, Object> address = new HashMap<>();
        address.put("geoLocation", geo);

        Map<String, Object> property = new HashMap<>();
        property.put("propertyId", "prop-1");
        property.put("tenantId", "pb.amritsar");
        property.put("status", "ACTIVE");
        property.put("propertyType", "BUILTUP");
        property.put("address", address);
        property.put("createdTime", 1000L);

        List<Map<String, Object>> properties = new ArrayList<>();
        properties.add(property);

        Map<String, Object> response = new HashMap<>();
        response.put("Properties", properties);
        return response;
    }

    public static Map<String, Object> assetResponseWithAddressPoint() {
        Map<String, Object> address = new HashMap<>();
        address.put("latitude", 12.34);
        address.put("longitude", 56.78);

        Map<String, Object> asset = assetBase();
        asset.put("addressDetails", address);
        return wrapAsset(asset);
    }

    public static Map<String, Object> assetResponseWithLocationString() {
        Map<String, Object> asset = assetBase();
        asset.put("location", "10.5, 20.25");
        return wrapAsset(asset);
    }

    public static Map<String, Object> assetResponseWithPolygon() {
        Map<String, Object> polygon = new HashMap<>();
        polygon.put("type", "Polygon");
        polygon.put("coordinates", new ArrayList<>());

        Map<String, Object> geometry = new HashMap<>();
        geometry.put("geometry", polygon);

        Map<String, Object> additional = new HashMap<>();
        additional.put("geometry", geometry);

        Map<String, Object> asset = assetBase();
        asset.put("additionalDetails", additional);
        return wrapAsset(asset);
    }

    public static Map<String, Object> assetResponseWithInvalidLocation() {
        Map<String, Object> asset = assetBase();
        asset.put("location", "not-a-coordinate");
        return wrapAsset(asset);
    }

    private static Map<String, Object> assetBase() {
        Map<String, Object> asset = new HashMap<>();
        asset.put("id", "asset-id-1");
        asset.put("applicationNo", "APP-001");
        asset.put("tenantId", "pb.amritsar");
        asset.put("status", "APPROVED");
        asset.put("assetName", "Pump");
        asset.put("purchaseCost", 100);
        return asset;
    }

    private static Map<String, Object> wrapAsset(Map<String, Object> asset) {
        List<Map<String, Object>> assets = new ArrayList<>();
        assets.add(asset);
        Map<String, Object> response = new HashMap<>();
        response.put("Assets", assets);
        return response;
    }

    public static Entity entityWithPointGeometry() {
        Map<String, Object> point = new HashMap<>();
        point.put("type", "Point");
        point.put("coordinates", new ArrayList<>());
        Map<String, Object> attributes = new HashMap<>();
        attributes.put("pointGeometry", point);
        return Entity.builder()
                .id("e1")
                .tenantId("pb.amritsar")
                .attributes(attributes)
                .build();
    }
}