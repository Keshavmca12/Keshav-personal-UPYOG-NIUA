# SonarQube rule exceptions — tenant module

## java:S2143 — Use `java.time` instead of `java.util.Date`

**Files:** `persistence/entity/Tenant.java`, `persistence/entity/City.java`, `persistence/repository/TenantRepository.java`, `domain/model/City.java`

Dates are mapped from JDBC `Timestamp`/`Date` columns and flow through existing eGov contracts. Migrating to `java.time` would change persistence mapping and API serialization across the service boundary. Left as `java.util.Date` intentionally.

## java:S6204 — Prefer `Stream.toList()` over `Collectors.toList()`

**Files:** `TenantRepository.java`, `TenantController.java`

This module targets **Java 8** (`java.version` 1.8 in `pom.xml`). `Stream.toList()` was added in Java 16. `Collectors.toList()` is the correct API for this runtime.