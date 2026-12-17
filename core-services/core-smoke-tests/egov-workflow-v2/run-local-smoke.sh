#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/../../egov-workflow-v2" && pwd)"
cd "$ROOT"
echo "Running egov-workflow-v2 controller smoke tests (MockMvc)..."
mvn -q test -Dtest=org.egov.wf.web.controllers.WorkflowControllerTest,org.egov.wf.web.controllers.BusinessServiceControllerTest,org.egov.wf.web.controllers.EscalationControllerTest
echo "Smoke tests passed."