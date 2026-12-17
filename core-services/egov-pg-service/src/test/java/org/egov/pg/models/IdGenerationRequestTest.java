package org.egov.pg.models;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.junit.MockitoJUnitRunner;
import static org.junit.Assert.*;

@RunWith(MockitoJUnitRunner.class)
public class IdGenerationRequestTest {

    @Test
    public void testInstantiation() {
        IdRequest idRequest = new IdRequest("pg.txnid", "pb", "PG_[SEQ]");
        IdGenerationRequest request = new IdGenerationRequest(new org.egov.common.contract.request.RequestInfo(),
                java.util.Collections.singletonList(idRequest));
        assertNotNull(request.getRequestInfo());
        assertEquals(1, request.getIdRequests().size());
    }

}
