# API Overview

| | |
|---|---|
| Base URL (local) | `http://localhost:8080` |
| Format | JSON (`application/json`) |
| Authentication | none |
| Rate limiting | per caller, per endpoint (see [Rate limiting](rate-limiting.md)) |

## Endpoints

| Method | Path | Description | Rate limit |
|---|---|---|---|
| `GET` | [`/scores`](scores.md#get-the-leaderboard-of-a-game) | Leaderboard of a game (top 10 + requesting player) | 1 request / s |
| `POST` | [`/scores`](scores.md#submit-a-score) | Store a new score, returns its id | 1 request / s |
| `GET` | [`/status`](status.md) | Wakes up the database (called by the frontend), returns `true`/`false` | 1 request / s |

## Interactive documentation

The OpenAPI 3 specification is generated at runtime by
[springdoc-openapi](https://springdoc.org/) from the controller annotations.

| Resource | URL |
|---|---|
| Swagger UI | <http://localhost:8080/swagger-ui/index.html> |
| OpenAPI JSON | <http://localhost:8080/v3/api-docs> |
| OpenAPI YAML | <http://localhost:8080/v3/api-docs.yaml> |

You can import the JSON/YAML spec into Postman, Insomnia or a client generator such as
[OpenAPI Generator](https://openapi-generator.tech/):

```bash
curl -o openapi.json http://localhost:8080/v3/api-docs
```
