# core-smoke-tests

Lightweight smoke checks for UPYOG core services. These run without Postgres/Redis/Kafka.

## egov-user

From this directory:

```bash
export JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64
mvn test
```

- **Contract smoke** (`EgovUserContractSmokeTest`): always runs; asserts `core-services/docs/egov-user-contract.yml` uses `basePath: /user` and documents controller routes.
- **Live smoke** (`EgovUserLiveSmokeTest`): skipped unless `EGOV_USER_BASE_URL` is set (e.g. `http://localhost:8081/user`).

Unit-level regression for egov-user remains:

```bash
cd ../egov-user && mvn test
```