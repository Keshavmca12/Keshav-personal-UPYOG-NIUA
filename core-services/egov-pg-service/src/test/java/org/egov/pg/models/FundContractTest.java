package org.egov.pg.models;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.junit.MockitoJUnitRunner;
import static org.junit.Assert.*;

@RunWith(MockitoJUnitRunner.class)
public class FundContractTest {

    @Test
    public void testBuilderGettersAndSetters() {
        FundContract built = FundContract.builder()
                .code("test")
                .active(true)
                .id(1L)
                .isParent(true)
                .build();
        assertNotNull(built);
        assertEquals("test", built.getCode());
        built.setCode("test");
    }

}
