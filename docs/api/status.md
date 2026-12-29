# Status (database warm-up)

| Method | Path | Description | Rate limit |
|---|---|---|---|
| `GET` | `/status` | Wakes up the database and tells whether it answers | 1 request / s per caller |

## Why it exists

Cloud Run scales the service down when nobody uses it, and the database connection goes idle: the first real
request after a pause is slow. `GET /status` runs a tiny query (`ScoreRepository.existsAny()`, "is there at least one
document in `scores`?") so that the service and the database are awake before the user needs them.

The [NextNStream frontend](https://nextnstream.web.app) calls it **from the browser**, without waiting for the answer:

- when the app starts
- when the Score Manager page is opened

## Request

```
GET /status
```

No parameters, no body.

## Responses

| Status | Body | Meaning |
|---|---|---|
| `200 OK` | `true` | The database answered and contains at least one score |
| `200 OK` | `false` | The database answered and the `scores` collection is empty |
| `429 Too Many Requests` | | The caller already called this endpoint in the last second |
| `5xx` | error JSON | The database could not be reached |

## Example

```bash
curl -i https://score-manager-791045478622.europe-west1.run.app/status
```

```http
HTTP/1.1 200 OK
Content-Type: application/json

true
```

## CORS

`GET /status` can be called from any origin: it is public, read-only and returns just `true`/`false`. The list in
`score-manager.cors.allowed-origins` applies to `/scores` only (see [Configuration](../configuration.md#cors)), so
a monitoring check that sends its own `Origin` header, e.g. from Grafana, does not get a `403`.

## Implementation

```mermaid
flowchart LR
    C[Browser / client] -->|GET /status| RL[RateLimitAspect]
    RL --> SC[StatusController]
    SC --> W[DbWarmer]
    W --> S[ScoreService.existsAny]
    S --> R[ScoreRepository.existsAny]
    R --> DB[(MongoDB)]
```

| Class | Package | Role |
|---|---|---|
| `StatusController` | `controller` | Exposes `GET /status`, rate limited with `@RateLimit(seconds = 1)` |
| `DbWarmer` | `warmer` | Runs the warm-up query through `ScoreService` |
| `ScoreRepository.existsAny()` | `repository` | `@Query(value = "{}", exists = true)`: the cheapest possible query on `scores` |
