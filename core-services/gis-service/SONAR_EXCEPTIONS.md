# SonarQube exceptions — gis-service

No intentional production-code deviations were required for the attached Sonar export (`gis-service.json`, 10 issues). All findings were in unit tests (unused imports, AssertJ style, assertion chains, `assertThatThrownBy` lambda shape, `isZero()`).

## JaCoCo exclusions

| Excluded type | Reason |
|---------------|--------|
| `GisServiceApplication` | Spring Boot bootstrap `main` only; not part of GIS API behaviour. |

## Coverage note

Bundle coverage (excluding `GisServiceApplication` only) is enforced at **100% line** and **100% branch** via `jacoco-maven-plugin` in `pom.xml`.