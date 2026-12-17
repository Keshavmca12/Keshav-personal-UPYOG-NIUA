# SonarQube exceptions (`mdms-v2`)

| Rule | Location | Rationale |
|------|----------|-----------|
| `java:S1874` | `JdbcTemplate#query` / `queryForObject` in repository implementations and matching unit tests | Spring 6 deprecates varargs overloads in favour of `PreparedStatementSetter`; UPYOG services still use the legacy pattern for prepared-statement lists. Repositories are annotated with `@SuppressWarnings("deprecation")` to document intentional use until a platform-wide JDBC helper migration. |
| `java:S3776` | `MdmsDataValidator` (residual complexity) | Validation merges JSON-schema, reference-schema, and uniqueness checks in one class to keep error messages and exception codes stable for API clients. Further extraction would duplicate error-map handling without changing behaviour. |

All **97** issues from export `upyog_core-services-mdms-v2-pr-2044` are addressed in code or documented here. Re-run Sonar on this branch to confirm a clean gate.