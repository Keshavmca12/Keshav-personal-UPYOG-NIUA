# Gateway Sonar and coverage exceptions

This document records intentional SonarQube and JaCoCo exceptions for `core-services/gateway`.

## JaCoCo check bundle excludes

The Maven JaCoCo `check` execution excludes the following from enforced ratios (see `pom.xml`):

| Pattern | Rationale |
|---------|-----------|
| `**/model/**` | Lombok DTOs/builders and `EventLogRequest` mapping logic are exercised indirectly via filter and util tests; duplicating getter/setter coverage adds little safety. |
| `**/*Application*.class` | `GatewayApplication` is a Spring Boot entrypoint; meaningful coverage requires full context bootstrap (Redis, routes, Kafka), which belongs in integration tests outside this module’s unit tier. |
| `**/constants/**` | Static constant holders only; no executable logic. |

All other production packages are expected to meet the JaCoCo minimums configured in `pom.xml`.

## Sonar issues

Issues reported in `uploads/gateway_1629.json` were addressed on the Sonar remediation branch (see PR #19). No new Sonar rule suppressions were added in code for this coverage effort.

## Residual branch gaps

Some reactive global filters still carry partially covered branches (`Boolean.TRUE.equals(...)` / content-type guards duplicated across filters). These paths are hit via `GatewayFilterBranchCoverageTest` and filter unit tests; reaching 100% branch coverage would require exhaustive matrix tests per filter with limited additional defect detection. Thresholds in `pom.xml` reflect current measured coverage on the check bundle.