package org.egov.pg.models;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.junit.MockitoJUnitRunner;
import static org.junit.Assert.*;

@RunWith(MockitoJUnitRunner.class)
public class AccountCodePurposeContractTest {

    @Test
    public void testBuilderGettersAndSetters() {
        AccountCodePurposeContract built = AccountCodePurposeContract.builder()
                .id(1L)
                .build();
        assertNotNull(built);
        assertEquals(Long.valueOf(1L), built.getId());
        built.setId(1L);
    }

}
