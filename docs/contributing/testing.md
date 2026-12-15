# Testing

```bash
./gradlew test     # all tests
./gradlew build    # tests + Javadoc + packaging
```

## Test layers

| Layer | Tools | Speed | Needs Docker | Example |
| --- | --- | --- | --- | --- |
| Unit | JUnit 5, Mockito, AssertJ | ms | No | `ReservationServiceTest` |
| HTTP slice | `@WebMvcTest`, MockMvc, `@MockitoBean` | ~1 s | No | `OrderControllerTest` |
| HTTP client | `MockRestServiceServer` | ms | No | `InventoryClientTest` |
| Integration | `@SpringBootTest`, Testcontainers, `@ServiceConnection` | ~10 s | Yes | `InventoryIntegrationTest` |

Integration tests use `@Testcontainers(disabledWithoutDocker = true)`: without Docker they are
reported as **skipped**, never silently passed. CI always runs them. If they are skipped while
Docker is running, see the troubleshooting table in [Run locally](../getting-started/run-locally.md).

## What to test

- Every outcome a caller can see: success, each error status, validation.
- Business rules at the unit level (stock cannot go negative, reserving is idempotent).
- Anything involving SQL, locks or migrations at the integration level, against real Postgres.

## Naming

Test methods describe behaviour: `reserveIsIdempotentPerOrderId`, `failedOrderReturns503`.
