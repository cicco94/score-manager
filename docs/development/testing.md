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
| `ScoreServiceTest` | Unit (Mockito) | Top 10 logic, appending the player's best score, player without score | no |
| `ScoreControllerTest` | Web slice (`@WebMvcTest`) | JSON response, `400` on missing/invalid parameters, rate limit keyed per caller IP | no |
| `ScoreRepositoryTest` | Integration (`@SpringBootTest` + Testcontainers) | Derived Mongo queries against a real `mongo:8.3.17` container | **yes** |
| `ScoreManagerApplicationTests` | Smoke | Spring context loads | no |

!!! info "Testcontainers"
    `ScoreRepositoryTest` starts a MongoDB container and injects its URL through
    `@DynamicPropertySource` (`spring.mongodb.uri`). Docker must be running; on CI the
    `ubuntu-latest` runner provides it.

## Rate limiting in tests

The rate limiter keeps state for the lifetime of the Spring context. Tests that call the same
endpoint several times should use different caller addresses, as
`shouldAllowRequestsFromDifferentCallers` does:

```java
mockMvc.perform(get("/scores")
        .with(request -> { request.setRemoteAddr("127.0.0.2"); return request; })
        .param("gameId", "1")
        .param("username", "player2"))
    .andExpect(status().isOk());
```
