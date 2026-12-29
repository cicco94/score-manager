# Architecture

Score Manager follows a classic layered Spring Boot architecture.

```mermaid
flowchart LR
    C[Client] -->|GET /scores<br/>POST /scores| RL[RateLimitAspect]
    C -->|GET /status| RL
    RL --> CT[ScoreController]
    RL --> ST[StatusController]
    ST --> W[DbWarmer]
    W --> S
    CT --> S[ScoreService]
    S --> R[ScoreRepository]
    R --> DB[(MongoDB<br/>scores)]
    S --> M[ScoreMapper]
    M -->|List&lt;Score&gt;| CT
```

## Packages

All code lives under `com.academy.scoremanager`.

| Package | Class | Responsibility |
|---|---|---|
| (root) | `ScoreManagerApplication` | Spring Boot entry point |
| `controller` | `ScoreController` | Exposes `GET /scores` and `POST /scores` |
| `controller` | `StatusController` | Exposes `GET /status`, the database warm-up called by the frontend ([Status](api/status.md)) |
| `warmer` | `DbWarmer` | Runs the warm-up query (`ScoreService.existsAny()`) |
| `service` | `ScoreService` | Builds the leaderboard (top 10 + requesting player) and stores new scores |
| `repository` | `ScoreRepository` | Spring Data MongoDB derived queries, plus `existsAny()` for the warm-up |
| `dao` | `ScoreDao` | MongoDB document mapped to the `scores` collection |
| `dto` | `Score` | Public JSON representation returned by the API |
| `mapper` | `ScoreMapper` | MapStruct mapper `ScoreDao` ↔ `Score` |
| `annotation` | `RateLimit` | Marks endpoints that must be rate limited |
| `aspect` | `RateLimitAspect` | AOP advice that enforces `@RateLimit` |
| `logging` | `HttpLoggingFilter` | Logs caller, request and response of every HTTP call and sets its `traceId` ([HTTP logs](configuration.md#http-logs-and-traceid)) |
| `logging` | `CloudLoggingFormatter` | JSON log lines linked to the Cloud Run request log |
| `config` | `OpenApiConfig` | OpenAPI / Swagger metadata |
| `config` | `CorsConfig` | Lets the browser frontends (`score-manager.cors.allowed-origins`) call `/scores`, and any origin call `GET /status` |

## Request flow

### Reading the leaderboard

```mermaid
sequenceDiagram
    participant Client
    participant Aspect as RateLimitAspect
    participant Controller as ScoreController
    participant Service as ScoreService
    participant Repo as ScoreRepository
    participant Mongo as MongoDB

    Client->>Aspect: GET /scores?gameId=1&username=bob
    alt called again within the window
        Aspect-->>Client: 429 Too Many Requests
    else allowed
        Aspect->>Controller: proceed
        Controller->>Service: findScores(1, "bob")
        Service->>Repo: findTop10ByGameIdOrderByScoreDesc(1)
        Repo->>Mongo: find + sort score desc + limit 10
        alt "bob" not in top 10
            Service->>Repo: findTopByGameIdAndUsernameOrderByScoreDesc(1, "bob")
            Repo->>Mongo: find + sort score desc + limit 1
        end
        Service-->>Controller: List<Score> (max 11)
        Controller-->>Client: 200 OK (JSON array)
    end
```

### Submitting a score

```mermaid
sequenceDiagram
    participant Client
    participant Controller as ScoreController
    participant Service as ScoreService
    participant Mapper as ScoreMapper
    participant Repo as ScoreRepository
    participant Mongo as MongoDB

    Client->>Controller: POST /scores {gameId, username, score}
    Controller->>Service: save(score)
    Service->>Mapper: toDao(score)
    Service->>Repo: save(scoreDao)
    Repo->>Mongo: insert into scores
    Mongo-->>Repo: generated _id
    Service-->>Controller: id
    Controller-->>Client: 200 OK (id as text)
```

`ScoreService.save(score)` copies `gameId`, `username` and `score` into a new document, so every
call inserts a new entry; existing scores are never updated.

## Leaderboard logic

`ScoreService.findScores(gameId, username)`:

1. Loads the 10 highest scores of the game, ordered by `score` descending.
2. If none of them belongs to `username` (case-sensitive match), loads that player's best score for the game.
3. If the player has a score, it is **appended at the end** of the list (as the 11th element).
4. Maps the documents to `Score` DTOs (the MongoDB `_id` is not exposed).

Consequences worth knowing:

- The response contains **at most 11 entries** and can be empty if the game has no scores.
- The player's rank is **not** returned; when the player is the 11th entry, the client only knows
  they are outside the top 10.
- A player can appear more than once in the top 10 if they have several high scores: every
  document is a separate score.

## Data model

Collection: `scores`

| Field | Type | Description |
|---|---|---|
| `_id` | String / ObjectId | Document id (not exposed by the API) |
| `gameId` | Long | Identifier of the game |
| `username` | String | Player name |
| `score` | Long | Points; higher is better |

!!! tip "Recommended index"
    Both queries filter on `gameId` (and `username`) and sort by `score` descending.
    For larger collections create these indexes:

    ```javascript
    db.scores.createIndex({ gameId: 1, score: -1 })
    db.scores.createIndex({ gameId: 1, username: 1, score: -1 })
    ```

## Rate limiting

See [Rate limiting](api/rate-limiting.md) for the design of `@RateLimit` and `RateLimitAspect`.
