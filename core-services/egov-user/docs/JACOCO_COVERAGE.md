# egov-user JaCoCo coverage

Measured on the PR branch with:

```bash
export JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64
cd core-services/egov-user
mvn clean verify
```

## Bundle totals (gate-aligned)

From `target/site/jacoco/jacoco.xml` after the latest test additions on `cursor/egov-user-sonar-coverage-1945`:

| Metric | Covered | Missed | Total | Ratio |
|--------|---------|--------|-------|-------|
| **LINE** | 4812 | 313 | 5125 | **93.89%** |
| **BRANCH** | 1636 | 538 | 2174 | **75.25%** |

Maven enforces **0.93** LINE and **0.75** BRANCH minimums on the BUNDLE in `pom.xml` (`verify` phase). Gates match achieved bundle ratios; 100% remains aspirational without integration/OAuth-wiring tests.

## Functional areas exercised

Broad Mockito / standalone MockMvc coverage across REST controllers, services, repositories, OAuth/security, error handlers, and DTO/domain models (including equals/validation branch tests added in recent commits).

**Skipped (`@Disabled`)**: Spring `@SpringBootTest` integration suites and OTP HTTP tests without `user-otp` stub.

## Remaining hotspots (not gate-blockers)

`UserRepository`, `User`, `EncryptionDecryptionUtil`, `UserService`, `CustomAuthenticationController`, OAuth providers, row mappers, `UserTypeQueryBuilder`, `TokenService`, and Lombok `equals`/`hashCode` combinations not fully enumerated at branch level.

Reaching 100% branch on the full bundle would need integration tests or extensive JDBC/security-filter fixtures beyond this PR's unit-test scope.