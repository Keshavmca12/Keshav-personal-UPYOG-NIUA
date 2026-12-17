# Sonar remediation tracking

Baseline export (629 issues, project `upyog_core-services-egov-workflow-v2-pr-15`):

- [`../sonar-issues-export.json`](../sonar-issues-export.json)

Helper scripts under `../scripts/` read this file when present on the agent VM upload path, or use the committed copy above.

After changes on your branch, re-scan with SonarQube and confirm the project reports zero open issues for `egov-workflow-v2`.