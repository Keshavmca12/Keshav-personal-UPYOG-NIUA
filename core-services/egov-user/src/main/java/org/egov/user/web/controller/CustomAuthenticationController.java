package org.egov.user.web.controller;

import lombok.extern.slf4j.Slf4j;
import org.egov.common.contract.request.RequestInfo;
import org.egov.user.domain.model.SecureUser;
import org.egov.user.domain.model.User;
import org.egov.user.domain.model.enums.UserType;
import org.egov.user.domain.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpServletRequest;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/oauth")
@Slf4j
public class CustomAuthenticationController {

    private static final String CLIENT_CREDENTIALS = "client_credentials";
    private static final String SERVER_ERROR = "server_error";
    private static final String TENANT_ID = "tenantId";
    private static final String USER_TYPE = "userType";
    private static final String SCOPE = "scope";
    private static final String IS_INTERNAL = "isInternal";
    private static final String RESPONSE_INFO = "ResponseInfo";
    private static final String ACCESS_TOKEN = "access_token";
    private static final String ACCESS_TOKEN_REDIS_PREFIX = "access_token:";
    private static final String TOKEN_TYPE = "token_type";
    private static final String READ_WRITE = "read write";
    private static final String GRANT_TYPE = "grant_type";
    private static final String OPAQUE = "opaque";
    private static final String USER_NAME = "userName";
    private static final String ACTIVE = "active";
    private static final String USER_REQUEST = "UserRequest";
    private static final String USER_ID = "userId";
    private static final String ACCESS_TOKEN_GENERATED_SUCCESSFULLY = "Access Token generated successfully";
    private static final String HTTP_LOCALHOST_8080 = "http://localhost:8080";
    private static final String EGOV_USER_CLIENT = "egov-user-client";
    private static final String REFRESH_TOKEN = "refresh_token";
    private static final String REFRESH_TOKEN_REDIS_PREFIX = "refresh_token:";
    private static final String ERROR = "error";
    @Autowired
    private AuthenticationManager authenticationManager;

    @Autowired
    private JwtEncoder jwtEncoder;

    @Autowired
    private UserService userService;

    @Value("${access.token.validity.in.minutes}")
    private int accessTokenValidityInMinutes;

    @Value("${refresh.token.validity.in.minutes}")
    private int refreshTokenValidityInMinutes;

    @Value("${oauth2.token.format:jwt}")
    private String tokenFormat;

    @Autowired
    private RedisTemplate<String, Object> redisTemplate;

