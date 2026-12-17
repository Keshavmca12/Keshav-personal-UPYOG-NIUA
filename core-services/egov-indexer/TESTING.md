# egov-indexer tests

Unit tests live in `src/test/java` and use JUnit 5, Mockito, and AssertJ. They do not start a Spring context and do not open network connections. Repositories, Kafka, Elasticsearch bulk calls, and `RestTemplate` are mocked.

## Run

From `core-services/egov-indexer`:

```bash
mvn -q verify
```

Surefire excludes classes named `*IT`. JaCoCo enforces **≥99% line** and **≥94% branch** on the bundle at `verify` (see `pom.xml`), with only `IndexerInfraApplication*` excluded from instrumentation.

Typical measured totals after a full `mvn verify`: **~99.8% line**, **~94.6% branch**. Remaining gaps are mostly async reindex/legacy `Runnable` branches and swagger-generated `equals`/`hashCode` on `custom/**` DTOs.

```bash
mvn -q test          # unit tests only
mvn -q verify        # tests + JaCoCo check (must pass for CI)
```

Coverage report: `target/site/jacoco/index.html`

## Coverage approach

| Area | How it is covered |
| --- | --- |
| POJOs / contracts | `ClasspathModelExerciseTest` reflects over `org.egov.infra.indexer.*` types (getters, setters, equals, enums, fluent builders) |
| BPA / PGR / PT decorators | `BPACustomDecoratorTest`, `PGRCustomDecoratorTest`, `PTCustomDecoratorTest` with mocked `RestTemplate` / `IndexerUtils` |
| Kafka consumer configs | `ConsumerConfigFactoryTest`, `ConsumerConfigLifecycleTest`, `ConsumerConfigStartupFailureTest` |
| Services / utils | Per-class tests (`IndexerServiceTest`, `ReindexServiceTest`, `LegacyIndexServiceTest`, `IndexerUtilsBehavioursTest`, `IndexerUtilsBranchCompletionTest`, etc.) |
| Startup / config | `IndexerApplicationRunnerImplTest` (YAML load paths; config abort throws `IllegalStateException` after `SpringApplication.exit` instead of `System.exit`) |

## Key test classes

| Test | Behaviour |
| --- | --- |
| `IndexerServiceTest` | Topic mapping, bulk vs typed index URLs, legacy skip paths, collection/payment skip |
| `BPACustomDecoratorTest` | `transformData`, MDMS/EDCR/BPA search, `fetchResult` error handling |
| `PGRCustomDecoratorTest` | PGR transformation, MDMS department lookup, placeholder enrichment |
| `PTCustomDecoratorTest` | Consumer codes, PT update merge from search |
| `ClasspathModelExerciseTest` | Broad POJO / enum exercise without Spring |