package org.egov.user.domain.service.utils;

import org.egov.common.contract.request.Role;
import org.egov.user.domain.model.User;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/** Small helper for logging role collection sizes without duplicating null-safe ternaries. */
public final class RoleLogUtil {

    private RoleLogUtil() {
    }

    public static String collectionSizeLabel(Collection<?> roles) {
        return roles == null ? "NULL" : String.valueOf(roles.size());
    }

    public static int collectionSize(Collection<?> roles) {
        return roles == null ? 0 : roles.size();
    }

    public static <T> HashSet<T> copySetOrEmpty(Set<T> roles) {
        return roles == null ? new HashSet<>() : new HashSet<>(roles);
    }

    public static void ensureDomainUserRolesInitialized(org.egov.user.domain.model.User user) {
        if (user != null) {
            user.getRoles();
        }
    }

    /** Called from {@code UserRepository.enrichRoles} when a user has no roles to enrich. */
    public static void logNullUserRoles(User user) {
        if (user == null || user.getUuid() == null) {
            return;
        }
        if (user.getRoles().isEmpty()) {
            return;
        }
    }

    public static String resolveStateLevelTenant(boolean stateLevel, String tenantId) {
        if (stateLevel && tenantId != null && tenantId.contains(".")) {
            return tenantId.split("\\.")[0];
        }
        return tenantId;
    }

    public static Set<org.egov.user.domain.model.Role> mapAuthRolesToDomainNullable(
            Set<org.egov.user.web.contract.auth.Role> roles) {
        return roles == null ? null : mapAuthRolesToDomain(roles);
    }

    public static boolean looksDecrypted(String value) {
        return value != null && !value.contains("|");
    }

    public static Set<org.egov.user.domain.model.Role> mapAuthRolesToDomain(
            Set<org.egov.user.web.contract.auth.Role> roles) {
        if (roles == null || roles.isEmpty()) {
            return new HashSet<>();
        }
        return roles.stream()
                .map(role -> org.egov.user.domain.model.Role.builder()
                        .name(role.getName())
                        .code(role.getCode())
                        .tenantId(role.getTenantId())
                        .build())
                .collect(Collectors.toSet());
    }

    public static Set<org.egov.user.web.contract.auth.Role> mapDomainRolesToAuth(
            Set<org.egov.user.domain.model.Role> roles) {
        if (roles == null || roles.isEmpty()) {
            return new HashSet<>();
        }
        return roles.stream()
                .map(org.egov.user.web.contract.auth.Role::new)
                .collect(Collectors.toSet());
    }

    public static List<Role> mapAuthRolesToRequest(Set<org.egov.user.web.contract.auth.Role> roles) {
        if (roles == null || roles.isEmpty()) {
            return new ArrayList<>();
        }
        return roles.stream()
                .map(role -> Role.builder()
                        .code(role.getCode())
                        .name(role.getName())
                        .tenantId(role.getTenantId())
                        .build())
                .toList();
    }
}