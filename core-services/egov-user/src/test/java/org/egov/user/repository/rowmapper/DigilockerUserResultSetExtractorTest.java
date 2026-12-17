package org.egov.user.repository.rowmapper;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.egov.user.domain.model.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.sql.ResultSet;
import java.sql.Timestamp;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class DigilockerUserResultSetExtractorTest {

    private DigilockerUserResultSetExtractor extractor;

    @BeforeEach
    void setUp() {
        extractor = new DigilockerUserResultSetExtractor(new ObjectMapper());
    }

    @Test
    void extractData_deduplicatesByUserId() throws Exception {
        ResultSet rs = mock(ResultSet.class);
        when(rs.next()).thenReturn(true, true, false);
        when(rs.getLong("id")).thenReturn(1L, 1L);
        stubUserRow(rs);

        List<User> users = extractor.extractData(rs);

        assertEquals(1, users.size());
        assertEquals(1L, users.get(0).getId());
        assertEquals("user1", users.get(0).getUsername());
    }

    @Test
    void extractData_returnsMultipleUsers() throws Exception {
        ResultSet rs = mock(ResultSet.class);
        when(rs.next()).thenReturn(true, true, false);
        when(rs.getLong("id")).thenReturn(1L, 2L);
        stubUserRow(rs);

        List<User> users = extractor.extractData(rs);

        assertEquals(2, users.size());
    }

    private void stubUserRow(ResultSet rs) throws Exception {
        Timestamp ts = new Timestamp(System.currentTimeMillis());
        when(rs.getString("tenantid")).thenReturn("pg");
        when(rs.getString("title")).thenReturn("title");
        when(rs.getString("salutation")).thenReturn("Mr");
        when(rs.getDate("dob")).thenReturn(new java.sql.Date(ts.getTime()));
        when(rs.getString("locale")).thenReturn("en_IN");
        when(rs.getString("username")).thenReturn("user1");
        when(rs.getString("password")).thenReturn("pwd");
        when(rs.getTimestamp("pwdexpirydate")).thenReturn(ts);
        when(rs.getString("mobilenumber")).thenReturn("9999999999");
        when(rs.getString("altcontactnumber")).thenReturn("8888888888");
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
        when(rs.getString("digilockerid")).thenReturn("dl-1");
        when(rs.getLong("accountlockeddate")).thenReturn(0L);
        when(rs.getString("alternatemobilenumber")).thenReturn("7777777777");
    }
}