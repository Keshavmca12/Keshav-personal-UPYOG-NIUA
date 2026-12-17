package org.egov.nationaldashboardingest.utils;

import org.egov.nationaldashboardingest.config.ApplicationProperties;
import org.egov.nationaldashboardingest.service.StateListDB;
import org.egov.nationaldashboardingest.web.models.Attachments;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ExcelUtilTest {

    @Mock
    private StateListDB stateListDB;
    @Mock
    private ApplicationProperties appProp;

    @InjectMocks
    private ExcelUtil excelUtil;

    @Test
    void generateExcelFiles_createsAttachmentPerState() throws Exception {
        Map<String, Map<String, Object>> stateList = new HashMap<>();
        stateList.put("Punjab", Map.of("ULBs", List.of("pg.citya", "pg.cityb")));
        when(stateListDB.findIfRecordExists()).thenReturn(Map.of(
                "Punjab", Map.of("pg.citya", new ArrayList<>(List.of("PGR")))
        ));
        when(appProp.getModuleIndexMapping()).thenReturn(Map.of("PGR", "idx", "PT", "idx2"));

        List<Attachments> attachments = excelUtil.generateExcelFiles(stateList);
        assertEquals(1, attachments.size());
        assertEquals("Punjab.xlsx", attachments.get(0).getFileName());
        assertTrue(attachments.get(0).getContent().length > 0);
    }
}