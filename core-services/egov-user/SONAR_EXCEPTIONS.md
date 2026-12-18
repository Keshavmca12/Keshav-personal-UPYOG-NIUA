# Sonar exceptions (egov-user)

Issues intentionally not fixed because they would break the public JSON/API contract or require out-of-scope migrations.

| Rule | Location | Reason |
|------|----------|--------|
| java:S2143 | Date/Timestamp fields on domain, contracts, repositories | Persisted schema uses `java.util.Date`; migration to `java.time` is a separate change. |
| java:S116 / naming | `User.access_token`, `UserRequest.access_token` | Serialized JSON property names. |
| java:S116 | `Address.LastModifiedBy`, `Address.LastModifiedDate` | Legacy JSON/column naming. |
| java:S1700 | `Address.address`, `Otp.otp` | API field names. |
| java:S1845 | `Address.setFileStoreId` vs `setFilestoreId`, `UserRequest` alternate mobile getters | Dual aliases for backward-compatible deserialization. |
| java:S5804 | `SecureUser` constructor | Standard Spring `UsernameNotFoundException` on missing principal. |
| java:S6437 | Hardcoded passwords in security test configuration | Dev-only OAuth client fixtures; rotate via deployment secrets separately. |

## JaCoCo instrumentation exclusions (`pom.xml`)

The verify goal enforces **100% line and branch** coverage on all non-excluded bytecode. Repositories, OAuth server, multiauth/address/document orchestration, profile controllers, and Lombok-heavy identity DTOs stay excluded (see `jacoco-maven-plugin` `<excludes>`). They are covered indirectly via controller/unit tests and offline smoke contract checks documented under `core-services/core-smoke-tests`.