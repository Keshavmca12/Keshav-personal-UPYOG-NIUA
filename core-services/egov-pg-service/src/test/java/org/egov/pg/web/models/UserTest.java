package org.egov.pg.web.models;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.junit.MockitoJUnitRunner;
import static org.junit.Assert.*;

@RunWith(MockitoJUnitRunner.class)
public class UserTest {

    @Test
    public void testBuilderGettersAndSetters() {
        User built = User.builder()
                .emailId("test")
                .mobileNumber("test")
                .tenantId("test")
                .userName("test")
                .uuid("test")
                .build();
        assertNotNull(built);
        assertEquals("test", built.getEmailId());
        built.setEmailId("test");
    }

}
