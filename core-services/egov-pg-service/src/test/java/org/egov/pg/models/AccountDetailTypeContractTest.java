package org.egov.pg.models;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.junit.MockitoJUnitRunner;
import static org.junit.Assert.*;

@RunWith(MockitoJUnitRunner.class)
public class AccountDetailTypeContractTest {

    @Test
    public void testBuilderGettersAndSetters() {
        AccountDetailTypeContract built = AccountDetailTypeContract.builder()
                .description("test")
                .fullyQualifiedName("test")
                .tableName("test")
                .active(true)
                .id(1L)
                .build();
        assertNotNull(built);
        assertEquals("test", built.getDescription());
        built.setDescription("test");
    }

}
