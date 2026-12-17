# upyog-family-service — testing and JaCoCo coverage

## Running tests

```bash
cd municipal-services/upyog-family-service
export JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64
mvn clean verify
mvn test -Dtest=FamilyControllersMappingSmokeTest
```

## JaCoCo bundle scope

The Maven `jacoco-maven-plugin` bundle excludes (not counted toward gate):

- `**/FamilyApplication.class`
- `**/web/contract/**`
- `**/config/**`

All other production classes under `src/main/java` are included in the BUNDLE metrics reported in `target/site/jacoco/index.html`.

## Current coverage (latest `mvn test jacoco:report`)

Approximate BUNDLE ratios from `target/site/jacoco/jacoco.xml`:

| Metric | Coverage | Gate in `pom.xml` | SonarQube target |
|--------|----------|-------------------|------------------|
| LINE   | ~86.9%   | `0.85`            | **≥ 95%**        |
| BRANCH | ~66.2%   | `0.64`            | **≥ 90%**        |

`mvn clean verify` passes with the enforced floors above. JaCoCo gates will move to **0.95 / 0.90** once bundle metrics meet the SonarQube targets.

## Consent validation

Urban property OTP consent in `FamilyValidator`, `AddMemberValidator`, and `JoinFamilyValidator` remains **enabled** in production. Unit tests mock `UserClient.validatePropertyConsentToken` where a valid token is required; invalid/missing consent paths assert the real `CustomException` messages.

## Branch-focused test classes (this iteration)

- `FamilyValidatorBranchCoverageTest` — create/update property, citizen, and document branches
- `JoinFamilyValidatorBranchCoverageTest` — join authorization and urban/rural asset branches
- `FamilyDetailValidatorSupportBranchCoverageTest` — address, income, member detail, and relation branches
- `FamilyMemberAssetServiceBranchCoverageTest` (extended) — persist/enrich/death-cert hydration
- `StateFamilySyncServiceImplJitBranchesTest` / `StateFamilySyncServiceImplJitBranchesExtendedTest` — JIT provision branches A/B
- `UserClientImplBranchCoverageTest` (extended) — profile search mapping, consent, create fallback
- `FamilyMemberServiceImplBranchCoverageTest` (extended) — add-member provisioning and citizenDetails merge

Further branch gains are still needed in `FamilyServiceImpl`, `FamilyMemberAssetService.persistProperties`, `StateFamilySyncServiceImpl.jitProvisionFamilyAndMember`, asset services, and persistence repositories to reach **90% branch** bundle coverage.