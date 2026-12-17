package org.egov.user.repository.rowmapper;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.egov.user.domain.model.enums.Gender;
import org.egov.user.domain.model.enums.UserType;

import java.sql.SQLException;
import org.junit.jupiter.api.Test;

import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class UserResultSetExtractorBranchTest {

    @Test
    void extractData_coversMergedUsersRolesAddressesAndEnums() throws Exception {
        UserResultSetExtractor extractor = new UserResultSetExtractor(new ObjectMapper());
        ResultSetMetaData md = mock(ResultSetMetaData.class);
        when(md.getColumnCount()).thenReturn(3);
        when(md.getColumnLabel(1)).thenReturn("id");
        when(md.getColumnLabel(2)).thenReturn("addr_id");
        when(md.getColumnLabel(3)).thenReturn("tenantid");

        ResultSet rs = mock(ResultSet.class);
        when(rs.getMetaData()).thenReturn(md);
        when(rs.next()).thenReturn(true, true, true, false);
        when(rs.getLong("id")).thenReturn(1L);
        stubUser(rs);
        when(rs.getString("type")).thenReturn("EMPLOYEE");
        when(rs.getString("bloodgroup")).thenReturn("A_POSITIVE");
        when(rs.getString("guardianrelation")).thenReturn("FATHER");
        when(rs.getInt("gender")).thenReturn(0);
        when(rs.getString("role_code")).thenReturn(null, "ADMIN", "ADMIN");
        when(rs.getString("role_tenantid")).thenReturn("pb");
        when(rs.getLong("addr_id")).thenReturn(0L, 9L, 0L);
        when(rs.getString("addr_type")).thenReturn("PERMANENT");
        when(rs.getString("addr_address")).thenReturn("a");
        when(rs.getString("addr_city")).thenReturn("c");
        when(rs.getString("addr_pincode")).thenReturn("1");
        when(rs.getLong("addr_userid")).thenReturn(1L);
        when(rs.getString("addr_tenantid")).thenReturn("pb");

        List<?> users = extractor.extractData(rs);
        assertEquals(1, users.size());
    }

    @Test
    void extractData_genderBranchesAndUnknownEnums() throws Exception {
        UserResultSetExtractor extractor = new UserResultSetExtractor(new ObjectMapper());
        ResultSetMetaData md = mock(ResultSetMetaData.class);
        when(md.getColumnCount()).thenReturn(2);
        ResultSet rs = mock(ResultSet.class);
        when(rs.getMetaData()).thenReturn(md);
        when(rs.next()).thenReturn(true, false);
        when(rs.getLong("id")).thenReturn(2L);
        stubUser(rs);
        when(rs.getString("type")).thenReturn("UNKNOWN");
        when(rs.getString("bloodgroup")).thenReturn("UNKNOWN");
        when(rs.getString("guardianrelation")).thenReturn("UNKNOWN");
        when(rs.getInt("gender")).thenReturn(4);
        when(rs.getString("role_code")).thenReturn("CITIZEN");
        when(rs.getString("role_tenantid")).thenReturn("pb");
        when(rs.getLong("addr_id")).thenReturn(0L);

        var user = extractor.extractData(rs).get(0);
        assertEquals(Gender.TRANSGENDER, ((org.egov.user.domain.model.User) user).getGender());
        assertNull(((org.egov.user.domain.model.User) user).getType());
    }

    @Test
    void extractData_femaleGenderBranch() throws Exception {
        UserResultSetExtractor extractor = new UserResultSetExtractor(new ObjectMapper());
        ResultSetMetaData md = mock(ResultSetMetaData.class);
        when(md.getColumnCount()).thenReturn(2);
        ResultSet rs = mock(ResultSet.class);
        when(rs.getMetaData()).thenReturn(md);
        when(rs.next()).thenReturn(true, false);
        when(rs.getLong("id")).thenReturn(3L);
        stubUser(rs);
        when(rs.getInt("gender")).thenReturn(1);
        when(rs.getString("role_code")).thenReturn(null);
        when(rs.getLong("addr_id")).thenReturn(0L);
        assertEquals(Gender.FEMALE, ((org.egov.user.domain.model.User) extractor.extractData(rs).get(0)).getGender());
    }

    @Test
    void extractData_mergesDuplicateUserRows() throws Exception {
        UserResultSetExtractor extractor = new UserResultSetExtractor(new ObjectMapper());
        ResultSetMetaData md = mock(ResultSetMetaData.class);
        when(md.getColumnCount()).thenReturn(2);
        ResultSet rs = mock(ResultSet.class);
        when(rs.getMetaData()).thenReturn(md);
        when(rs.next()).thenReturn(true, true, false);
        when(rs.getLong("id")).thenReturn(4L);
        stubUser(rs);
        when(rs.getInt("gender")).thenReturn(2);
        when(rs.getString("role_code")).thenReturn("R1", "R2");
        when(rs.getString("role_tenantid")).thenReturn("pb");
        when(rs.getLong("addr_id")).thenReturn(0L);
        assertEquals(1, extractor.extractData(rs).size());
    }

    @Test
    void v2_metaDataSqlExceptionAndGenders() throws Exception {
        UserResultSetExtractorV2 extractor = new UserResultSetExtractorV2(new ObjectMapper());
        ResultSetMetaData badMd = mock(ResultSetMetaData.class);
        when(badMd.getColumnCount()).thenReturn(1);
        when(badMd.getColumnLabel(1)).thenThrow(new SQLException("boom"));
        ResultSet badRs = mock(ResultSet.class);
        when(badRs.getMetaData()).thenReturn(badMd);
        assertThrows(RuntimeException.class, () -> extractor.extractData(badRs));

        ResultSetMetaData md = mock(ResultSetMetaData.class);
        when(md.getColumnCount()).thenReturn(2);
        when(md.getColumnLabel(1)).thenReturn("id");
        when(md.getColumnLabel(2)).thenReturn("tenantid");
        ResultSet rs = mock(ResultSet.class);
        when(rs.getMetaData()).thenReturn(md);
        when(rs.next()).thenReturn(true, false);
        when(rs.getLong("id")).thenReturn(6L);
        stubUser(rs);
        when(rs.getInt("gender")).thenReturn(3);
        when(rs.getString("role_code")).thenReturn("CITIZEN");
        when(rs.getString("role_tenantid")).thenReturn("pb");
        assertEquals(Gender.OTHERS, extractor.extractData(rs).get(0).getGender());
    }

    @Test
    void v2_bloodMaleGuardianBranches() throws Exception {
        UserResultSetExtractorV2 extractor = new UserResultSetExtractorV2(new ObjectMapper());
        ResultSetMetaData md = mock(ResultSetMetaData.class);
        when(md.getColumnCount()).thenReturn(2);
        when(md.getColumnLabel(1)).thenReturn("id");
        when(md.getColumnLabel(2)).thenReturn("tenantid");
        ResultSet rs = mock(ResultSet.class);
        when(rs.getMetaData()).thenReturn(md);
        when(rs.next()).thenReturn(true, false);
        when(rs.getLong("id")).thenReturn(8L);
        stubUser(rs);
        when(rs.getString("type")).thenReturn("CITIZEN");
        when(rs.getString("bloodgroup")).thenReturn("B_POSITIVE");
        when(rs.getInt("gender")).thenReturn(2);
        when(rs.getString("guardianrelation")).thenReturn("MOTHER");
        when(rs.getString("role_code")).thenReturn("CITIZEN");
        when(rs.getString("role_tenantid")).thenReturn("pb");
        org.egov.user.domain.model.User user = extractor.extractData(rs).get(0);
        assertEquals(org.egov.user.domain.model.enums.Gender.MALE, user.getGender());
        assertEquals(org.egov.user.domain.model.enums.BloodGroup.B_POSITIVE, user.getBloodGroup());
        assertEquals(org.egov.user.domain.model.enums.GuardianRelation.MOTHER, user.getGuardianRelation());
    }

    @Test
    void v2_femaleGenderBranch() throws Exception {
        UserResultSetExtractorV2 extractor = new UserResultSetExtractorV2(new ObjectMapper());
        ResultSetMetaData md = mock(ResultSetMetaData.class);
        when(md.getColumnCount()).thenReturn(2);
        when(md.getColumnLabel(1)).thenReturn("id");
        when(md.getColumnLabel(2)).thenReturn("tenantid");
        ResultSet rs = mock(ResultSet.class);
        when(rs.getMetaData()).thenReturn(md);
        when(rs.next()).thenReturn(true, false);
        when(rs.getLong("id")).thenReturn(11L);
        stubUser(rs);
        when(rs.getInt("gender")).thenReturn(1);
        when(rs.getString("role_code")).thenReturn("CITIZEN");
        when(rs.getString("role_tenantid")).thenReturn("pb");
        assertEquals(Gender.FEMALE, extractor.extractData(rs).get(0).getGender());
    }

    @Test
    void v2_hasAddressColumnPopulatesAddresses() throws Exception {
        UserResultSetExtractorV2 extractor = new UserResultSetExtractorV2(new ObjectMapper());
        ResultSetMetaData md = mock(ResultSetMetaData.class);
        when(md.getColumnCount()).thenReturn(3);
        when(md.getColumnLabel(1)).thenReturn("id");
        when(md.getColumnLabel(2)).thenReturn("tenantid");
        when(md.getColumnLabel(3)).thenReturn("addr_id");
        ResultSet rs = mock(ResultSet.class);
        when(rs.getMetaData()).thenReturn(md);
        when(rs.next()).thenReturn(true, false);
        when(rs.getLong("id")).thenReturn(13L);
        stubUser(rs);
        when(rs.getInt("gender")).thenReturn(1);
        when(rs.getString("role_code")).thenReturn("CITIZEN");
        when(rs.getString("role_tenantid")).thenReturn("pb");
        when(rs.getLong("addr_id")).thenReturn(8L);
        when(rs.getString("addr_type")).thenReturn("PERMANENT");
        when(rs.getString("addr_address")).thenReturn("line");
        when(rs.getString("addr_city")).thenReturn("city");
        when(rs.getString("addr_pincode")).thenReturn("1");
        when(rs.getLong("addr_userid")).thenReturn(13L);
        when(rs.getString("addr_tenantid")).thenReturn("pb");
        org.egov.user.domain.model.User user = extractor.extractData(rs).get(0);
        assertNotNull(user.getAddresses());
        assertFalse(user.getAddresses().isEmpty());
    }

    @Test
    void v2_genderZeroLeavesGenderUnset() throws Exception {
        UserResultSetExtractorV2 extractor = new UserResultSetExtractorV2(new ObjectMapper());
        ResultSetMetaData md = mock(ResultSetMetaData.class);
        when(md.getColumnCount()).thenReturn(2);
        when(md.getColumnLabel(1)).thenReturn("id");
        when(md.getColumnLabel(2)).thenReturn("tenantid");
        ResultSet rs = mock(ResultSet.class);
        when(rs.getMetaData()).thenReturn(md);
        when(rs.next()).thenReturn(true, false);
        when(rs.getLong("id")).thenReturn(22L);
        stubUser(rs);
        when(rs.getInt("gender")).thenReturn(0);
        when(rs.getString("role_code")).thenReturn("CITIZEN");
        when(rs.getString("role_tenantid")).thenReturn("pb");
        assertNull(extractor.extractData(rs).get(0).getGender());
    }

    @Test
    void v2_transgenderAndInvalidBlood() throws Exception {
        UserResultSetExtractorV2 extractor = new UserResultSetExtractorV2(new ObjectMapper());
        ResultSetMetaData md = mock(ResultSetMetaData.class);
        when(md.getColumnCount()).thenReturn(2);
        when(md.getColumnLabel(1)).thenReturn("id");
        when(md.getColumnLabel(2)).thenReturn("tenantid");
        ResultSet rs = mock(ResultSet.class);
        when(rs.getMetaData()).thenReturn(md);
        when(rs.next()).thenReturn(true, false);
        when(rs.getLong("id")).thenReturn(99L);
        stubUser(rs);
        when(rs.getInt("gender")).thenReturn(4);
        when(rs.getString("bloodgroup")).thenReturn("NOT_A_BLOOD");
        when(rs.getString("role_code")).thenReturn("CITIZEN");
        when(rs.getString("role_tenantid")).thenReturn("pb");
        var user = extractor.extractData(rs).get(0);
        assertEquals(Gender.TRANSGENDER, user.getGender());
        assertNull(user.getBloodGroup());
    }

    @Test
    void v1_genderOthersAndNullBlood() throws Exception {
        UserResultSetExtractor extractor = new UserResultSetExtractor(new ObjectMapper());
        ResultSetMetaData md = mock(ResultSetMetaData.class);
        when(md.getColumnCount()).thenReturn(2);
        ResultSet rs = mock(ResultSet.class);
        when(rs.getMetaData()).thenReturn(md);
        when(rs.next()).thenReturn(true, false);
        when(rs.getLong("id")).thenReturn(7L);
        stubUser(rs);
        when(rs.getInt("gender")).thenReturn(3);
        when(rs.getString("bloodgroup")).thenReturn(null);
        when(rs.getString("role_code")).thenReturn("CITIZEN");
        when(rs.getString("role_tenantid")).thenReturn("pb");
        when(rs.getLong("addr_id")).thenReturn(0L);
        assertEquals(Gender.OTHERS, ((org.egov.user.domain.model.User) extractor.extractData(rs).get(0)).getGender());
    }

    private static void stubUser(ResultSet rs) throws Exception {
        when(rs.getString("tenantid")).thenReturn("pb");
        when(rs.getString("title")).thenReturn(null);
        when(rs.getString("salutation")).thenReturn(null);
        when(rs.getDate("dob")).thenReturn(null);
        when(rs.getString("locale")).thenReturn(null);
        when(rs.getString("username")).thenReturn("u");
        when(rs.getString("password")).thenReturn(null);
        when(rs.getTimestamp("pwdexpirydate")).thenReturn(null);
        when(rs.getString("mobilenumber")).thenReturn(null);
        when(rs.getString("altcontactnumber")).thenReturn(null);
        when(rs.getString("emailid")).thenReturn(null);
        when(rs.getBoolean("active")).thenReturn(true);
        when(rs.getString("name")).thenReturn("n");
        when(rs.getLong("lastmodifiedby")).thenReturn(1L);
        when(rs.getTimestamp("lastmodifieddate")).thenReturn(null);
        when(rs.getString("pan")).thenReturn(null);
        when(rs.getString("aadhaarnumber")).thenReturn(null);
        when(rs.getLong("createdby")).thenReturn(1L);
        when(rs.getTimestamp("createddate")).thenReturn(null);
        when(rs.getString("guardian")).thenReturn(null);
        when(rs.getString("signature")).thenReturn(null);
        when(rs.getBoolean("accountlocked")).thenReturn(false);
        when(rs.getString("photo")).thenReturn(null);
        when(rs.getString("identificationmark")).thenReturn(null);
        when(rs.getString("uuid")).thenReturn("uuid");
        when(rs.getString("digilockerid")).thenReturn(null);
        when(rs.getLong("accountlockeddate")).thenReturn(0L);
        when(rs.getString("alternatemobilenumber")).thenReturn(null);
    }
}