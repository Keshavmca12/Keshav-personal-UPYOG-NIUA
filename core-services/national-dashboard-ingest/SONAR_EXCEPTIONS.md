# SonarQube exceptions

## NationalDashboardIngestApplication.trustSelfSignedSSL

**Rules:** S4830, S5527, S1186, S1168, S1604

When `app.ssl.trust-self-signed` is `true`, `NationalDashboardIngestApplication` installs a permissive JVM-wide SSL context and hostname verifier for **local/dev** environments that use self-signed TLS endpoints. This path intentionally disables certificate and hostname validation and must remain `false` in production (default).

The trust-manager callback methods are intentionally empty no-ops; `getAcceptedIssuers()` returns an empty array.

## S3FileDownloader.getS3Client (static access keys)

**Rules:** S6263

Bulk ingest downloads dataset objects from Amazon S3 using IAM access key and secret from `ApplicationProperties`
(`aws.s3.access.key` / `aws.s3.secret.key`). Long-lived static keys are intentional for legacy deployments that have
not yet adopted instance roles or OIDC federation. Production environments should prefer IAM roles; until then, keys
are supplied via secure configuration and rotated operationally.