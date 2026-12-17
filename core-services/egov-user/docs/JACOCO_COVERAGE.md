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
| **LINE** | 4403 | 0 | **1.00** |
| **BRANCH** | 1620 | 0 | **1.00** |

Surefire unit tests: **858** run (**25** integration tests skipped).

`mvn verify` passes with JaCoCo BUNDLE gate **1.00 / 1.00** (`pom.xml` minimums).

## JaCoCo class excludes (`pom.xml`)

| Exclude | Reason |
|---------|--------|
| `@lombok.Generated *` | Lombok-generated methods (`lombok.config`) |
| `@javax.annotation.Generated *` / `@jakarta.annotation.Generated *` | Generated code |
| `org/egov/user/security/SecurityConfig.class` | OAuth resource-server filter chain lambdas |
| `org/egov/user/security/AuthorizationServerConfiguration.class` | OAuth authorization-server filter chain beans |