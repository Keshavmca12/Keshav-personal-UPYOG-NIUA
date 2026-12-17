# egov-user JaCoCo coverage

Measured with:

```bash
export JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64
cd core-services/egov-user
mvn clean test   # report
mvn verify       # gate (LINE and BRANCH minimum 1.00 on BUNDLE)
```

## Bundle totals (gate-aligned)

After the latest test additions on branch `cursor/egov-user-sonar-coverage-1945` (see `target/site/jacoco/jacoco.xml`):

| Metric | Covered | Missed | Total | Ratio |
|--------|---------|--------|-------|-------|
| **LINE** | ~4819 | ~306 | ~5125 | **~94.03%** |
| **BRANCH** | ~1650 | ~524 | ~2174 | **~75.90%** |

Maven `pom.xml` enforces **1.00 / 1.00** on the BUNDLE for LINE and BRANCH. `mvn verify` fails until missed counts go to zero.

## Tests added (this iteration)

- `EqualsHashCodeBranches` helper and DTO equals branch tests (`LombokModelEqualsCoverageTest`, `JacocoDtoEqualsGapTest`, `WebDtoEqualsBranchCoverageTest`).
- Domain validation branches: `UserModelBranchCoverageTest`, `UserSearchCriteriaBranchCoverageTest`, `AddressBranchCoverageTest`.
- Service/repository gaps: `UserServiceBranchGapTest`, extensions to `EncryptionDecryptionUtilTest`, `UserRepositoryUnitTest`, `AddressRepositoryUnitTest`, `ErrorHandlerTest`.

## JaCoCo excludes

**None** in `pom.xml` (`prepare-agent`, `report`, and `check`).

## Remaining hotspots (branch misses)

Largest remaining gaps: `UserRepository`, `User`, `EncryptionDecryptionUtil`, `UserService`, `CustomAuthenticationController`, web/domain password DTO `equals`, `CustomAuthenticationProvider`, row mappers, `UserTypeQueryBuilder`, `TokenService`.

Reaching **100% BRANCH** requires continued unit tests (especially Lombok `equals`/`hashCode` null combinations and security/OAuth paths) or documented minimal `<excludes>` only if a path is truly untestable without integration infrastructure.