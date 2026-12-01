# Testing

Run the whole suite:

```bash
./mvnw test
```

Run a single class or method:

```bash
./mvnw test -Dtest=ScoreServiceTest
./mvnw test -Dtest=ScoreControllerTest#shouldReturnScores
```

## Test suites

| Class | Type | What it covers | Needs Docker |
|---|---|---|---|
| `ScoreServiceTest` | Unit (Mockito) | Top 10 logic, appending the player's best score, player without score, `save` copies the fields and returns the generated id | no |
| `ScoreControllerTest` | Web slice (`@WebMvcTest`) | `GET`: JSON response, `400` on missing/invalid parameters. `POST`: `200` with the id, `400` on missing/blank/non-numeric fields, malformed or missing body | no |
| `ScoreMapperTest` | Unit | `ScoreDao` ↔ `Score` mapping (id never exposed), lists, `null` input | no |
| `RateLimitAspectTest` | Unit (Mockito) | First call allowed, second rejected with `429`, limits per IP / principal / method, window expiry | no |
| `OpenApiConfigTest` | Unit | Swagger server URL forced to `https` except on localhost, API metadata | no |
| `ScoreRepositoryTest` | Integration (`@SpringBootTest` + Testcontainers) | Derived Mongo queries and `save` (id generation, scores never overwritten) against a real `mongo:8.3.17` container | **yes** |
| `ScoreManagerApplicationTests` | Smoke | Spring context loads | no |

!!! info "Testcontainers"
    `ScoreRepositoryTest` starts a MongoDB container and injects its URL through
    `@DynamicPropertySource` (`spring.mongodb.uri`). Docker must be running; on CI the
    `ubuntu-latest` runner provides it.

## Rate limiting in tests

The aspect itself is tested in isolation by `RateLimitAspectTest`, which binds a
`MockHttpServletRequest` to `RequestContextHolder` and mocks the `ProceedingJoinPoint`.

When the limiter is active in a Spring context, it keeps state for the lifetime of the Spring context. Tests that call the same
endpoint several times should use different caller addresses, as
`shouldAllowRequestsFromDifferentCallers` does:

```java
mockMvc.perform(get("/scores")
        .with(request -> { request.setRemoteAddr("127.0.0.2"); return request; })
        .param("gameId", "1")
        .param("username", "player2"))
    .andExpect(status().isOk());
```
