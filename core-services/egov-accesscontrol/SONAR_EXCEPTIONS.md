# SonarQube intentional deviations — `egov-accesscontrol`

This document records Sonar findings that are accepted for backward compatibility or platform constraints.

| Rule | Location | Rationale |
|------|----------|-----------|
| `java:S2143` (java.time) | JDBC batch writes in repositories | SQL parameters still use `java.sql.Timestamp` at the persistence boundary; domain models expose `Instant` with Jackson `@JsonFormat` for API compatibility. |
| `java:S1075` / hard-coded MDMS `RequestInfo` | `ActionRepository.getRInfo()`, `RoleRepository.getRInfo()` | Legacy helper used for outbound MDMS calls; token and metadata predate externalized config and must remain until consumers migrate. |
| Cognitive complexity | `ActionRepository` MDMS/menu helpers | Large SQL/MDMS flows are split where possible without changing query semantics; further extraction risks behavioral drift. |
| Removed API | `/access/v1/feature-role/_create` (contract v1.0.1) | Never implemented in this service; removed from `access-control-contract.yml` v1.0.2. |

### Test / coverage notes

- Menu-tree SQL in `ActionRepository` uses PostgreSQL-style recursive CTEs; H2 (unit-test DB) cannot execute that path, so those lines are covered in production integrations rather than in-memory tests.
- JaCoCo targets are pursued via MDMS mocks, repository JDBC tests, controller MockMvc tests, row mappers, and validators.

All **289** issues from scan `upyog_core-services-egov-accesscontrol-pr-2023` are otherwise addressed in this module’s sources and tests.