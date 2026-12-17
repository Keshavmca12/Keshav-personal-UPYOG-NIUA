package org.egov.nationaldashboardingest.repository.querybuilder;

import org.junit.jupiter.api.Test;

import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;

import static org.junit.jupiter.api.Assertions.*;

class BulkIngestJobQueryBuilderTest {

    @Test
    void selectJobQueryContainsExpectedTable() {
        assertTrue(BulkIngestJobQueryBuilder.SELECT_JOB_BY_FILE_NAME.contains("ug_bulk_ingest_job"));
    }

    @Test
    void privateConstructorViaReflection() throws Exception {
        Constructor<BulkIngestJobQueryBuilder> ctor = BulkIngestJobQueryBuilder.class.getDeclaredConstructor();
        ctor.setAccessible(true);
        assertNotNull(ctor.newInstance());
    }
}