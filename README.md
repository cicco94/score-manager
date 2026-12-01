# Score Manager

[![Tests](https://github.com/cicco94/score-manager/actions/workflows/tests.yml/badge.svg)](https://github.com/cicco94/score-manager/actions/workflows/tests.yml)
![Java](https://img.shields.io/badge/Java-27-orange)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.2-brightgreen)
![MongoDB](https://img.shields.io/badge/MongoDB-Data-green)
[![Docker](https://img.shields.io/badge/Docker-d8rcicco94%2Fscore--manager-blue)](https://hub.docker.com/r/d8rcicco94/score-manager)

REST API that serves **game leaderboards** stored in MongoDB.

Given a game and a player, `GET /scores` returns the **top 10 scores** of the game and, if the
player is not among them, appends the player's **personal best** as an 11th entry, so a client can
show the leaderboard and "where am I" with a single call.

## Features

- Leaderboard endpoint: `GET /scores?gameId={id}&username={name}`
- MongoDB persistence with Spring Data derived queries
- OpenAPI 3 spec and Swagger UI (springdoc)
- Per-caller **rate limiting** via a custom `@RateLimit` annotation and Spring AOP
- MapStruct DTO mapping, Lombok
- Unit, web-slice and Testcontainers integration tests, run on GitHub Actions
- Multi-stage Docker image

## Tech stack

Java 27 · Spring Boot 4.2 (Web MVC, Data MongoDB, AOP) · springdoc-openapi 3 · MapStruct · Lombok ·
JUnit 5 · Mockito · Testcontainers · Maven Wrapper · Docker · MkDocs Material

## Quick start

### With Docker

```bash
docker run --rm -p 8080:8080 \
  -e SPRING_MONGODB_URI="mongodb+srv://<user>:<password>@<cluster>/<db>" \
  d8rcicco94/score-manager:latest
```

### From source

Requirements: JDK 27 and a MongoDB instance (`docker run -d -p 27017:27017 mongo:8` works).

```bash
git clone https://github.com/cicco94/score-manager.git
cd score-manager

export SPRING_MONGODB_URI="mongodb://localhost:27017/score-manager"
./mvnw spring-boot:run            # Windows: .\mvnw.cmd spring-boot:run
```

Alternatively put the connection string in `src/main/resources/application-local.yaml`
(git-ignored) and run with `-Dspring-boot.run.profiles=local`.

### Try it

```bash
curl "http://localhost:8080/scores?gameId=1&username=cicco94"
```

```json
[
  { "gameId": 1, "username": "player1", "score": 100 },
  { "gameId": 1, "username": "player2", "score": 90 },
  { "gameId": 1, "username": "cicco94", "score": 42 }
]
```

## API

| Method | Path | Description | Rate limit |
|---|---|---|---|
| `GET` | `/scores?gameId={id}&username={name}` | Top 10 scores of a game + the player's best if outside the top 10 | 1 req / 10 s per caller |

| Status | Meaning |
|---|---|
| `200` | JSON array of `{ gameId, username, score }` (0 to 11 elements) |
| `400` | Missing parameter or non-numeric `gameId` |
| `429` | Rate limit exceeded |

## Documentation

| What | Where |
|---|---|
| Swagger UI | http://localhost:8080/swagger-ui/index.html (on non-local hosts it always calls the API over HTTPS) |
| OpenAPI spec | http://localhost:8080/v3/api-docs (`.yaml` for YAML) |
| Project docs (MkDocs) | `mkdocs serve` → http://127.0.0.1:8000 |

Build the MkDocs site:

```bash
python -m venv .venv
source .venv/Scripts/activate
python -m pip install mkdocs
pip install -r docs/requirements.txt
mkdocs --version
mkdocs serve
```

## Configuration

| Property | Env variable | Default |
|---|---|---|
| `spring.mongodb.uri` | `SPRING_MONGODB_URI` | placeholder, **must be set** |
| `server.port` | `SERVER_PORT` / `PORT` (Docker) | `8080` |

See [docs/configuration.md](docs/configuration.md) for all options.

## Testing

```bash
./mvnw test
```

`ScoreRepositoryTest` uses Testcontainers and needs a running Docker daemon.
CI runs the same command on every push and pull request.

## Project structure

```
src/main/java/com/academy/scoremanager/
├── annotation/   @RateLimit
├── aspect/       RateLimitAspect (AOP rate limiter)
├── config/       OpenApiConfig (Swagger metadata)
├── controller/   ScoreController (GET /scores)
├── dao/          ScoreDao (MongoDB document, "scores" collection)
├── dto/          Score (API model)
├── mapper/       ScoreMapper (MapStruct)
├── repository/   ScoreRepository (Spring Data MongoDB)
└── service/      ScoreService (leaderboard logic)
```

More details in [docs/architecture.md](docs/architecture.md).

## Docker

```bash
docker build \
  -t d8rcicco94/score-manager:latest \
  -f dockerfile .

docker push d8rcicco94/score-manager:latest

docker run \
  --name score-manager \
  -p 8080:8080 \
  d8rcicco94/score-manager:latest
```

See [docs/deployment.md](docs/deployment.md) for Docker Compose and a production checklist.

## GCP

```bash
gcloud run deploy score-manager \
--image=docker.io/d8rcicco94/score-manager:latest \
--region=europe-west1 \
--no-cpu-throttling
```