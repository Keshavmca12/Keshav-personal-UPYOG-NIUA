package org.egov.nationaldashboardingest.utils;

import org.junit.jupiter.api.Test;

import java.lang.reflect.Constructor;

import static org.junit.jupiter.api.Assertions.*;

class BulkIngestConstantsTest {

    @Test
    void statusCodesAndMessages() {
        assertEquals(1, BulkIngestConstants.STATUS_CODE_SUCCESS);
        assertEquals("COMPLETED", BulkIngestConstants.JOB_STATUS_COMPLETED);
        assertEquals("EG_NDI_INVALID_INIT_REQUEST", BulkIngestConstants.ERR_CODE_INVALID_INIT_REQUEST);
    }

    @Test
    void privateConstructor() throws Exception {
        Constructor<BulkIngestConstants> ctor = BulkIngestConstants.class.getDeclaredConstructor();
        ctor.setAccessible(true);
        assertNotNull(ctor.newInstance());
    }
}