package org.egov.user.persistence.repository;

import lombok.extern.slf4j.Slf4j;

import org.egov.tracer.model.CustomException;
import org.egov.user.domain.model.Address;
import org.egov.user.domain.model.Role;
import org.egov.user.domain.model.User;
import org.egov.user.domain.model.UserSearchCriteria;
import org.egov.user.domain.model.enums.BloodGroup;
import org.egov.user.domain.model.enums.Gender;
import org.egov.user.domain.model.enums.GuardianRelation;
import org.egov.user.domain.model.enums.UserType;
import org.egov.user.persistence.dto.FailedLoginAttempt;
import org.egov.user.repository.builder.RoleQueryBuilder;
import org.egov.user.repository.builder.UserTypeQueryBuilder;
import org.egov.user.repository.rowmapper.DigilockerUserResultSetExtractor;
import org.egov.user.repository.rowmapper.UserResultSetExtractor;
import org.egov.user.repository.rowmapper.UserResultSetExtractorV2;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.util.CollectionUtils;

import java.time.Instant;
import java.util.*;

import static java.util.Objects.isNull;
import static org.egov.user.repository.builder.UserTypeQueryBuilder.SELECT_FAILED_ATTEMPTS_BY_USER_SQL;
import static org.egov.user.repository.builder.UserTypeQueryBuilder.SELECT_NEXT_SEQUENCE_USER;
import static org.springframework.util.StringUtils.isEmpty;

@Repository
@Slf4j
public class UserRepository {

    private static final String USERNAME = "username";
    private static final String TENANTID = "tenantid";
    private static final String ACCOUNT_LOCKED = "AccountLocked";
    private static final String ACCOUNT_LOCKED_DATE = "AccountLockedDate";
    private static final String BLOOD_GROUP = "BloodGroup";
    private static final String MOBILE_NUMBER = "MobileNumber";
    private static final String PASSWORD = "Password";
    private static final String PHOTO = "Photo";
    private static final String PASSWORD_EXPIRY_DATE = "PasswordExpiryDate";
    private static final String ALTERNATEMOBILENUMBER = "alternatemobilenumber";
    private static final String USER_UUID = "user_uuid";
    private AddressRepository addressRepository;
    private AuditRepository auditRepository;
    private NamedParameterJdbcTemplate namedParameterJdbcTemplate;
    private JdbcTemplate jdbcTemplate;
    private UserTypeQueryBuilder userTypeQueryBuilder;
    private RoleRepository roleRepository;
    private UserResultSetExtractor userResultSetExtractor;
    @Autowired
    private UserResultSetExtractorV2 userResultSetExtractorV2;

    @Value("${user.address.mandatory.fields.enabled}")
    private boolean addressMandatoryFieldsEnabled;

    @Value("${user.address.update.strategy}")
    private Boolean addressSoftUpdateFlag;

    @Autowired
    UserRepository(RoleRepository roleRepository, UserTypeQueryBuilder userTypeQueryBuilder,
                   AddressRepository addressRepository, UserResultSetExtractor userResultSetExtractor,
                   JdbcTemplate jdbcTemplate,
                   NamedParameterJdbcTemplate namedParameterJdbcTemplate, AuditRepository auditRepository) {
        this.addressRepository = addressRepository;
        this.roleRepository = roleRepository;
        this.userTypeQueryBuilder = userTypeQueryBuilder;
        this.userResultSetExtractor = userResultSetExtractor;
        this.jdbcTemplate = jdbcTemplate;
        this.namedParameterJdbcTemplate = namedParameterJdbcTemplate;
        this.auditRepository = auditRepository;
    }

    /**
     * api will get the all users by userSearchCriteria.After that roles and
     * address are set in to the user object.
     *
     * @param userSearch
     * @return
     */
    public List<User> findAll(UserSearchCriteria userSearch) {
    	log.info("user find all method call");
        final List<Object> preparedStatementValues = new ArrayList<>();
        Optional<List<User>> roleFilterEarlyResult = applyRoleSearchFilter(userSearch);
        if (roleFilterEarlyResult.isPresent()) {
            return roleFilterEarlyResult.get();
        }
        String queryStr = userTypeQueryBuilder.getQuery(userSearch, preparedStatementValues);
        log.info("User search Query : {}", queryStr);
        log.info("User search Parameters: {}", preparedStatementValues);
        log.info("User search Criteria - UUID: {}, tenantId: {}, active: {}",
                 userSearch.getUuid(), userSearch.getTenantId(), userSearch.getActive());

        List<User> users = jdbcTemplate.query(queryStr, preparedStatementValues.toArray(), userResultSetExtractor);
        enrichRoles(users);

        return users;
    }


