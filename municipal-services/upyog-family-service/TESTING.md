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

## Current coverage (after unit test expansion)

Approximate BUNDLE ratios from `target/site/jacoco/jacoco.xml`:

| Metric | Coverage | Notes |
|--------|----------|--------|
| LINE   | ~85.6%   | Gate minimum in `pom.xml`: `0.85` |
| BRANCH | ~64.4%   | Gate minimum in `pom.xml`: `0.64` |

Targets in the SonarQube workstream remain **≥ 95% line** and **≥ 90% branch** on this bundle; branch coverage is the main gap.

## Known gaps (why branch % is below target)

High branch density in orchestration and validation layers; many paths require combined setup (workflow flags, MDMS, FileStore, DX consent, urban OTP, state-registry JIT):

- `FamilyServiceImpl` — asset diffing (`isMemberAssetModified`), workflow/create/update permutations, search enrichment modes
- `FamilyMemberServiceImpl` — `addMember` / `joinFamily` provisioning and asset merge paths
- `FamilyValidator` / `AddMemberValidator` / `JoinFamilyValidator` — MDMS, consent, and asset proof branches
- `FamilyMemberAssetService` — rural/urban persist, consent consumption, enrichment hydration
- `UserClientImpl` — profile create/update/search and consent delegation
- `StateFamilySyncServiceImpl` — JIT placeholder matching (Aadhaar/mobile/memberId) and branch B provisioning
- `FamilyProfileServiceImpl` / `FamilyDashboardServiceImpl` — role/tenant access and full vs summary views
- `UrbanPropertyOtpSessionRegistry`, asset services (`Income`, `RuralProperty`, `Vehicle`, `UrbanProperty`)

Consent validation in `FamilyValidator`, `AddMemberValidator`, and `JoinFamilyValidator` is **not** disabled in tests; minors/dependents use the production bypass rules only where the validators allow it.

## New branch-focused test classes (this iteration)

- `FamilyServiceImplMemberAssetBranchesTest`
- `FamilyMemberServiceImplBranchCoverageTest`
- `StateFamilySyncServiceImplJitBranchesTest`
- `FamilyMemberAssetServiceBranchCoverageTest`
- `FamilyDashboardServiceImplBranchCoverageTest`
- `UserClientImplBranchCoverageTest`
- `FamilyValidatorSplitMergeBranchTest`
- `AddMemberValidatorBranchCoverageTest`

Further branch gains will likely need more scenario tests on the classes listed above, especially validators and asset persistence.