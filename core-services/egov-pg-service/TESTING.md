# egov-pg-service — testing and coverage

## Requirements

- Java **17** (`JAVA_HOME` pointing at a JDK 17 install)
- Maven 3.x

## Commands

```bash
export JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64
cd core-services/egov-pg-service

# Unit tests (and smoke test class), single JVM fork
mvn clean test -DforkCount=1

# Module smoke only (mocked HTTP; no Postgres/Kafka/gateways)
mvn clean test -DforkCount=1 -Dtest=EgovPgApiSmokeTest

# Tests + JaCoCo report + bundle coverage gate
mvn clean verify -DforkCount=1
```

Report: `target/site/jacoco/index.html`

Use **one Maven process at a time** on shared agents. Parallel `mvn` runs against the same module can corrupt `target/classes`.

The TypeScript declaration generator runs at **`prepare-package`** (after tests), so `verify` does not depend on it during compilation.

## JaCoCo policy

`pom.xml` enforces **bundle-level** minimums (not per-class 100%):

| Counter | Property | Typical achieved (this suite) |
|---------|----------|-------------------------------|
| Line    | `jacoco.line.coverage.ratio` (default **0.92**)   | meets gate (excluding `Main`; latest verify **910** tests) |
| Branch  | `jacoco.branch.coverage.ratio` (default **0.71**) | meets gate |

`org.egov.pg.Main` is excluded from the check rule (Spring Boot bootstrap only).

## Coverage gaps (intentional / hard to test)

These areas remain partially uncovered but are exercised in integration or provider environments:

- **`org.egov.pg.Main`** — application entrypoint; excluded from JaCoCo gate.
- **Lombok-generated `equals` / `hashCode` branches** on large collection DTOs — parameterized bean tests cover happy paths; not every null/type branch is hit.
- **Paytm gateway** — paths that call Paytm checksum libraries and live redirect URLs without a full merchant sandbox.
- **NTT / Atom crypto** (`AtomEncryption`, `AuthEncryption`, `Hex`, `NttdataUtils`) — provider-specific cipher branches and failure modes; critical paths have unit tests with fixed vectors.
- **Quartz reconciliation jobs** — scheduling and end-to-end reconciliation against a real DB/Kafka stack.
- **Redirect / gateway callbacks** — some redirect query-parameter branches are covered via `RedirectControllerTest` and smoke tests; full gateway POST callbacks need E2E.

## Smoke / E2E

Runnable locally: see `core-services/core-smoke-tests/egov-pg-service/README.md`.

Full E2E needs Postgres, Kafka, user/collection/idgen services, and configured PG merchant secrets.