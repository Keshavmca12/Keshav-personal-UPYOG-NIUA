# egov-indexer tests

Unit tests live in `src/test/java` and use JUnit 5, Mockito, and AssertJ. They do not start a Spring context and do not open network connections. Repositories, Kafka, Elasticsearch bulk calls, and `RestTemplate` are mocked.

## Run

From `core-services/egov-indexer`:

```bash
mvn -q verify
```

Surefire excludes classes named `*IT`. JaCoCo enforces **100%** line and branch minimums on the bundle at `verify` (see `pom.xml`), with only `IndexerInfraApplication` excluded from instrumentation.

After the latest `mvn test jacoco:report` run, bundle totals are approximately **99.74% line** and **94.47% branch** (remaining gaps are mostly async job `Runnable` branches, swagger POJO equals branches, and a few BPA/PGR edge paths). `mvn verify` still fails until branch coverage reaches **1.0**.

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