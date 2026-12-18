package org.upyog.family.persistence.repository;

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
import org.upyog.family.util.FamilyConstants;
import org.upyog.family.web.contract.CitizenProfile;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class UserClientImplBranchCoverageTest {

  @Mock
  private ServiceRequestRepository serviceRequestRepository;

  private UserClientImpl userClient;

  @BeforeEach
  void setUp() {
    FamilyConfiguration configuration = FamilyConfiguration.builder().userHost("http://localhost:8181").build();
    userClient = new UserClientImpl(serviceRequestRepository, configuration);
  }

  @Test
  void parseEpochMillis_supportsMultipleFormats() {
    assertNull(ReflectionTestUtils.invokeMethod(userClient, "parseEpochMillis", new Object[]{null}));
    Long fromNumber = ReflectionTestUtils.invokeMethod(userClient, "parseEpochMillis", 1_700_000_000_000L);
    assertEquals(Long.valueOf(1_700_000_000_000L), fromNumber);
    Long fromString = ReflectionTestUtils.invokeMethod(userClient, "parseEpochMillis", "1700000000000");
    assertEquals(Long.valueOf(1_700_000_000_000L), fromString);
    Long fromIsoDate = ReflectionTestUtils.invokeMethod(userClient, "parseEpochMillis", "2024-01-01");
    assertEquals(Long.valueOf(1_704_067_200_000L), fromIsoDate);
    Long fromDmyDate = ReflectionTestUtils.invokeMethod(userClient, "parseEpochMillis", "01-01-2024");
    assertEquals(Long.valueOf(1_704_067_200_000L), fromDmyDate);
    Long parsed = ReflectionTestUtils.invokeMethod(userClient, "parseEpochMillis", "not-a-date");
    assertNull(parsed);
  }

  @Test
  void buildUrl_normalizesSlashes() {
    String url = ReflectionTestUtils.invokeMethod(userClient, "buildUrl", "http://host", "/path");
    assertEquals("http://host/path", url);
  }

  @Test
  void parseEpochMillis_datetimeAndInstantPatterns() {
    Long dmyTime = ReflectionTestUtils.invokeMethod(userClient, "parseEpochMillis", "01-01-2024 10:00:00");
    assertNotNull(dmyTime);
    Long ymdTime = ReflectionTestUtils.invokeMethod(userClient, "parseEpochMillis", "2024-01-01 10:00:00");
    assertNotNull(ymdTime);
  }

  @Test
  void searchUsersByUuids_emptyInputReturnsEmptyMap() {
    assertTrue(userClient.searchUsersByUuids(null, new RequestInfo()).isEmpty());
    assertTrue(userClient.searchUsersByUuids(Collections.emptyList(), new RequestInfo()).isEmpty());
  }

  @Test
  void validateCallerIsVerified_systemAndEmployeeBypass() {
    RequestInfo system = RequestInfo.builder()
        .userInfo(User.builder().uuid(FamilyConstants.SYSTEM_USER).build())
        .build();
    assertNull(userClient.validateCallerIsVerified(system));

    RequestInfo employee = RequestInfo.builder()
        .userInfo(User.builder().uuid("emp").type(FamilyConstants.USER_TYPE_EMPLOYEE).build())
        .build();
    assertNull(userClient.validateCallerIsVerified(employee));
  }

  @Test
  void validateCallerIsVerified_missingUserThrows() {
    assertThrows(CustomException.class, () -> userClient.validateCallerIsVerified(new RequestInfo()));
  }

  @Test
  void validateUserIsVerified_notFoundThrows() {
    FamilyConfiguration configuration = FamilyConfiguration.builder()
        .userHost("http://localhost:8181")
        .userSearchPath("/user/_search")
        .build();
    userClient = new UserClientImpl(serviceRequestRepository, configuration);
    when(serviceRequestRepository.fetchResult(org.mockito.ArgumentMatchers.<String>any(), any())).thenReturn(Collections.emptyMap());
    RequestInfo ri = RequestInfo.builder().build();
    assertThrows(CustomException.class, () -> userClient.validateUserIsVerified("missing-uuid", ri));
  }

  @Test
  void validatePropertyConsentToken_blankOrNoService() {
    assertFalse(userClient.validatePropertyConsentToken("", "tok", new RequestInfo()));
    assertFalse(userClient.validatePropertyConsentToken("PT-1", "tok", new RequestInfo()));
  }

  @Test
  void mapToCitizenProfile_coversAlternateFieldNames() {
    Map<String, Object> map = new HashMap<>();
    map.put("uuid", "u1");
    map.put("name", "Name");
    map.put("mobileNumber", "9999999999");
    map.put("dob", "2024-01-01");
    map.put("isIdentityVerified", "true");
    map.put("isSpeciallyAbled", "false");
    map.put("alternatemobilenumber", "8888888888");
    map.put("fatherOrHusbandName", "Guardian");
    map.put("relationship", "FATHER");
    map.put("active", "true");
    map.put("id", 42);
    CitizenProfile profile = ReflectionTestUtils.invokeMethod(userClient, "mapToCitizenProfile", map);
    assertEquals("u1", profile.getUuid());
    assertEquals("8888888888", profile.getAlternateMobileNumber());
    assertEquals("Guardian", profile.getGuardian());
    assertTrue(profile.getIsIdentityVerified());
  }

  @Test
  void hasUpdatableProfileDetails_branches() {
    assertFalse(Boolean.TRUE.equals(ReflectionTestUtils.invokeMethod(userClient, "hasUpdatableProfileDetails",
        CitizenProfile.builder().uuid("u").build())));
    assertTrue(Boolean.TRUE.equals(ReflectionTestUtils.invokeMethod(userClient, "hasUpdatableProfileDetails",
        CitizenProfile.builder().uuid("u").emailId("a@b.com").build())));
  }

  @Test
  void searchUsersByMobile_blankReturnsEmpty() {
    assertEquals(0, userClient.searchUsersByMobile("  ", "pg.citya", new RequestInfo()).size());
  }
}