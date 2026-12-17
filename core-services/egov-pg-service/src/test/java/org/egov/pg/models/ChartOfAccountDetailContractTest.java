package org.egov.pg.models;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.junit.MockitoJUnitRunner;
import static org.junit.Assert.*;

@RunWith(MockitoJUnitRunner.class)
public class ChartOfAccountDetailContractTest {

    @Test
    public void testBuilderGettersAndSetters() {
        ChartOfAccountDetailContract built = ChartOfAccountDetailContract.builder()
                .id(1L)
                .build();
        assertNotNull(built);
        built.setId(1L);
    }

}