    /**
     * get list of all userids with role in given tenant
     *
     * @param userSearch
     * @return
     */
    public List<Long> findUsersWithRole(UserSearchCriteria userSearch) {
        final List<Object> preparedStatementValues = new ArrayList<>();
        List<Long> usersIds = new ArrayList<>();
        String queryStr = userTypeQueryBuilder.getQueryUserRoleSearch(userSearch, preparedStatementValues);
        log.debug(queryStr);

        usersIds = jdbcTemplate.queryForList(queryStr, preparedStatementValues.toArray(), Long.class);

        return usersIds;
    }


    /**
     * Api will check user is present or not with userName And tenantId
     *
     * @param userName
     * @param tenantId
     * @return
     */
    public boolean isUserPresent(String userName, String tenantId, UserType userType) {

        String query = userTypeQueryBuilder.getUserPresentByUserNameAndTenant();

        final Map<String, Object> parametersMap = new HashMap<>();
        parametersMap.put("userName", userName);
        parametersMap.put("tenantId", tenantId);
        parametersMap.put("userType", userType.toString());

        Integer count = namedParameterJdbcTemplate.queryForObject(query, parametersMap, Integer.class);
        return count != null && count > 0;
    }

    /**
     * this api will create the user.
     *
     * @param user
     * @return
     */
    public User create(User user) {
        validateAndEnrichRoles(Collections.singletonList(user));
        final Long newId = getNextSequence();
        user.setId(newId);
        user.setUuid(UUID.randomUUID().toString());
        user.setDigilockerid(user.getDigilockerid());
        user.setCreatedDate(currentDate());
        user.setLastModifiedDate(currentDate());
        user.setCreatedBy(user.getLoggedInUserId());
        user.setLastModifiedBy(user.getLoggedInUserId());
        final User savedUser = save(user);
        if (user.getRoles().size() > 0) {
            saveUserRoles(user);
        }
        if (user.getPermanentAndCorrespondenceAddresses() != null) {
            saveAddressIfValid(user.getCorrespondenceAddress(), savedUser, "correspondence");
            saveAddressIfValid(user.getPermanentAddress(), savedUser, "permanent");
        }
        return savedUser;
    }

    /**
     * api will update the user details.
     *
     * @param user
     * @param uuid 
     * @param  
     * @return
     */
    public void update(final User user, User oldUser, long userId, String uuid) {


        Map<String, Object> updateuserInputs = new HashMap<>();

        updateuserInputs.put(USERNAME, oldUser.getUsername());
        updateuserInputs.put("type", oldUser.getType().toString());
        updateuserInputs.put(TENANTID, oldUser.getTenantId());
        updateuserInputs.put("AadhaarNumber", user.getAadhaarNumber());
        if (user.isDigilockerRegistration()) {
            updateuserInputs.put("id", oldUser.getId());
        }
        populateStandardUserUpdateFields(updateuserInputs, user, oldUser, userId);
        updateuserInputs.put("DigilockerID", user.getDigilockerid());

        if (user.isDigilockerRegistration()) {
            namedParameterJdbcTemplate.update(userTypeQueryBuilder.getDigilockerUpdateQuery(), updateuserInputs);
        }else {
            updateAuditDetails(oldUser, userId, uuid);
            namedParameterJdbcTemplate.update(userTypeQueryBuilder.getUpdateUserQuery(), updateuserInputs);
            if (user.getRoles() != null && !CollectionUtils.isEmpty(user.getRoles()) && !oldUser.getRoles().equals(user.getRoles())) {
                validateAndEnrichRoles(Collections.singletonList(user));
                updateRoles(user);
            }
            if (user.getPermanentAndCorrespondenceAddresses() != null) {
                // this will update the addresses only if the address soft update flag is enabled from properties file
            // this is put to bypass existing logic of updating addresses where addresses were deleted and recreated
            if (addressSoftUpdateFlag) {
                log.info("Address soft update is enabled, updating addresses only if changed");
                addressRepository.updateExistingAddressesV2(user.getPermanentAndCorrespondenceAddresses(), user.getId(), user.getTenantId());
            } else {
                addressRepository.update(user.getPermanentAndCorrespondenceAddresses(), user.getId(), user.getTenantId());
            }
            }
        }
    }

