# egov-workflow-v2 smoke tests

## Local (no live stack)

These smoke tests exercise all REST controllers via Spring `MockMvc` and do not require PostgreSQL, Kafka, or MDMS.

```bash
./run-local-smoke.sh
```

Equivalent command:

```bash
cd ../../egov-workflow-v2
mvn -q test -Dtest=org.egov.wf.web.controllers.WorkflowControllerTest,org.egov.wf.web.controllers.BusinessServiceControllerTest,org.egov.wf.web.controllers.EscalationControllerTest
```

## Live / Postman (requires running service)

The module ships a Postman collection at `egov-workflow-v2/src/main/resources/workflow.postman_collection.json`, which targets `http://localhost:8089/egov-workflow-v2/egov-wf/...`.

Running Newman against a live deployment requires:

- `egov-workflow-v2` on port 8089 (or update collection URLs)
- PostgreSQL with workflow schema migrations applied
- Dependent services (user, MDMS) for transition/search flows

This environment does not start that stack by default; use your integration environment and:

```bash
newman run ../../../egov-workflow-v2/src/main/resources/workflow.postman_collection.json
```