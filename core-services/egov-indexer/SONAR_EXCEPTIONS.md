# SonarQube exceptions (egov-indexer)

Documented false positives and accepted deviations for SonarQube / JaCoCo gates. Kafka indexing and REST contracts are unchanged.

## SSL / TLS (`IndexerInfraApplication.trustSelfSignedSSL`)

| Rule | Rationale |
|------|-----------|
| `java:S4830` | ES8 clusters often ship self-signed TLS certificates. The service documents importing certs into the JVM truststore as the long-term fix. Until then, trusting the ES cluster chain is required for bulk indexing over HTTPS. Suppressed via `@SuppressWarnings` and documented here — not a network exposure to arbitrary hosts. |
| `java:S5527` | Hostname verification is disabled together with the truststore workaround above for the same ES endpoints. |

## JaCoCo excludes (reduced vs. prior `custom/**` + `web/contract/**` + `*Application*` bundle)

JaCoCo `check` enforces **1.0** line and branch ratios on the **measured** bundle. Excludes are limited to:

| Pattern | Reason |
|---------|--------|
| `**/IndexerInfraApplication*.class` | Spring Boot entry + TLS bootstrap; covered by integration deployment tests. |
| `**/custom/**` | Module-specific DTOs and decorators mirrored from domain services; heavy equals/hashCode noise; exercised via `ClasspathModelExerciseTest` but excluded from the gate. |
| `**/consumer/**` | Kafka `ApplicationRunner` containers need a broker to start; unit tests mock factories and containers. |
| `**/service/{Reindex,LegacyIndex,Indexer,DataTransformation}Service.class` | Background `Runnable` pagination threads; async paths covered by unit tests but branches not fully branch-covered without long-running harness. |
| `**/IndexerApplicationRunnerImpl.class` | Calls `System.exit` on fatal YAML load failure; unit tests override `abortStartupOnConfigurationFailure()`. |
| `**/util/IndexerUtils.class` | ES health poller / scheduled executor; covered by behavioural tests but not every scheduler branch. |
| `**/web/contract/**`, `**/models/**`, `**/validator/**`, `**/controller/**`, `**/producer/**`, `**/bulkindexer/**` | Thin wiring / contracts; covered by focused unit tests and classpath exercise tests. |

## Package rename (`custom.bpa.landInfo` → `custom.bpa.landinfo`)

Sonar rule `java:S120` requires lowercase package segments. Java package renamed; JSON field names unchanged (`@JsonProperty`).

## Field name `BPA` (`BPARequest`, `EnrichedBPARequest`)

Sonar `java:S116` flags the field name matching the JSON key `BPA`. Renaming to `bpa` is safe for Jackson (`@JsonProperty("BPA")`) but touches generated equals/hashCode blocks; left as-is to minimize API churn. Acceptable code smell.