	public void fetchFailedLoginAttemptsByUser(String uuid) {
        fetchFailedAttemptsByUserAndTime(uuid, 0L);
    }

    public List<FailedLoginAttempt> fetchFailedAttemptsByUserAndTime(String uuid, long attemptStartDate) {
        Map<String, Object> params = new HashMap<>();
        params.put(USER_UUID, uuid);
        params.put("attempt_date", attemptStartDate);

        return namedParameterJdbcTemplate.query(SELECT_FAILED_ATTEMPTS_BY_USER_SQL, params,
                new BeanPropertyRowMapper<>(FailedLoginAttempt.class));

    }

    public FailedLoginAttempt insertFailedLoginAttempt(FailedLoginAttempt failedLoginAttempt) {
        Map<String, Object> inputs = new HashMap<>();
        inputs.put(USER_UUID, failedLoginAttempt.getUserUuid());
        inputs.put("ip", failedLoginAttempt.getIp());
        inputs.put("attempt_date", failedLoginAttempt.getAttemptDate());
        inputs.put("active", failedLoginAttempt.isActive());

        namedParameterJdbcTemplate.update(UserTypeQueryBuilder.INSERT_FAILED_ATTEMPTS_SQL, inputs);

        return failedLoginAttempt;
    }

    public void resetFailedLoginAttemptsForUser(String uuid) {

        namedParameterJdbcTemplate.update(UserTypeQueryBuilder.UPDATE_FAILED_ATTEMPTS_SQL,
                Collections.singletonMap(USER_UUID, uuid));
    }


    /**
     * Fetch roles by role codes
     *
     * @param roleCodes role code for which roles need to be retrieved
     * @param tenantId  tenant id of the roles
     * @return enriched roles
     */
    private Set<Role> fetchRolesByCode(Set<String> roleCodes, String tenantId) {


        Set<Role> validatedRoles = roleRepository.findRolesByCode(roleCodes, tenantId);

        return validatedRoles;
    }

    private void validateAndEnrichRoles(List<User> users) {

        if (users.isEmpty())
            return;

        Map<String, Role> roleCodeMap = fetchRolesFromMdms(users);

        for (User user : users) {
            if (!isNull(user.getRoles())) {
                for (Role role : user.getRoles()) {
                    if (roleCodeMap.containsKey(role.getCode())) {
                        role.setDescription(roleCodeMap.get(role.getCode()).getDescription());
                        role.setName(roleCodeMap.get(role.getCode()).getName());
                        if (isNull(role.getTenantId()))
                            role.setTenantId(user.getTenantId());
                    } else {
                        log.error("Role : {} is invalid", role);
                        throw new CustomException("INVALID_ROLE", "Unable to validate role from MDMS");
                    }
                }
            }
        }
    }

    private void enrichRoles(List<User> users) {
        log.info("enrichRoles called with {} users", users.size());

        if (users.isEmpty())
            return;

        for (User user : users) {
            log.info("enrichRoles - User {} (UUID: {}) has {} roles before enrichment",
                    user.getId(), user.getUuid(), roleCount(user));
            if (user.getRoles() != null) {
                for (Role role : user.getRoles()) {
                    log.info("  - Role: code={}, tenantId={}, name={}", role.getCode(), role.getTenantId(), role.getName());
                }
            }
        }

        Map<String, Role> roleCodeMap = fetchRolesFromMdms(users);
        log.info("enrichRoles - fetched {} role definitions from MDMS", roleCodeMap.size());

        for (User user : users) {
            if (!isNull(user.getRoles())) {
                for (Role role : user.getRoles()) {
                    if (roleCodeMap.containsKey(role.getCode())) {
                        log.debug("Enriching role {} with name and description", role.getCode());
                        role.setDescription(roleCodeMap.get(role.getCode()).getDescription());
                        role.setName(roleCodeMap.get(role.getCode()).getName());
                    } else {
                        log.warn("Role code {} not found in MDMS", role.getCode());
                    }
                }
            } else {
                log.warn("User {} (UUID: {}) has null roles", user.getId(), user.getUuid());
            }
        }
    }

