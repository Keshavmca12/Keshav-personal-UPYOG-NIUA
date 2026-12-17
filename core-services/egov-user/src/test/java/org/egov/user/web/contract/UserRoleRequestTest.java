package org.egov.user.web.contract;

import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Date;

import static org.junit.jupiter.api.Assertions.assertEquals;

class UserRoleRequestTest {

    @Test
    void gettersExposeFields() {
        Date now = new Date();
        UserRoleRequest roleRequest = new UserRoleRequest();
        ReflectionTestUtils.setField(roleRequest, "id", 7L);
        ReflectionTestUtils.setField(roleRequest, "name", "Admin");
        ReflectionTestUtils.setField(roleRequest, "description", "Administrator role");
        ReflectionTestUtils.setField(roleRequest, "createdBy", 1L);
        ReflectionTestUtils.setField(roleRequest, "createdDate", now);
        ReflectionTestUtils.setField(roleRequest, "lastModifiedBy", 2L);
        ReflectionTestUtils.setField(roleRequest, "lastModifiedDate", now);

        assertEquals(7L, roleRequest.getId());
        assertEquals("Admin", roleRequest.getName());
        assertEquals("Administrator role", roleRequest.getDescription());
        assertEquals(1L, roleRequest.getCreatedBy());
        assertEquals(now, roleRequest.getCreatedDate());
        assertEquals(2L, roleRequest.getLastModifiedBy());
        assertEquals(now, roleRequest.getLastModifiedDate());
    }
}