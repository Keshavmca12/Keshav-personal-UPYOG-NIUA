package org.egov.pg.models;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.junit.MockitoJUnitRunner;
import static org.junit.Assert.*;

@RunWith(MockitoJUnitRunner.class)
public class IdGenerationResponseTest {

    @Test
    public void testInstantiation() {
        IdGenerationResponse response = new IdGenerationResponse();
        response = new IdGenerationResponse(null, java.util.Collections.singletonList(new IdResponse("TXN1")));
        assertEquals(1, response.getIdResponses().size());
        assertEquals("TXN1", response.getIdResponses().get(0).getId());
    }

}
