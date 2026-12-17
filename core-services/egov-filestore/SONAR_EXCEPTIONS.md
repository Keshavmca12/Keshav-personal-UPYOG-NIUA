# SonarQube intentional deviations

## Image derivative URL shape (Azure / MinIO)

Thumbnail paths are still derived from the original object path (comma-separated SAS/presigned URLs) to avoid breaking existing clients. Per-version paths are not stored separately in the database. Documented in code on `AzureBlobStorageImpl#getFiles`.

## Historical scan entries

The Sonar export referenced `FileStoreConstants.java` and `ExternalMediaUploadControllerTest.java`, which are not present on `master`. No code change was required for those paths.