    private Map<String, Role> fetchRolesFromMdms(List<User> users) {

        Set<String> roleCodes = new HashSet<>();

        for (User user : users) {
            if (!isNull(user.getRoles()) && !user.getRoles().isEmpty()) {
                for (Role role : user.getRoles())
                    roleCodes.add(role.getCode());
            }
        }

        if (roleCodes.isEmpty())
            return Collections.emptyMap();

        Set<Role> validatedRoles = fetchRolesByCode(roleCodes, getStateLevelTenant(users.get(0).getTenantId()));

        Map<String, Role> roleCodeMap = new HashMap<>();

        for (Role validatedRole : validatedRoles)
            roleCodeMap.put(validatedRole.getCode(), validatedRole);

        return roleCodeMap;
    }


    /**
     * api will do the mapping between user and role.
     *
     * @param entityUser
     */
    private void saveUserRoles(User entityUser) {
        List<Map<String, Object>> batchValues = new ArrayList<>(entityUser.getRoles().size());

        for (Role role : entityUser.getRoles()) {
            batchValues.add(
                    new MapSqlParameterSource("role_code", role.getCode())
                            .addValue("role_tenantid", role.getTenantId())
                            .addValue("user_id", entityUser.getId())
                            .addValue("user_tenantid", entityUser.getTenantId())
                            .addValue("lastmodifieddate", currentDate())
                            .getValues());
        }
        namedParameterJdbcTemplate.batchUpdate(RoleQueryBuilder.INSERT_USER_ROLES,
                batchValues.toArray(Map[]::new));
    }

    /**
     * api will persist the user.
     *
     * @param entityUser
     * @return
     */
    private User save(User entityUser) {

        Map<String, Object> userInputs = new HashMap<>();

        userInputs.put("id", entityUser.getId());
        userInputs.put("uuid", entityUser.getUuid());
        userInputs.put("digilockerid", entityUser.getDigilockerid());
        userInputs.put(TENANTID, entityUser.getTenantId());
        userInputs.put("salutation", entityUser.getSalutation());
        userInputs.put("dob", entityUser.getDob());
        userInputs.put("locale", entityUser.getLocale());
        userInputs.put(USERNAME, entityUser.getUsername());
        userInputs.put("password", entityUser.getPassword());
        userInputs.put("pwdexpirydate", entityUser.getPasswordExpiryDate());
        userInputs.put("mobilenumber", entityUser.getMobileNumber());
        userInputs.put("altcontactnumber", entityUser.getAltContactNumber());
        userInputs.put("emailid", entityUser.getEmailId());
        userInputs.put("active", entityUser.getActive());
        userInputs.put("name", entityUser.getName());

        userInputs.put("gender", genderToDbValue(entityUser.getGender()));

        userInputs.put("pan", entityUser.getPan());
        userInputs.put("aadhaarnumber", entityUser.getAadhaarNumber());

        putEnumAsString(userInputs, "type", entityUser.getType(), UserType.values());

        userInputs.put("guardian", entityUser.getGuardian());
        putEnumAsString(userInputs, "guardianrelation", entityUser.getGuardianRelation(), GuardianRelation.values());
        userInputs.put("signature", entityUser.getSignature());
        userInputs.put("accountlocked", entityUser.getAccountLocked());

        putEnumAsString(userInputs, "bloodgroup", entityUser.getBloodGroup(), BloodGroup.values());

        userInputs.put("photo", entityUser.getPhoto());
        userInputs.put("identificationmark", entityUser.getIdentificationMark());
        userInputs.put("createddate", entityUser.getCreatedDate());
        userInputs.put("lastmodifieddate", entityUser.getLastModifiedDate());
        userInputs.put("createdby", entityUser.getLoggedInUserId());
        userInputs.put("lastmodifiedby", entityUser.getLoggedInUserId());
        userInputs.put(ALTERNATEMOBILENUMBER, entityUser.getAlternateMobileNumber());

        namedParameterJdbcTemplate.update(userTypeQueryBuilder.getInsertUserQuery(), userInputs);
        return entityUser;
    }

