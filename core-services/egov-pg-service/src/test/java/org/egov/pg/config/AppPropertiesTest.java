package org.egov.pg.config;

import org.egov.pg.AppPropertiesEnvironment;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

public class AppPropertiesTest {

    @Test
    public void loadsAllRequiredPropertiesFromEnvironment() {
        AppProperties props = new AppProperties(AppPropertiesEnvironment.create());
        assertEquals("save-pg-txns", props.getSaveTxnTopic());
        assertEquals("update-pg-txns", props.getUpdateTxnTopic());
        assertEquals(Integer.valueOf(15), props.getEarlyReconcileJobRunInterval());
        assertTrue(props.getIsUserCreationEnable());
        assertTrue(props.getIsSMSEnable());
        assertEquals("INTERNAL_USER", props.getInternalMicroserviceUserUsername());
        assertNotNull(props.toString());
    }
}