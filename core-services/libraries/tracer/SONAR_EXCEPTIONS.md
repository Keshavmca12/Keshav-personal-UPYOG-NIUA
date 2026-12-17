# SonarQube exception notes (`tracer`)

This file documents intentional deviations or items from the Sonar export that are not applicable to the current `master` tree.

## Resolved by removal of dead code

- **`OpenTracingConfiguration.java`**: The file was entirely block-commented and not part of the runtime classpath. Removed; OpenTracing remains disabled via `NoopTracerFactory` in `TracerConfiguration`.
- **`ObjectMapperTest.java` / `KafkaListenerLoggingAspectTest.java`**: Legacy commented-out JUnit 4 tests in the default package. Removed and replaced with JUnit 5 coverage under `src/test/java/org/egov/tracer/**`.
- **`pom.xml` commented OpenTracing dependencies**: Removed commented dependency blocks (behavior unchanged).

## Not present in this repository snapshot

- **`http/TracerFeignLogger.java`**: Listed in the Sonar export but not present under `core-services/libraries/tracer` on `master`. No change required in this module.

## Behavioral notes (backward compatible)

- **`LogAwareKafkaTemplate`**: `InterruptedException` / `ExecutionException` from Kafka `send().get()` are surfaced as `CustomException` (`EVENT_BUS_FAILURE`), consistent with `CustomKafkaTemplate`, instead of raw `RuntimeException`.
- **`ExceptionAdvise`**: Refactored for lower cognitive complexity; response shapes, HTTP status codes, and error publishing flags are unchanged. `provideExceptionInDetails` now correctly writes the stack trace into `Error.description` when enabled.
- **`MultiReadRequestWrapper`**: Constructor visibility is `public` (wrapper is used by consuming services and tests).