    /**
     * This api will return the next generate sequence of eg_user
     *
     * @return
     */
    private Long getNextSequence() {
        Long sequence = jdbcTemplate.queryForObject(SELECT_NEXT_SEQUENCE_USER, Long.class);
        if (sequence == null) {
            throw new IllegalStateException("Failed to obtain next user sequence value");
        }
        return sequence;
    }

    /**
     * This api will save addresses for particular user.
     *
     * @param address
     * @param userId
     * @param tenantId
     * @return
     */
    private Address saveAddress(Address address, Long userId, String tenantId) {
        if (address != null) {
            addressRepository.create(address, userId, tenantId);
            return address;
        }
        return null;
    }


    /**
     * api will update the user Roles.
     *
     * @param user
     */
    private void updateRoles(User user) {
        Map<String, Object> roleInputs = new HashMap<>();
        roleInputs.put("user_id", user.getId());
        roleInputs.put("user_tenantid", user.getTenantId());
        namedParameterJdbcTemplate.update(RoleQueryBuilder.DELETE_USER_ROLES, roleInputs);
        saveUserRoles(user);
    }

    private String getStateLevelTenant(String tenantId) {
        return tenantId.split("\\.")[0];
    }

	
	private void updateAuditDetails(User oldUser, long userId, String uuid) {
		auditRepository.auditUser(oldUser,userId,uuid);
		
	}

    /**
     * this method will create the user with address part of v2.
     *
     * @param user
     * @return
     */
    public User createWithAddressV2(User user) {
        validateAndEnrichRoles(Collections.singletonList(user));
        final Long newId = getNextSequence();
        user.setId(newId);
        user.setUuid(UUID.randomUUID().toString());
        user.setCreatedDate(currentDate());
        user.setLastModifiedDate(currentDate());
        user.setCreatedBy(user.getLoggedInUserId());
        user.setLastModifiedBy(user.getLoggedInUserId());
        final User savedUser = save(user); // this will remain same as create
        if (!user.getRoles().isEmpty()) {
            saveUserRoles(user);
        }
        
        if (user.getAddresses() != null && !user.getAddresses().isEmpty()) {
            log.info("Processing {} addresses for user: {}", user.getAddresses().size(), user.getUsername());
            for (Address address : user.getAddresses()) {
                saveAddressV2IfValid(address, savedUser);
            }
        }
        return savedUser;
    }

    /**
     * This method will save addresses for particular user.
     *
     * @param address
     * @param userId
     * @param tenantId
     * @return
     */
    private Address saveAddressV2(Address address, Long userId, String tenantId) {
        if (address != null) {
            addressRepository.createAddressV2(address, userId, tenantId);
            return address;
        }
        return null;
    }

    /**
     * method will update the user details with address object with new fields v2.
     *
     * @param user
     * @param uuid
     * @param
     * @return
     */
    public void updateV2(final User user, User oldUser, long userId, String uuid) {


        Map<String, Object> updateuserInputs = new HashMap<>();

        updateuserInputs.put(USERNAME, oldUser.getUsername());
        updateuserInputs.put("type", oldUser.getType().toString());
        updateuserInputs.put(TENANTID, oldUser.getTenantId());
        updateuserInputs.put("AadhaarNumber", user.getAadhaarNumber());

        populateStandardUserUpdateFields(updateuserInputs, user, oldUser, userId);

        updateAuditDetails(oldUser, userId, uuid);

        namedParameterJdbcTemplate.update(userTypeQueryBuilder.getUpdateUserQuery(), updateuserInputs);// This step will remain same as it is updating the user details only
        if (user.getRoles() != null && !CollectionUtils.isEmpty(user.getRoles()) && !oldUser.getRoles().equals(user.getRoles())) {
            validateAndEnrichRoles(Collections.singletonList(user));
            updateRoles(user);
        }
    }

