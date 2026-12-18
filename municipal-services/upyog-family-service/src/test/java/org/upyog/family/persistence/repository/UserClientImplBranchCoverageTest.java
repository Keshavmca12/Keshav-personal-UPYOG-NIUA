package org.upyog.family.persistence.repository;

import org.egov.common.contract.request.RequestInfo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import org.upyog.family.config.FamilyConfiguration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

@ExtendWith(MockitoExtension.class)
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
}