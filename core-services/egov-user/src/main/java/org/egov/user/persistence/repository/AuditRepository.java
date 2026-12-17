package org.egov.user.persistence.repository;

import static org.springframework.util.StringUtils.isEmpty;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.egov.user.domain.model.User;
import org.egov.user.domain.model.enums.BloodGroup;
import org.egov.user.domain.model.enums.Gender;
import org.egov.user.domain.model.enums.GuardianRelation;
import org.egov.user.domain.model.enums.UserType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class AuditRepository {
	
	public static final String INSERT_AUDIT_DETAILS = "insert into eg_user_audit_table (id,uuid,tenantid,salutation,dob,locale,username,password,pwdexpirydate,mobilenumber,altcontactnumber,emailid,active,name,gender,pan,aadhaarnumber,"
            + "type,guardian,guardianrelation,signature,accountlocked,bloodgroup,photo,identificationmark,auditcreatedby,auditcreatedtime) values (:id,:uuid,:tenantid,:salutation,"
            + ":dob,:locale,:username,:password,:pwdexpirydate,:mobilenumber,:alternatemobilenumber,:emailid,:active,:name,:gender,:pan,:aadhaarnumber,:type,:guardian,:guardianrelation,:signature,"
            + ":accountlocked,:bloodgroup,:photo,:identificationmark,:auditcreatedby,:auditcreatedtime) ";

	private NamedParameterJdbcTemplate namedParameterJdbcTemplate;
    private JdbcTemplate jdbcTemplate;

    public AuditRepository(NamedParameterJdbcTemplate namedParameterJdbcTemplate, JdbcTemplate jdbcTemplate) {
        this.namedParameterJdbcTemplate = namedParameterJdbcTemplate;
        this.jdbcTemplate = jdbcTemplate;
    }    

	public void auditUser(User oldUser, long userId, String uuid) {
        Map<String, Object> auditInputs = buildAuditInputs(oldUser, uuid);
        namedParameterJdbcTemplate.update(INSERT_AUDIT_DETAILS, auditInputs);
	}

    private Map<String, Object> buildAuditInputs(User oldUser, String uuid) {
        Map<String, Object> auditInputs = new HashMap<>();
        auditInputs.put("auditcreatedby", uuid);
        auditInputs.put("auditcreatedtime", System.currentTimeMillis());
        auditInputs.put("id", oldUser.getId());
        auditInputs.put("uuid", oldUser.getUuid());
        auditInputs.put("username", oldUser.getUsername());
        auditInputs.put("tenantid", oldUser.getTenantId());
        auditInputs.put("aadhaarnumber", oldUser.getAadhaarNumber());
        auditInputs.put("accountlocked", oldUser.getAccountLocked());
        auditInputs.put("accountlockeddate", oldUser.getAccountLockedDate());
        auditInputs.put("active", oldUser.getActive());
        auditInputs.put("altcontactnumber", oldUser.getAltContactNumber());
        putEnumAsString(auditInputs, "bloodgroup", oldUser.getBloodGroup(), BloodGroup.values());
        auditInputs.put("dob", oldUser.getDob());
        auditInputs.put("emailid", oldUser.getEmailId());
        auditInputs.put("gender", genderToDbValue(oldUser.getGender()));
        auditInputs.put("guardian", oldUser.getGuardian());
        putEnumAsString(auditInputs, "guardianrelation", oldUser.getGuardianRelation(), GuardianRelation.values());
        auditInputs.put("identificationmark", oldUser.getIdentificationMark());
        auditInputs.put("locale", oldUser.getLocale());
        if (oldUser.getMobileNumber() != null) {
            auditInputs.put("mobilenumber", oldUser.getMobileNumber());
        }
        auditInputs.put("name", oldUser.getName());
        auditInputs.put("pan", oldUser.getPan());
        auditInputs.put("password", isEmpty(oldUser.getPassword()) ? "" : oldUser.getPassword());
        auditInputs.put("photo", photoForAudit(oldUser.getPhoto()));
        auditInputs.put("pwdexpirydate", oldUser.getPasswordExpiryDate());
        auditInputs.put("salutation", oldUser.getSalutation());
        auditInputs.put("signature", oldUser.getSignature());
        auditInputs.put("title", oldUser.getTitle());
        putEnumAsString(auditInputs, "type", oldUser.getType(), UserType.values());
        auditInputs.put("alternatemobilenumber", oldUser.getAlternateMobileNumber());
        return auditInputs;
    }

    private static String photoForAudit(String photo) {
        if (photo != null && photo.contains("http")) {
            return photo;
        }
        return "";
    }

    private static int genderToDbValue(Gender gender) {
        if (gender == null) {
            return 0;
        }
        if (Gender.FEMALE.equals(gender)) {
            return 1;
        }
        if (Gender.MALE.equals(gender)) {
            return 2;
        }
        if (Gender.OTHERS.equals(gender)) {
            return 3;
        }
        if (Gender.TRANSGENDER.equals(gender)) {
            return 4;
        }
        return 0;
    }

    private static <E extends Enum<E>> void putEnumAsString(Map<String, Object> target, String key, E value, E[] allowed) {
        if (value == null) {
            target.put(key, "");
            return;
        }
        if (Arrays.asList(allowed).contains(value)) {
            target.put(key, value.toString());
        } else {
            target.put(key, "");
        }
    }

}
