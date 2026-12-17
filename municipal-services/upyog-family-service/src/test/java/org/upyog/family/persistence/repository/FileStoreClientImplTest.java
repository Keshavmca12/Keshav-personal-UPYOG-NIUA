package org.upyog.family.persistence.repository;

import org.egov.tracer.model.CustomException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.upyog.family.config.FamilyConfiguration;
import org.upyog.family.util.FamilyConstants;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

/**
 * Unit tests for {@link FileStoreClientImpl}.
 */
@ExtendWith(MockitoExtension.class)
class FileStoreClientImplTest {

    @Mock
    private ServiceRequestRepository serviceRequestRepository;

    private FamilyConfiguration configuration;
    private FileStoreClientImpl client;

    @BeforeEach
    void setUp() {
        configuration = FamilyConfiguration.builder()
                .fileStoreHost("http://filestore.local")
                .fileStoreUrlPath("/filestore/v1/files/url")
                .build();
        client = new FileStoreClientImpl(serviceRequestRepository, configuration);
    }

    @Test
    @DisplayName("validateFileExists returns false when fileStoreId blank")
    void validateFileExists_BlankId() {
        assertFalse(client.validateFileExists("pg.citya", "  "));
    }

    @Test
    @DisplayName("validateFileExists throws when filestore host not configured")
    void validateFileExists_MissingHost() {
        FileStoreClientImpl unconfigured = new FileStoreClientImpl(serviceRequestRepository, new FamilyConfiguration());

        CustomException ex = assertThrows(CustomException.class,
                () -> unconfigured.validateFileExists("pg.citya", "fs-1"));
        assertEquals(FamilyConstants.ERROR_INVALID_REQUEST, ex.getCode());
    }

    @Test
    @DisplayName("validateFileExists throws when URL path missing")
    void validateFileExists_MissingPath() {
        configuration.setFileStoreHost("http://filestore.local");
        configuration.setFileStoreUrlPath(null);

        assertThrows(CustomException.class, () -> client.validateFileExists("pg.citya", "fs-1"));
    }

    @Test
    @DisplayName("validateFileExists returns true when filestore returns non-blank URL")
    @SuppressWarnings("unchecked")
    void validateFileExists_Found() {
        when(serviceRequestRepository.getResult(contains("tenantId=pg"), eq(Map.class)))
                .thenReturn(Map.of("fs-good", "http://cdn.local/file"));

        assertTrue(client.validateFileExists("pg.citya", "fs-good"));
    }

    @Test
    @DisplayName("validateFileExists returns false when response lacks file id")
    @SuppressWarnings("unchecked")
    void validateFileExists_NotInResponse() {
        when(serviceRequestRepository.getResult(anyString(), eq(Map.class)))
                .thenReturn(Map.of("other", "url"));

        assertFalse(client.validateFileExists("pg.citya", "fs-missing"));
    }

    @Test
    @DisplayName("validateFileExists wraps unexpected errors as CustomException")
    @SuppressWarnings("unchecked")
    void validateFileExists_RemoteError() {
        when(serviceRequestRepository.getResult(anyString(), eq(Map.class)))
                .thenThrow(new RuntimeException("timeout"));

        CustomException ex = assertThrows(CustomException.class,
                () -> client.validateFileExists("hr.citya", "fs-1"));
        assertEquals(FamilyConstants.ERROR_FILESTORE_NOT_FOUND, ex.getCode());
    }
}