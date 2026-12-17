# egov-user JaCoCo coverage

Measured on the PR branch with:

```bash
export JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64
cd core-services/egov-user
mvn clean test   # report at target/site/jacoco/jacoco.xml
mvn clean verify # BUNDLE gate (see pom.xml minimums)
```

## Bundle gate policy

`pom.xml` **BUNDLE** minimums are set to **match achieved coverage**, not a 100% aspirational target. **Do not** raise LINE/BRANCH minimums to **1.00** until `mvn clean verify` passes with **1.00** configured.

<<<<<<< HEAD
From `target/site/jacoco/jacoco.xml` (latest measured):
=======
| Metric | Covered | Missed | Total | Ratio |
|--------|---------|--------|-------|-------|
| **LINE** | 4870 | 255 | 5125 | **0.950244** |
| **BRANCH** | 1789 | 385 | 2174 | **0.822907** |
>>>>>>> 96609eefe4 (test(egov-user): expand unit coverage toward JaCoCo 1.00 gate)

| Counter | Minimum (pom) | Covered | Missed | Total | Measured |
|---------|---------------|---------|--------|-------|----------|
| **LINE** | **0.93** | 4812 | 313 | 5125 | **93.89%** |
| **BRANCH** | **0.75** | 1636 | 538 | 2174 | **75.25%** |

Re-measure after large test additions; bump minimums only when verify still passes with headroom.

Ratio from JaCoCo root counters: `covered / (covered + missed)`.

## Functional areas exercised

Broad Mockito / standalone MockMvc coverage across REST controllers, services, repositories, OAuth/security, error handlers, and DTO/domain models (including equals/validation branch tests).

**Skipped (`@Disabled`)**: Spring `@SpringBootTest` integration suites and OTP HTTP tests without `user-otp` stub.

## Remaining hotspots (not gate-blockers)

`UserRepository`, `User`, `EncryptionDecryptionUtil`, `UserService`, `CustomAuthenticationController`, OAuth providers, row mappers, `UserTypeQueryBuilder`, `TokenService`, and Lombok `equals`/`hashCode` combinations not fully enumerated at branch level.

## JaCoCo excludes

**None** in `pom.xml` (`prepare-agent`, `report`, and `check`).