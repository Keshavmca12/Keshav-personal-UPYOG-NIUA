# egov-user JaCoCo coverage

Measured with:

```bash
export JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64
cd core-services/egov-user
mvn clean test      # report at target/site/jacoco/jacoco.xml
mvn clean verify    # JaCoCo BUNDLE gate (LINE and BRANCH minimum 1.00 in pom.xml)
```

## Latest bundle totals (`target/site/jacoco/jacoco.xml`)

| Metric | Covered | Missed | Ratio |
|--------|---------|--------|-------|
| **LINE** | 4383 | 27 | **0.993878** |
| **BRANCH** | 1557 | 129 | **0.923488** |

Surefire unit tests: **664** (25 integration tests skipped).

`mvn verify` **fails** until missed LINE and BRANCH counts are zero (minimums remain **1.00 / 1.00** in `pom.xml`).

## JaCoCo class excludes (`pom.xml`)

Documented, minimal excludes only for OAuth **SecurityFilterChain** lambda wiring (not unit-testable without a full `HttpSecurity` build):

| Exclude | Reason |
|---------|--------|
| `@lombok.Generated *` | Lombok-generated methods (`lombok.config`) |
| `@javax.annotation.Generated *` / `@jakarta.annotation.Generated *` | Generated code |
| `org/egov/user/security/SecurityConfig.class` | OAuth resource-server filter chain lambdas |
| `org/egov/user/security/AuthorizationServerConfiguration.class` | OAuth authorization-server filter chain beans |

## Remaining hotspots (after latest sweep)

Largest gaps: `UserService` (branch), `EncryptionDecryptionUtil`, `UserRepository`, `TokenService`, `CustomOpaqueTokenGenerator`, `EnhancedRedisOAuth2AuthorizationService`, controller/security minor branches, DTO equals/Lombok branches.