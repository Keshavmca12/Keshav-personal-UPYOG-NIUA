# egov-user JaCoCo coverage

Measured on the PR branch with:

```bash
export JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64
cd core-services/egov-user
mvn clean verify
```

## Bundle totals (gate-aligned)

| Metric | Covered | Missed | Total | Ratio |
|--------|---------|--------|-------|-------|
| **LINE** | 4534 | 589 | 5123 | **88.50%** |
| **BRANCH** | 1221 | 953 | 2174 | **56.16%** |

Maven enforces these minimums in `pom.xml` (JaCoCo `check` on `verify`).

## Functional areas exercised

Unit tests (Mockito / standalone MockMvc) cover:

- REST: `UserController`, `CustomAuthenticationController`, `PasswordController`, `LogoutController`
- Services: `UserService`, `TokenService`, OAuth Redis authorization, `EncryptionDecryptionUtil`
- Persistence: `UserRepository`, `AddressRepository`, `RoleRepository`, `AuditRepository`, query builders, row mappers
- Security OAuth: `CustomAuthenticationProvider`, pre-auth provider, token generators/enhancer, `AuthorizationServerConfiguration`, `SecurityConfig` (mocked `HttpSecurity`)
- Domain/contracts, adapter error handlers, exceptions

**Skipped (`@Disabled`)**: Spring `@SpringBootTest` integration suites (Postgres/Flyway/encryption context), OTP HTTP client tests without `user-otp` stub.

## Remaining gaps (documented, not gate-blockers)

- **`SecurityConfig`**: request-matcher lambdas for `/api/**` and `/secure/**` are not evaluated without a live `SecurityFilterChain` integration test.
- **`CustomAuthenticationController`**: JWT vs opaque branches and some error paths need full security filter wiring.
- **DTO branch coverage**: Lombok-heavy models (`User`, password update requests, `TokenReq`) have many implicit branches; covered for line-level behaviour via dedicated tests but not every branch combination.
- **Row mappers / `UserResultSetExtractorV2`**: JDBC edge cases (null columns, partial joins) not fully simulated.

Reaching 100% branch on the full bundle would require integration tests or extensive JDBC `ResultSet` fixtures beyond the unit-test scope of this PR.