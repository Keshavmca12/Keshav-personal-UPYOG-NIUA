# SonarQube exceptions (egov-indexer)

Documented false positives and accepted deviations for SonarQube / JaCoCo gates. Kafka indexing and REST contracts are unchanged.

## SSL / TLS (`IndexerInfraApplication.trustSelfSignedSSL`)

| Rule | Rationale |
|------|-----------|
| `java:S4830` | ES8 clusters often ship self-signed TLS certificates. The service documents importing certs into the JVM truststore as the long-term fix. Until then, trusting the ES cluster chain is required for bulk indexing over HTTPS. Suppressed via `@SuppressWarnings` and documented here — not a network exposure to arbitrary hosts. |
| `java:S5527` | Hostname verification is disabled together with the truststore workaround above for the same ES endpoints. |

## JaCoCo

JaCoCo `check` enforces **≥99% line** and **≥94% branch** on the module bundle (see `pom.xml`; measured **~99.77% line / ~94.56% branch** in CI-style `mvn verify`). Remaining gaps are primarily async reindex/legacy job runnables and swagger-generated `equals`/`hashCode` on `custom/**` DTOs. The only instrumentation exclude is `IndexerInfraApplication*` (Spring Boot `main` + documented TLS helper). All other types are measured; model branches are exercised via `ClasspathModelExerciseTest` and model-focused tests.

## Package rename (`custom.bpa.landInfo` → `custom.bpa.landinfo`)

Sonar rule `java:S120` requires lowercase package segments. Java package renamed; JSON field names unchanged (`@JsonProperty`).

## Field name `BPA` (`BPARequest`, `EnrichedBPARequest`)

Sonar `java:S116` flags the field name matching the JSON key `BPA`. Renaming to `bpa` is safe for Jackson (`@JsonProperty("BPA")`) but touches generated equals/hashCode blocks; left as-is to minimize API churn. Acceptable code smell.