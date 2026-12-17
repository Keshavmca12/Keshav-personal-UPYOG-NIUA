# egov-indexer tests

Unit tests live in `src/test/java` and use JUnit 5, Mockito, and AssertJ. They do not start a Spring context except where Kafka consumer factories are built with mocked listeners.

## Run

From `core-services/egov-indexer`:

```bash
mvn -q test verify
```

JaCoCo enforces **≥96% line** and **≥93% branch** on the module bundle (`IndexerInfraApplication` and its inner TLS helpers are excluded from instrumentation). After `verify`, open `target/site/jacoco/index.html` for the exact ratios.

The large remaining gaps are swagger-generated `equals`/`hashCode` branches on `custom/**` land-domain POJOs; those are exercised via `ClasspathModelExerciseTest` but not every generated branch is reachable without combinatorial fixtures.

## Smoke tests (offline)

From `core-services/core-smoke-tests` (no live cluster required):

```bash
mvn -Poffline test
```

This runs `EgovIndexerOfflineSmokeTest`, which checks `services.yaml` registration and OpenAPI path alignment for index-operations.

Live gateway smoke (`mvn -Psmoke verify` with `BASE_URL`, credentials, and `SERVICE=egov-indexer`) skips health/read/write for egov-indexer until paths are confirmed in `application.properties` / controllers beyond the catalog entry.

## Coverage map

| Area | Test classes |
| --- | --- |
| REST `/index-operations` | `IndexerControllerTest`, `IndexOperationsContractTest` |
| Validator / errors | `ValidatorTest` |
| Indexing services | `IndexerServiceTest`, `DataTransformationServiceTest`, `ReindexServiceTest`, `LegacyIndexServiceTest` |
| Utils / bulk ES | `IndexerUtilsTest`, `IndexerUtilsBehavioursTest`, `IndexerUtilsCoverageCompletionTest`, `BulkIndexerTest` |
| Kafka consumers | `*MessageListenerTest`, `ConsumerConfigLifecycleTest`, `ConsumerConfigFactoryTest` |
| Custom decorators | `BPACustomDecoratorTest`, `PGRCustomDecoratorTest`, `PTCustomDecoratorTest` |
| Contracts / POJOs | `ClasspathModelExerciseTest`, `InfrastructureCoverageTest` |