    @PostMapping("/token")
    public ResponseEntity<?> authenticate(@RequestParam("grant_type") String grantType,
                                        @RequestParam(value = "username", required = false) String username,
                                        @RequestParam(value = "password", required = false) String password,
                                        @RequestParam(value = "tenantId", required = false) String tenantId,
                                        @RequestParam(value = "userType", required = false) String userType,
                                        @RequestParam(value = "scope", required = false) String scope,
                                        @RequestParam(value = "isInternal", required = false) String isInternal,
                                        HttpServletRequest request) {

        log.info("Custom token endpoint called with grant_type: {}", grantType);

        try {
            if ("password".equals(grantType)) {
                return handlePasswordGrant(username, password, tenantId, userType, scope, request);
            } else if (CLIENT_CREDENTIALS.equals(grantType)) {
                return handleClientCredentialsGrant(scope);
            } else {
                return ResponseEntity.badRequest()
                    .body(createErrorResponse("unsupported_grant_type", "Grant type not supported: " + grantType));
            }
        } catch (BadCredentialsException e) {
            log.error("Authentication failed for user: {}", username, e);
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(createErrorResponse("invalid_grant", "Invalid username or password"));
        } catch (Exception e) {
            log.error("Token generation failed", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(createErrorResponse(SERVER_ERROR, "Token generation failed: " + e.getMessage()));
        }
    }

    private ResponseEntity<?> handlePasswordGrant(String username, String password,
                                                String tenantId, String userType,
                                                String scope, HttpServletRequest request) {

        // CRITICAL FIX: Fallback to HttpServletRequest parameters if @RequestParam didn't capture them
        // This handles cases where parameters might be in different encoding or Content-Type
        // Pattern already proven working in line 114 of this same controller
        if (username == null) {
            username = request.getParameter("username");
            // Support citizen login with mobileNumber parameter (common in UPYOG frontends)
            if (username == null) {
                username = request.getParameter("mobileNumber");
                if (username != null) {
                    log.info("Using mobileNumber parameter as username for login");
                }
            }
        }
        if (password == null) {
            password = request.getParameter("password");
        }
        if (tenantId == null) {
            tenantId = request.getParameter(TENANT_ID);
        }
        if (userType == null) {
            userType = request.getParameter(USER_TYPE);
        }
        if (scope == null) {
            scope = request.getParameter(SCOPE);
        }

        log.info("Handling password grant for user: {} in tenant: {} with userType: {}", username, tenantId, userType);

        if (username == null || password == null || tenantId == null || userType == null) {
            log.error("Missing required parameters after fallback - username: {}, password: {}, tenantId: {}, userType: {}",
                     username != null, password != null, tenantId, userType);
            return ResponseEntity.badRequest()
                .body(createErrorResponse("invalid_request", "Missing required parameters"));
        }

        try {
            // Create authentication token with details
            UsernamePasswordAuthenticationToken authToken = 
                new UsernamePasswordAuthenticationToken(username, password);
            
            // Set additional details for custom authentication provider
            Map<String, Object> details = new HashMap<>();
            details.put(TENANT_ID, tenantId);
            details.put(USER_TYPE, userType);
            // Only set isInternal if it was explicitly passed as a parameter
            // Never hardcode it to "true" for regular user login
            if (request.getParameter(IS_INTERNAL) != null) {
                details.put(IS_INTERNAL, request.getParameter(IS_INTERNAL));
            }
            authToken.setDetails(details);
            
            // Authenticate using existing providers
            Authentication authentication = authenticationManager.authenticate(authToken);
            
            if (authentication.isAuthenticated() && authentication.getPrincipal() instanceof SecureUser) {
                SecureUser secureUser = (SecureUser) authentication.getPrincipal();
                
                // Reset failed login attempts - SecureUser.getUser() returns contract User
                if (secureUser.getUser() != null && secureUser.getUser().getUuid() != null) {
                    try {
                        // SecureUser.getUser() already returns the contract User type
                        userService.resetFailedLoginAttempts(secureUser.getUser());
                    } catch (Exception e) {
                        log.warn("Could not reset failed login attempts for user: {} - {}", username, e.getMessage());
                    }
                }
                
                // Generate tokens
                String accessToken = generateAccessToken(secureUser, scope);
                String refreshToken = generateRefreshToken(secureUser);

                Map<String, Object> response = createSuccessResponse(accessToken, refreshToken, scope, secureUser);
                
                log.info("Successfully generated tokens for user: {}", username);
                return ResponseEntity.status(HttpStatus.OK).body(response);
            } else {
                throw new BadCredentialsException("Authentication failed - invalid user type");
            }
            
        } catch (AuthenticationException e) {
            log.warn("Authentication failed for user: {} - {}", username, e.getMessage());
            
            // Handle failed login using existing service
            try {
                RequestInfo requestInfo = RequestInfo.builder()
                    .action("authenticate")
                    .ts(System.currentTimeMillis())
                    .build();
                User user = userService.getUniqueUser(username, tenantId, UserType.fromValue(userType), requestInfo);
                if (user != null) {
                    userService.handleFailedLogin(user, getClientIpAddress(request), requestInfo);
                }
            } catch (Exception ex) {
                log.warn("Could not handle failed login for user: {} - {}", username, ex.getMessage());
            }
            
            throw new BadCredentialsException("Invalid username or password");
        } catch (Exception e) {
            log.error("Unexpected error during password grant", e);
            throw new RuntimeException("Authentication failed", e);
        }
    }

    private ResponseEntity<?> handleClientCredentialsGrant(String scope) {
        log.info("Handling client credentials grant");
        
        try {
            String accessToken = generateClientCredentialsToken(scope);
            
            Map<String, Object> response = new HashMap<>();
            response.put(ACCESS_TOKEN, accessToken);
            response.put(TOKEN_TYPE, "Bearer");
            response.put("expires_in", accessTokenValidityInMinutes * 60);
            response.put(SCOPE, scope != null ? scope : READ_WRITE);
            
            Map<String, Object> responseInfo = createResponseInfo("Client Access Token generated successfully");
            response.put(RESPONSE_INFO, responseInfo);
            response.put(GRANT_TYPE, CLIENT_CREDENTIALS);
            
            return ResponseEntity.status(HttpStatus.OK).body(response);
        } catch (Exception e) {
            log.error("Error generating client credentials token", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(createErrorResponse(SERVER_ERROR, "Failed to generate client credentials token"));
        }
    }

    /**
     * Convert domain User to contract User for UserService method compatibility
     */

    private String generateAccessToken(SecureUser secureUser, String scope) {
        if (OPAQUE.equals(tokenFormat)) {
            return generateOpaqueAccessToken(secureUser, scope);
        } else {
            return generateJwtAccessToken(secureUser, scope);
        }
    }

    private String generateOpaqueAccessToken(SecureUser secureUser, String scope) {
        // Generate UUID-based token
        String tokenValue = java.util.UUID.randomUUID().toString();

        // Store token metadata in Redis
        Map<String, Object> tokenMetadata = new HashMap<>();

        org.egov.user.web.contract.auth.User user = secureUser.getUser();
        if (user != null) {
            // CRITICAL FIX: Decrypt user data BEFORE storing in Redis
            // This ensures that subsequent token lookups (_details endpoint) have decrypted data
            // Without this, CITIZEN users get encrypted mobile numbers in token metadata
            // because ABAC policy cannot validate "Self" purpose with encrypted identifiers in RequestInfo
            org.egov.user.web.contract.auth.User userToStore = user;
            try {
                log.info("REDIS STORE: Attempting to decrypt user data before storing. User ID: {}, Type: {}",
                    user.getId(), user.getType());
                org.egov.user.domain.model.User domainUser = convertContractToDomainUser(user);
                org.egov.user.domain.model.User decryptedDomainUser = userService.decryptUserWithContext(domainUser, user);
                userToStore = convertToContractUser(decryptedDomainUser);

                // Check if mobile number was successfully decrypted
                boolean mobileDecrypted = userToStore.getMobileNumber() != null &&
                    !userToStore.getMobileNumber().contains("|");
                log.info("REDIS STORE: User data decryption completed. Mobile decrypted: {}, UserName decrypted: {}",
                    mobileDecrypted,
                    userToStore.getUserName() != null && !userToStore.getUserName().contains("|"));
            } catch (Exception e) {
                log.warn("REDIS STORE: Failed to decrypt user data, storing encrypted data. Error: {} - {}",
                    e.getClass().getSimpleName(), e.getMessage());
                // Fall back to storing encrypted data (maintains backward compatibility)
                userToStore = user;
            }

            // Log roles before storing
            log.info("REDIS STORE: User {} has {} roles", userToStore.getUserName(),
                     userToStore.getRoles() != null ? userToStore.getRoles().size() : "null");

            // Store minimal user data (now decrypted if decryption succeeded)
            Map<String, Object> userInfo = new HashMap<>();
            userInfo.put("id", userToStore.getId());
            userInfo.put("uuid", userToStore.getUuid());
            userInfo.put(USER_NAME, userToStore.getUserName());
            userInfo.put("name", userToStore.getName());
            userInfo.put("mobileNumber", userToStore.getMobileNumber());
            userInfo.put("emailId", userToStore.getEmailId());
            userInfo.put("locale", userToStore.getLocale());
            userInfo.put("type", userToStore.getType());
            userInfo.put(TENANT_ID, userToStore.getTenantId());
            userInfo.put(ACTIVE, userToStore.isActive());

            // CRITICAL FIX: Convert roles to serializable format for Redis
            // Redis cannot properly serialize/deserialize Set<Role> objects
            // So we convert to List<Map<String, String>> which preserves all role data
            if (userToStore.getRoles() != null && !userToStore.getRoles().isEmpty()) {
                java.util.List<Map<String, String>> rolesList = userToStore.getRoles().stream()
                    .map(role -> {
                        Map<String, String> roleMap = new HashMap<>();
                        roleMap.put("code", role.getCode());
                        roleMap.put("name", role.getName());
                        roleMap.put(TENANT_ID, role.getTenantId());
                        return roleMap;
                    })
                    .toList();
                userInfo.put("roles", rolesList);
                log.info("REDIS STORE: Converted {} roles to Map format for Redis storage", rolesList.size());
                rolesList.forEach(roleMap ->
                    log.info("  REDIS STORE: Storing role - code: {}, name: {}, tenantId: {}",
                        roleMap.get("code"), roleMap.get("name"), roleMap.get(TENANT_ID))
                );
            } else {
                userInfo.put("roles", new java.util.ArrayList<>());
                log.warn("REDIS STORE: User has null/empty roles, storing empty list");
            }

            tokenMetadata.put(USER_REQUEST, userInfo);
            tokenMetadata.put(USER_ID, userToStore.getId());
            tokenMetadata.put(USER_NAME, userToStore.getUserName());
            tokenMetadata.put(USER_TYPE, userToStore.getType());
            tokenMetadata.put(TENANT_ID, userToStore.getTenantId());
        }
        
        // Add ResponseInfo
        Map<String, Object> responseInfo = createResponseInfo(ACCESS_TOKEN_GENERATED_SUCCESSFULLY);
        tokenMetadata.put(RESPONSE_INFO, responseInfo);
        tokenMetadata.put(SCOPE, scope != null ? scope : READ_WRITE);
        tokenMetadata.put(TOKEN_TYPE, ACCESS_TOKEN);

        // Store in Redis with expiration
        String key = ACCESS_TOKEN_REDIS_PREFIX + tokenValue;
        redisTemplate.opsForValue().set(key, tokenMetadata, accessTokenValidityInMinutes, java.util.concurrent.TimeUnit.MINUTES);
        
        return tokenValue;
    }

    private String generateJwtAccessToken(SecureUser secureUser, String scope) {
        Instant now = Instant.now();
        Instant expiry = now.plus(accessTokenValidityInMinutes, ChronoUnit.MINUTES);
        
        JwtClaimsSet.Builder claimsBuilder = JwtClaimsSet.builder()
            .issuer(HTTP_LOCALHOST_8080)
            .subject(secureUser.getUsername())
            .audience(java.util.List.of(EGOV_USER_CLIENT))
            .issuedAt(now)
            .expiresAt(expiry)
            .claim(SCOPE, scope != null ? scope : READ_WRITE)
            .claim(TOKEN_TYPE, ACCESS_TOKEN);

        // Add user-specific claims - SecureUser.getUser() returns contract User
        org.egov.user.web.contract.auth.User user = secureUser.getUser();
        if (user != null) {
            claimsBuilder
                .claim(USER_ID, user.getId())
                .claim(USER_NAME, user.getUserName())
                .claim(USER_TYPE, user.getType())
                .claim(TENANT_ID, user.getTenantId())
                .claim(USER_REQUEST, user);
        }

        // Add ResponseInfo
        Map<String, Object> responseInfo = createResponseInfo(ACCESS_TOKEN_GENERATED_SUCCESSFULLY);
        claimsBuilder.claim(RESPONSE_INFO, responseInfo);

        JwtClaimsSet claims = claimsBuilder.build();
        return this.jwtEncoder.encode(JwtEncoderParameters.from(claims)).getTokenValue();
    }

    private String generateRefreshToken(SecureUser secureUser) {
        if (OPAQUE.equals(tokenFormat)) {
            return generateOpaqueRefreshToken(secureUser);
        } else {
            return generateJwtRefreshToken(secureUser);
        }
    }

    private String generateOpaqueRefreshToken(SecureUser secureUser) {
        // Generate UUID-based refresh token
        String tokenValue = java.util.UUID.randomUUID().toString();
        
        // Store refresh token metadata in Redis
        Map<String, Object> tokenMetadata = new HashMap<>();
        tokenMetadata.put("tokenType", REFRESH_TOKEN);
        tokenMetadata.put("issuedAt", Instant.now().toEpochMilli());
        
        // Store minimal data for refresh tokens
        if (secureUser != null) {
            tokenMetadata.put("subject", secureUser.getUsername());
            org.egov.user.web.contract.auth.User user = secureUser.getUser();
            if (user != null) {
                tokenMetadata.put(USER_ID, user.getId());
                tokenMetadata.put(TENANT_ID, user.getTenantId());
            }
        }
        
        // Store in Redis with expiration
        String key = REFRESH_TOKEN_REDIS_PREFIX + tokenValue;
        redisTemplate.opsForValue().set(key, tokenMetadata, refreshTokenValidityInMinutes, java.util.concurrent.TimeUnit.MINUTES);
        
        return tokenValue;
    }

    private String generateJwtRefreshToken(SecureUser secureUser) {
        Instant now = Instant.now();
        Instant expiry = now.plus(refreshTokenValidityInMinutes, ChronoUnit.MINUTES);
        
        org.egov.user.web.contract.auth.User user = secureUser.getUser();
        JwtClaimsSet.Builder claimsBuilder = JwtClaimsSet.builder()
            .issuer(HTTP_LOCALHOST_8080)
            .subject(secureUser.getUsername())
            .audience(java.util.List.of(EGOV_USER_CLIENT))
            .issuedAt(now)
            .expiresAt(expiry)
            .claim(TOKEN_TYPE, REFRESH_TOKEN);
        
        if (user != null) {
            claimsBuilder
                .claim(USER_ID, user.getId())
                .claim(TENANT_ID, user.getTenantId());
        }
        
        JwtClaimsSet claims = claimsBuilder.build();
        return this.jwtEncoder.encode(JwtEncoderParameters.from(claims)).getTokenValue();
    }

    private String generateClientCredentialsToken(String scope) {
        if (OPAQUE.equals(tokenFormat)) {
            return generateOpaqueClientCredentialsToken(scope);
        } else {
            return generateJwtClientCredentialsToken(scope);
        }
    }

    private String generateOpaqueClientCredentialsToken(String scope) {
        // Generate UUID-based token for client credentials
        String tokenValue = java.util.UUID.randomUUID().toString();
        
        // Store token metadata in Redis
        Map<String, Object> tokenMetadata = new HashMap<>();
        tokenMetadata.put(SCOPE, scope != null ? scope : READ_WRITE);
        tokenMetadata.put(GRANT_TYPE, CLIENT_CREDENTIALS);
        tokenMetadata.put(TOKEN_TYPE, ACCESS_TOKEN);
        tokenMetadata.put("subject", EGOV_USER_CLIENT);
        
        // Add ResponseInfo
        Map<String, Object> responseInfo = createResponseInfo("Client Access Token generated successfully");
        tokenMetadata.put(RESPONSE_INFO, responseInfo);

        // Store in Redis with expiration
        String key = ACCESS_TOKEN_REDIS_PREFIX + tokenValue;
        redisTemplate.opsForValue().set(key, tokenMetadata, accessTokenValidityInMinutes, java.util.concurrent.TimeUnit.MINUTES);
        
        return tokenValue;
    }

    private String generateJwtClientCredentialsToken(String scope) {
        Instant now = Instant.now();
        Instant expiry = now.plus(accessTokenValidityInMinutes, ChronoUnit.MINUTES);
        
        JwtClaimsSet claims = JwtClaimsSet.builder()
            .issuer(HTTP_LOCALHOST_8080)
            .subject(EGOV_USER_CLIENT)
            .audience(java.util.List.of(EGOV_USER_CLIENT))
            .issuedAt(now)
            .expiresAt(expiry)
            .claim(SCOPE, scope != null ? scope : READ_WRITE)
            .claim(GRANT_TYPE, CLIENT_CREDENTIALS)
            .claim(TOKEN_TYPE, ACCESS_TOKEN)
            .build();

        return this.jwtEncoder.encode(JwtEncoderParameters.from(claims)).getTokenValue();
    }

    private Map<String, Object> createSuccessResponse(String accessToken, String refreshToken,
                                                    String scope, SecureUser secureUser) {
        Map<String, Object> response = new HashMap<>();
        response.put(ACCESS_TOKEN, accessToken);
        response.put(REFRESH_TOKEN, refreshToken);
        response.put(TOKEN_TYPE, "Bearer");
        response.put("expires_in", accessTokenValidityInMinutes * 60);
        response.put(SCOPE, scope != null ? scope : READ_WRITE);

        Map<String, Object> responseInfo = createResponseInfo(ACCESS_TOKEN_GENERATED_SUCCESSFULLY);
        response.put(RESPONSE_INFO, responseInfo);

        // UPDATED: User data is already decrypted in generateOpaqueAccessToken before storing in Redis
        // So we can use it directly without additional decryption
        // This was previously causing redundant decryption attempts
        org.egov.user.web.contract.auth.User contractUser = secureUser.getUser();
        if (contractUser != null) {
            // Check if data needs decryption (for backward compatibility or if stored before this fix)
            boolean needsDecryption = contractUser.getMobileNumber() != null &&
                contractUser.getMobileNumber().contains("|");

            if (needsDecryption) {
                log.info("Token response: User data appears encrypted, attempting decryption. User: {}",
                    contractUser.getId());
                try {
                    // Convert contract user to domain user for decryption
                    org.egov.user.domain.model.User domainUser = convertContractToDomainUser(contractUser);
                    // Decrypt user with proper authenticated context
                    org.egov.user.domain.model.User decryptedDomainUser = userService.decryptUserWithContext(domainUser, contractUser);
                    // Convert back to contract user for response
                    org.egov.user.web.contract.auth.User decryptedUser = convertToContractUser(decryptedDomainUser);
                    log.info("Token response: User data decrypted successfully");
                    response.put(USER_REQUEST, decryptedUser);
                } catch (Exception e) {
                    log.error("Token response: Failed to decrypt user data: {}", e.getMessage(), e);
                    log.info("Token response: Falling back to as-is user data");
                    response.put(USER_REQUEST, contractUser);
                }
            } else {
                // Data is already decrypted (new flow after this fix)
                log.info("Token response: User data already decrypted, using as-is. User: {}", contractUser.getId());
                response.put(USER_REQUEST, contractUser);
            }
        }

        return response;
    }

    /**
     * Convert contract User to domain User for decryption
     */
    private org.egov.user.domain.model.User convertContractToDomainUser(org.egov.user.web.contract.auth.User contractUser) {
        if (contractUser == null) {
            return null;
        }

        return org.egov.user.domain.model.User.builder()
            .id(contractUser.getId())
            .uuid(contractUser.getUuid())
            .username(contractUser.getUserName())
            .name(contractUser.getName())
            .mobileNumber(contractUser.getMobileNumber())
            .emailId(contractUser.getEmailId())
            .locale(contractUser.getLocale())
            .active(contractUser.isActive())
            .type(contractUser.getType() != null ? UserType.fromValue(contractUser.getType()) : null)
            .tenantId(contractUser.getTenantId())
            .roles(contractUser.getRoles() != null ?
                contractUser.getRoles().stream()
                    .map(role -> org.egov.user.domain.model.Role.builder()
                        .name(role.getName())
                        .code(role.getCode())
                        .tenantId(role.getTenantId())
                        .build())
                    .collect(Collectors.toSet()) : null)
            .build();
    }

    /**
     * Convert domain User to contract User
     */
    private org.egov.user.web.contract.auth.User convertToContractUser(org.egov.user.domain.model.User domainUser) {
        if (domainUser == null) {
            return null;
        }

        return org.egov.user.web.contract.auth.User.builder()
            .id(domainUser.getId())
            .uuid(domainUser.getUuid())
            .userName(domainUser.getUsername())
            .name(domainUser.getName())
            .mobileNumber(domainUser.getMobileNumber())
            .emailId(domainUser.getEmailId())
            .locale(domainUser.getLocale())
            .active(domainUser.getActive())
            .type(domainUser.getType() != null ? domainUser.getType().name() : null)
            .tenantId(domainUser.getTenantId())
            .roles(convertRoles(domainUser.getRoles()))
            .build();
    }

    /**
     * Convert domain Roles to contract Roles
     */
    private Set<org.egov.user.web.contract.auth.Role> convertRoles(Set<org.egov.user.domain.model.Role> domainRoles) {
        if (domainRoles == null) {
            return new HashSet<>();
        }

        return domainRoles.stream()
            .map(domainRole -> new org.egov.user.web.contract.auth.Role(domainRole))
            .collect(Collectors.toSet());
    }

    private Map<String, Object> createResponseInfo(String status) {
        Map<String, Object> responseInfo = new LinkedHashMap<>();
        responseInfo.put("api_id", "");
        responseInfo.put("ver", "1.0");
        responseInfo.put("ts", System.currentTimeMillis());
        responseInfo.put("res_msg_id", "");
        responseInfo.put("msg_id", "");
        responseInfo.put("status", status);
        return responseInfo;
    }

    private Map<String, Object> createErrorResponse(String error, String description) {
        Map<String, Object> errorResponse = new HashMap<>();
        errorResponse.put(ERROR, error);
        errorResponse.put("error_description", description);
        return errorResponse;
    }

    private String getClientIpAddress(HttpServletRequest request) {
        String xForwardedFor = request.getHeader("X-Forwarded-For");
        if (xForwardedFor != null && !xForwardedFor.isEmpty()) {
            return xForwardedFor.split(",")[0].trim();
        }
        
        String xRealIp = request.getHeader("X-Real-IP");
        if (xRealIp != null && !xRealIp.isEmpty()) {
            return xRealIp;
        }
        
        return request.getRemoteAddr();
    }

    /**
     * Token introspection endpoint for opaque tokens
     */
    @PostMapping("/introspect")
    public ResponseEntity<?> introspectToken(@RequestParam("token") String token,
                                           @RequestParam(value = "token_type_hint", required = false) String tokenTypeHint) {
        try {
            if (OPAQUE.equals(tokenFormat)) {
                // Handle opaque token introspection
                Map<String, Object> tokenMetadata;
                
                if (REFRESH_TOKEN.equals(tokenTypeHint)) {
                    String key = REFRESH_TOKEN_REDIS_PREFIX + token;
                    tokenMetadata = (Map<String, Object>) redisTemplate.opsForValue().get(key);
                } else {
                    // Default to access token
                    String key = ACCESS_TOKEN_REDIS_PREFIX + token;
                    tokenMetadata = (Map<String, Object>) redisTemplate.opsForValue().get(key);
                }
                
                if (tokenMetadata != null) {
                    Map<String, Object> response = new HashMap<>();
                    response.put(ACTIVE, true);
                    response.putAll(tokenMetadata);
                    return ResponseEntity.status(HttpStatus.OK).body(response);
                } else {
                    Map<String, Object> response = new HashMap<>();
                    response.put(ACTIVE, false);
                    return ResponseEntity.status(HttpStatus.OK).body(response);
                }
            } else {
                // For JWT tokens, return active=false as they are self-contained
                Map<String, Object> response = new HashMap<>();
                response.put(ACTIVE, false);
                response.put(ERROR, "JWT tokens do not require introspection");
                return ResponseEntity.status(HttpStatus.OK).body(response);
            }
        } catch (Exception e) {
            log.error("Error during token introspection", e);
            Map<String, Object> response = new HashMap<>();
            response.put(ACTIVE, false);
            response.put(ERROR, "introspection_failed");
            return ResponseEntity.status(HttpStatus.OK).body(response);
        }
    }

    /**
     * Token revocation endpoint
     */
    @PostMapping("/revoke")
    public ResponseEntity<?> revokeToken(@RequestParam("token") String token,
                                       @RequestParam(value = "token_type_hint", required = false) String tokenTypeHint) {
        try {
            if (OPAQUE.equals(tokenFormat)) {
                if (REFRESH_TOKEN.equals(tokenTypeHint)) {
                    String key = REFRESH_TOKEN_REDIS_PREFIX + token;
                    redisTemplate.delete(key);
                } else {
                    // Default to access token
                    String key = ACCESS_TOKEN_REDIS_PREFIX + token;
                    redisTemplate.delete(key);
                }
            }
            
            return ResponseEntity.status(HttpStatus.OK).build();
        } catch (Exception e) {
            log.error("Error during token revocation", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(createErrorResponse(SERVER_ERROR, "Failed to revoke token"));
        }
    }
}