package org.egov.nationaldashboardingest.service;

import org.egov.common.contract.request.RequestInfo;
import org.egov.nationaldashboardingest.validators.IngestValidator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StateFetchServiceTest {

    @Mock
    private IngestValidator ingestValidator;

    @InjectMocks
    private StateFetchService stateFetchService;

    @Test
    void stateList_delegatesToValidator() {
        RequestInfo ri = RequestInfo.builder().build();
        Map<String, Map<String, Object>> expected = Map.of("PB", Map.of("email", "x"));
        when(ingestValidator.stateListMDMS(ri)).thenReturn(expected);
        assertEquals(expected, stateFetchService.stateList(ri));
    }
}