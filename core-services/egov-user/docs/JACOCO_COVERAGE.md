# egov-user JaCoCo coverage

Measured on the PR branch with:

```bash
export JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64
cd core-services/egov-user
mvn clean verify
```

## Latest bundle totals (`target/site/jacoco/jacoco.xml`)

| Metric | Covered | Missed | Total | Ratio |
|--------|---------|--------|-------|-------|
| **LINE** | 4383 | 27 | 4410 | **99.39%** |
| **BRANCH** | 1557 | 129 | 1686 | **92.35%** |

Surefire: **664** tests run (**25** skipped integration/OTP).

Maven BUNDLE minimums in `pom.xml`: **0.99** LINE, **0.92** BRANCH (`verify` passes at current metrics). Do not raise gates to **1.00 / 1.00** until `mvn verify` succeeds at that level without lowering coverage.

## JaCoCo excludes (`pom.xml`)

Minimal excludes for generated code and OAuth filter-chain wiring that cannot be exercised in unit tests without full `HttpSecurity` / server bootstrap:

| Exclude | Reason |
|---------|--------|
| `@lombok.Generated *` | Lombok (`lombok.config`) |
| `@javax.annotation.Generated *` / `@jakarta.annotation.Generated *` | Generated code |
| `org/egov/user/security/SecurityConfig.class` | Resource-server filter lambdas |
| `org/egov/user/security/AuthorizationServerConfiguration.class` | Authorization-server chain beans |

## Remaining gaps (not gate-blockers)

`UserService`, `EncryptionDecryptionUtil`, `UserRepository`, `TokenService`, OAuth token helpers, and residual DTO/equals branches. Closing the last **27** lines and **129** branches without further excludes would need deeper integration or exhaustive JDBC/security fixtures.