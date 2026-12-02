# Score Manager

**Score Manager** is a small Spring Boot REST API that **stores game scores** and serves
**leaderboards**, backed by MongoDB.

Given a game and a player, it returns the **top 10 scores** of that game and, if the player is
not among them, appends the player's **personal best** as an extra entry. This lets a client show
both the leaderboard and "where am I" with a single call.

## Live demo and links

| What | Link | Notes |
|---|---|---|
| **NextNStream** (live) | [nextnstream.web.app](https://nextnstream.web.app) | Home of NextNStream, served through Firebase Hosting |
| Score Manager page | [nextnstream.web.app/score-manager](https://nextnstream.web.app/score-manager) | The product, inside the layout |
| Frontend on Cloud Run (direct) | [nextnstream-frontend-…run.app](https://nextnstream-frontend-791045478622.europe-west1.run.app) | Same site, original Cloud Run address |
| **Score Manager API** (live) | [score-manager-…run.app](https://score-manager-791045478622.europe-west1.run.app) | Base URL of the REST API |
| Swagger UI | […/swagger-ui.html](https://score-manager-791045478622.europe-west1.run.app/swagger-ui.html) | Try `GET /scores` and `POST /scores` from the browser |
| OpenAPI spec (JSON) | […/v3/api-docs](https://score-manager-791045478622.europe-west1.run.app/v3/api-docs) | Machine-readable API description |
| Frontend source code | [github.com/cicco94/NextNStream](https://github.com/cicco94/NextNStream) | Angular 22 micro-frontends, made with Generative AI |
| Backend source code | [github.com/cicco94/score-manager](https://github.com/cicco94/score-manager) | This repository |
| Docker images | [d8rcicco94/nextnstream-frontend](https://hub.docker.com/r/d8rcicco94/nextnstream-frontend) · [d8rcicco94/score-manager](https://hub.docker.com/r/d8rcicco94/score-manager) | Public copies; Cloud Run deploys from Google Artifact Registry |

This API is called directly from the browser by the [NextNStream frontend](https://nextnstream.web.app) (served by Firebase Hosting): the leaderboard page uses
`GET /scores`, the submit form uses `POST /scores`. The frontend's address is allowed in the CORS
configuration, see [Configuration](configuration.md#cors).

## Highlights

| Feature | Details |
|---|---|
| Leaderboard endpoint | `GET /scores?gameId={id}&username={name}` |
| Score submission | `POST /scores` with `{ gameId, username, score }`, returns the new id |
| Storage | MongoDB (`scores` collection) via Spring Data MongoDB |
| API docs | OpenAPI 3 spec + Swagger UI via springdoc |
| Protection | Per-caller rate limiting with a custom `@RateLimit` annotation (AOP) |
| Packaging | Executable JAR and multi-stage Docker image |
| Quality | Unit, web-slice and Testcontainers integration tests, run on GitHub Actions |

## Tech stack

- Java 27
- Spring Boot 4.2 (Web MVC, Data MongoDB, Validation, AOP)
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