    /**
     * Retrieves a list of users along with their addresses based on the provided search criteria.
     *
     * This method filters users by role codes and tenant ID if specified, constructs the appropriate query,
     * fetches user details including address information using a result set extractor, and then enriches
     * the user objects with their associated roles before returning the final user list.
     *
     * @param userSearch The criteria used to filter users.
     * @return A list of users matching the search criteria, with addresses and roles populated.
     */
    public List<User> findAllV2(UserSearchCriteria userSearch) {
        final List<Object> preparedStatementValues = new ArrayList<>();
        Optional<List<User>> roleFilterEarlyResult = applyRoleSearchFilter(userSearch);
        if (roleFilterEarlyResult.isPresent()) {
            return roleFilterEarlyResult.get();
        }
        // Getting V2 query to bring all new fields of address object in user object
        String queryStr = userTypeQueryBuilder.getQueryV2(userSearch, preparedStatementValues);
        log.debug(queryStr);
        // using new row mapper to get all new fields of address object in user object
        List<User> users = jdbcTemplate.query(queryStr, preparedStatementValues.toArray(), userResultSetExtractorV2);
        enrichRoles(users);

        return users;
    }

    public Long getUserIdByUuid(String userUuid) {
        String query = userTypeQueryBuilder.getUserIdByUuid();
        MapSqlParameterSource params = new MapSqlParameterSource("uuid", userUuid);
        Long userId = namedParameterJdbcTemplate.queryForObject(query, params, Long.class);
        if (userId == null) {
            throw new IllegalStateException("No user id found for uuid: " + userUuid);
        }
        return userId;
    }

    /**
     * Helper method to save address if it has valid required fields
     */
    private void saveAddressIfValid(Address address, User savedUser, String addressType) {
        if (shouldPersistAddress(address)) {
            log.info("Saving {} address for user: {}", addressType, savedUser.getUsername());
            Address savedAddress = saveAddress(address, savedUser.getId(), savedUser.getTenantId());
            if ("correspondence".equals(addressType)) {
                savedUser.setCorrespondenceAddress(savedAddress);
            } else if ("permanent".equals(addressType)) {
                savedUser.setPermanentAddress(savedAddress);
            }
        } else {
            log.info("Skipping {} address persistence - missing required fields (city, pincode, or address) for user: {}", 
                    addressType, savedUser.getUsername());
        }
    }

    /**
     * Helper method to save V2 address if it has valid required fields
     */
    private void saveAddressV2IfValid(Address address, User savedUser) {
        if (shouldPersistAddress(address)) {
            log.info("Saving address with type: {} for user: {}", address.getType(), savedUser.getUsername());
            Address responseAddress = saveAddressV2(address, savedUser.getId(), savedUser.getTenantId());
            savedUser.addAddressItem(responseAddress);
        } else {
            log.info("Skipping address persistence for type: {} - missing required fields (city, pincode, or address) for user: {}", 
                    addressTypeLabel(address), savedUser.getUsername());
        }
    }

    private static Date currentDate() {
        return Date.from(Instant.now());
    }

    private static int roleCount(User user) {
        if (user.getRoles() == null) {
            return 0;
        }
        return user.getRoles().size();
    }

    private boolean shouldPersistAddress(Address address) {
        if (address == null) {
            return false;
        }
        if (!addressMandatoryFieldsEnabled) {
            return true;
        }
        return address.isNotEmpty();
    }

