package org.egov.pg.models;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.junit.MockitoJUnitRunner;
import static org.junit.Assert.*;

@RunWith(MockitoJUnitRunner.class)
public class BankContractTest {

    @Test
    public void testBuilderGettersAndSetters() {
        BankContract built = BankContract.builder()
                .code("test")
                .description("test")
                .type("test")
                .active(true)
                .id(1L)
                .build();
        assertNotNull(built);
        assertEquals("test", built.getCode());
        built.setCode("test");
    }

}
