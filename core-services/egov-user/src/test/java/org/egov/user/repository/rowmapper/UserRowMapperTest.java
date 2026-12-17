package org.egov.user.repository.rowmapper;

import org.egov.user.domain.model.User;
import org.egov.user.domain.model.enums.BloodGroup;
import org.egov.user.domain.model.enums.Gender;
import org.egov.user.domain.model.enums.GuardianRelation;
import org.egov.user.domain.model.enums.UserType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;

import java.sql.Date;
import java.sql.ResultSet;
import java.sql.Timestamp;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserRowMapperTest {

    private final UserRowMapper mapper = new UserRowMapper();

    @Test
    void mapRow_populatesUserWithEnumsAndGender() throws Exception {
        ResultSet rs = mock(ResultSet.class);
        stubCommonColumns(rs);
        when(rs.getString("type")).thenReturn("CITIZEN");
        when(rs.getString("bloodgroup")).thenReturn("O_POSITIVE");
        when(rs.getInt("gender")).thenReturn(2);
        when(rs.getString("guardianrelation")).thenReturn("FATHER");

        User user = mapper.mapRow(rs, 0);

        assertEquals(1L, user.getId());
        assertEquals(UserType.CITIZEN, user.getType());
        assertEquals(BloodGroup.O_POSITIVE, user.getBloodGroup());
        assertEquals(Gender.MALE, user.getGender());
        assertEquals(GuardianRelation.FATHER, user.getGuardianRelation());
        assertEquals("digilocker-1", user.getDigilockerid());
    }

    @Test
    void mapRow_mapsAllGenderValues() throws Exception {
        ResultSet rs0 = mock(ResultSet.class);
        stubCommonColumns(rs0);
        when(rs0.getString("type")).thenReturn("UNKNOWN");
        when(rs0.getString("bloodgroup")).thenReturn("UNKNOWN");
        when(rs0.getInt("gender")).thenReturn(0);
        when(rs0.getString("guardianrelation")).thenReturn("UNKNOWN");
        assertNull(mapper.mapRow(rs0, 0).getGender());
        assertGender(1, Gender.FEMALE);
        assertGender(3, Gender.OTHERS);
        assertGender(4, Gender.TRANSGENDER);
    }

    private void assertGender(int dbValue, Gender expected) throws Exception {
        ResultSet rs = mock(ResultSet.class);
        stubCommonColumns(rs);
        when(rs.getString("type")).thenReturn("UNKNOWN");
        when(rs.getString("bloodgroup")).thenReturn("UNKNOWN");
        when(rs.getInt("gender")).thenReturn(dbValue);
        when(rs.getString("guardianrelation")).thenReturn("UNKNOWN");

        User user = mapper.mapRow(rs, 0);
        assertEquals(expected, user.getGender());
    }

    private void stubCommonColumns(ResultSet rs) throws Exception {
        Timestamp ts = new Timestamp(System.currentTimeMillis());
        when(rs.getLong("id")).thenReturn(1L);
        when(rs.getString("tenantid")).thenReturn("pg");
        when(rs.getString("title")).thenReturn("title");
        when(rs.getString("salutation")).thenReturn("Mr");
        when(rs.getDate("dob")).thenReturn(new Date(ts.getTime()));
        when(rs.getString("locale")).thenReturn("en_IN");
        when(rs.getString("username")).thenReturn("user1");
        when(rs.getString("password")).thenReturn("pwd");
        when(rs.getTimestamp("pwdexpirydate")).thenReturn(ts);
        when(rs.getString("mobilenumber")).thenReturn("9999999999");
        when(rs.getString("altcontactnumber")).thenReturn("8888888888");
        when(rs.getString("digilockerid")).thenReturn("digilocker-1");
        when(rs.getString("emailid")).thenReturn("a@b.com");
        when(rs.getBoolean("active")).thenReturn(true);
        when(rs.getString("name")).thenReturn("Name");
        when(rs.getLong("lastmodifiedby")).thenReturn(2L);
        when(rs.getTimestamp("lastmodifieddate")).thenReturn(ts);
        when(rs.getString("pan")).thenReturn("PAN");
        when(rs.getString("aadhaarnumber")).thenReturn("aadhaar");
        when(rs.getLong("createdby")).thenReturn(3L);
        when(rs.getTimestamp("createddate")).thenReturn(ts);
        when(rs.getString("guardian")).thenReturn("guardian");
        when(rs.getString("signature")).thenReturn("sig");
        when(rs.getBoolean("accountlocked")).thenReturn(false);
        when(rs.getString("photo")).thenReturn("photo");
        when(rs.getString("identificationmark")).thenReturn("mark");
        when(rs.getString("uuid")).thenReturn("uuid-1");
        when(rs.getString("alternatemobilenumber")).thenReturn("7777777777");
    }
}