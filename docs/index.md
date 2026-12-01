# Score Manager

**Score Manager** is a small Spring Boot REST API that serves **game leaderboards** stored in MongoDB.

Given a game and a player, it returns the **top 10 scores** of that game and, if the player is
not among them, appends the player's **personal best** as an extra entry. This lets a client show
both the leaderboard and "where am I" with a single call.

## Highlights

| Feature | Details |
|---|---|
| Leaderboard endpoint | `GET /scores?gameId={id}&username={name}` |
| Storage | MongoDB (`scores` collection) via Spring Data MongoDB |
| API docs | OpenAPI 3 spec + Swagger UI via springdoc |
| Protection | Per-caller rate limiting with a custom `@RateLimit` annotation (AOP) |
| Packaging | Executable JAR and multi-stage Docker image |
| Quality | Unit, web-slice and Testcontainers integration tests, run on GitHub Actions |

## Tech stack

- Java 27
- Spring Boot 4.2 (Web MVC, Data MongoDB, AOP)
- springdoc-openapi 3 (Swagger UI)
- MapStruct and Lombok
- JUnit 5, Mockito, Testcontainers
- Maven (wrapper included), Docker, GitHub Actions

## Quick links

- [Getting started](getting-started.md): run the service in a few minutes
- [Scores API](api/scores.md): the endpoint reference
- [Architecture](architecture.md): how the code is organized
- Swagger UI (when the app is running): <http://localhost:8080/swagger-ui/index.html>
- OpenAPI spec (JSON): <http://localhost:8080/v3/api-docs>
