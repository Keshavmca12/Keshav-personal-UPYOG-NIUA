package org.egov.pg.models;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.junit.MockitoJUnitRunner;
import static org.junit.Assert.*;

@RunWith(MockitoJUnitRunner.class)
public class BankBranchContractTest {

    @Test
    public void testBuilderGettersAndSetters() {
        BankBranchContract built = BankBranchContract.builder()
                .address("test")
                .address2("test")
                .city("test")
                .code("test")
                .contactPerson("test")
                .build();
        assertNotNull(built);
        assertEquals("test", built.getAddress());
        built.setAddress("test");
    }

}