    private static String addressTypeLabel(Address address) {
        if (address == null) {
            return "null";
        }
        return String.valueOf(address.getType());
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

    private static void putBloodGroupForUpdate(Map<String, Object> updateuserInputs, User user, User oldUser) {
        if (user.getBloodGroup() != null) {
            putEnumAsString(updateuserInputs, BLOOD_GROUP, user.getBloodGroup(), BloodGroup.values());
        } else if (oldUser != null && oldUser.getBloodGroup() != null) {
            putEnumAsString(updateuserInputs, BLOOD_GROUP, oldUser.getBloodGroup(), BloodGroup.values());
        } else {
            updateuserInputs.put(BLOOD_GROUP, "");
        }
    }

    private static void putGenderForUpdate(Map<String, Object> updateuserInputs, User user) {
        updateuserInputs.put("Gender", genderToDbValue(user.getGender()));
    }

    private static void putAccountLockedFields(Map<String, Object> updateuserInputs, User user, User oldUser) {
        if (isNull(user.getAccountLocked())) {
            updateuserInputs.put(ACCOUNT_LOCKED, oldUser.getAccountLocked());
        } else {
            updateuserInputs.put(ACCOUNT_LOCKED, user.getAccountLocked());
        }
        if (isNull(user.getAccountLockedDate())) {
            updateuserInputs.put(ACCOUNT_LOCKED_DATE, oldUser.getAccountLockedDate());
        } else {
            updateuserInputs.put(ACCOUNT_LOCKED_DATE, user.getAccountLockedDate());
        }
    }

    private void populateStandardUserUpdateFields(Map<String, Object> updateuserInputs, User user, User oldUser, long userId) {
        putAccountLockedFields(updateuserInputs, user, oldUser);
        updateuserInputs.put("Active", user.getActive());
        updateuserInputs.put("AltContactNumber", user.getAltContactNumber());
        putBloodGroupForUpdate(updateuserInputs, user, oldUser);
        if (user.getDob() != null) {
            updateuserInputs.put("Dob", user.getDob());
        } else {
            updateuserInputs.put("Dob", oldUser.getDob());
        }
        updateuserInputs.put("EmailId", user.getEmailId());
        putGenderForUpdate(updateuserInputs, user);
        updateuserInputs.put("Guardian", user.getGuardian());
        putEnumAsString(updateuserInputs, "GuardianRelation", user.getGuardianRelation(), GuardianRelation.values());
        updateuserInputs.put("IdentificationMark", user.getIdentificationMark());
        updateuserInputs.put("Locale", user.getLocale());
        if (user.getMobileNumber() != null) {
            updateuserInputs.put(MOBILE_NUMBER, user.getMobileNumber());
        } else {
            updateuserInputs.put(MOBILE_NUMBER, oldUser.getMobileNumber());
        }
        updateuserInputs.put("Name", user.getName());
        updateuserInputs.put("Pan", user.getPan());
        if (!isEmpty(user.getPassword())) {
            updateuserInputs.put(PASSWORD, user.getPassword());
        } else {
            updateuserInputs.put(PASSWORD, oldUser.getPassword());
        }
        if (oldUser != null && user.getPhoto() != null && user.getPhoto().contains("http")) {
            updateuserInputs.put(PHOTO, oldUser.getPhoto());
        } else {
            updateuserInputs.put(PHOTO, user.getPhoto());
        }
        if (user.getPasswordExpiryDate() != null) {
            updateuserInputs.put(PASSWORD_EXPIRY_DATE, user.getPasswordExpiryDate());
        } else {
            updateuserInputs.put(PASSWORD_EXPIRY_DATE, oldUser.getPasswordExpiryDate());
        }
        updateuserInputs.put("Salutation", user.getSalutation());
        updateuserInputs.put("Signature", user.getSignature());
        updateuserInputs.put("Title", user.getTitle());
        if (user.getType() != null) {
            putEnumAsString(updateuserInputs, "Type", user.getType(), UserType.values());
        } else {
            updateuserInputs.put("Type", oldUser.getType().toString());
        }
        updateuserInputs.put(ALTERNATEMOBILENUMBER, user.getAlternateMobileNumber());
        updateuserInputs.put("LastModifiedDate", currentDate());
        updateuserInputs.put("LastModifiedBy", userId);
    }

    private Optional<List<User>> applyRoleSearchFilter(UserSearchCriteria userSearch) {
        if (isEmpty(userSearch.getRoleCodes()) || userSearch.getTenantId() == null) {
            return Optional.empty();
        }
        List<Long> userIds = findUsersWithRole(userSearch);
        if (CollectionUtils.isEmpty(userIds)) {
            return Optional.of(new ArrayList<>());
        }
        if (CollectionUtils.isEmpty(userSearch.getId())) {
            userSearch.setId(userIds);
        } else {
            userSearch.setId(userSearch.getId().stream().filter(userIds::contains).toList());
            if (CollectionUtils.isEmpty(userSearch.getId())) {
                return Optional.of(new ArrayList<>());
            }
        }
        userSearch.setTenantId(null);
        userSearch.setRoleCodes(null);
        return Optional.empty();
    }
}
