package org.egov.pg.config;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.junit.MockitoJUnitRunner;
import static org.junit.Assert.*;

@RunWith(MockitoJUnitRunner.class)
public class MainConfigTest {

    @Test
    public void testInstantiation() {
        assertNotNull(new MainConfig());
    }

}
