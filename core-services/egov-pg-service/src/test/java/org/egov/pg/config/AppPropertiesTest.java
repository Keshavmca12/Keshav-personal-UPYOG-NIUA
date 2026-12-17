package org.egov.pg.config;

import org.egov.pg.AppPropertiesEnvironment;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;

public class AppPropertiesTest {

    @Test
    public void loadsRequiredPropertiesFromEnvironment() {
        AppProperties properties = new AppProperties(AppPropertiesEnvironment.create());

        assertEquals(Integer.valueOf(15), properties.getEarlyReconcileJobRunInterval());
        assertNotNull(properties.getIdGenHost());
        assertNotNull(properties.getCollectionServiceHost());
        assertEquals("http://localhost:8098/", properties.getPgDetailHost());
        assertEquals("b405e4d0-99ec-41b1-92e7-2ebda0321e0d", properties.getEgovPgReconciliationSystemUserUuid());
        assertNotNull(properties.getSaveTxnTopic());
        assertNotNull(properties.getUserServiceHost());
        assertNotNull(properties.getInternalMicroserviceRoleCode());
        assertNotNull(properties.toString());
    }
}