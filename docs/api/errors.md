# Errors

Errors are produced by Spring Boot's default error handling and returned as JSON:

```json
{
  "timestamp": "2026-12-01T08:00:00.000+00:00",
  "status": 429,
  "error": "Too Many Requests",
  "path": "/scores"
}
```

| Status | When |
|---|---|
| `400 Bad Request` | `GET`: a required query parameter is missing or has the wrong type (e.g. `gameId=abc`). `POST`: body missing or malformed, or it fails validation (`@NotNull` / `@NotBlank` on `Score`) |
| `404 Not Found` | Unknown path |
| `429 Too Many Requests` | The [rate limit](rate-limiting.md) for the endpoint was exceeded |
| `500 Internal Server Error` | Unexpected failure, e.g. MongoDB unreachable |

!!! note
    The detailed `message` field is hidden by default. To include it (e.g. in development) set
    `server.error.include-message=always`.
