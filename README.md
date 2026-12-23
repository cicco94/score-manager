# Score Manager

[![Tests](https://github.com/cicco94/score-manager/actions/workflows/tests.yml/badge.svg)](https://github.com/cicco94/score-manager/actions/workflows/tests.yml)
![Java](https://img.shields.io/badge/Java-27-orange)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.2-brightgreen)
![MongoDB](https://img.shields.io/badge/MongoDB-Data-green)
[![Docker](https://img.shields.io/badge/Docker-d8rcicco94%2Fscore--manager-blue)](https://hub.docker.com/r/d8rcicco94/score-manager)

REST API that **stores game scores** and serves **leaderboards**, backed by MongoDB.

Clients submit scores with `POST /scores`. Given a game and a player, `GET /scores` returns the **top 10 scores** of the game and, if the
player is not among them, appends the player's **personal best** as an 11th entry, so a client can
show the leaderboard and "where am I" with a single call.

## Part of NextNStream

![NextNStream data flow: frontend → cloud backend → database](docs/images/nextnstream-flow.png)

Score Manager is the **Stream** half of NextNStream: the cloud backend, built by hand with Java and
Spring Boot and deployed on Google Cloud Run. It receives data from the frontend, validates it, applies
rate limiting, records logs and metrics, and writes every score to the database.

The **Next** half, the frontend built with Generative AI, lives in
[NextNStream](https://github.com/cicco94/NextNStream).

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

### Who calls this API

The [NextNStream frontend](https://nextnstream.web.app) ([source](https://github.com/cicco94/NextNStream)) calls this API
**directly from the browser**. The frontend is served at `https://nextnstream.web.app` by **Firebase Hosting**, which gives it
a free short address and HTTPS and forwards every request to the frontend's Cloud Run service:

```
browser
  │  1. opens https://nextnstream.web.app
  ▼
Firebase Hosting          free address + HTTPS, forwards every request to Cloud Run
  ▼
Cloud Run: nextnstream-frontend   (nginx + Angular shell + score-manager micro-frontend)
  │  2. the page calls the API directly from the browser
  ▼
https://score-manager-791045478622.europe-west1.run.app/scores
  │     backend on Cloud Run (Spring Boot)
  │  3. reads / writes
  ▼
database
```

| Frontend page | API call |
|---|---|
| Score Manager → **Leaderboard** | `GET /scores?gameId={id}&username={name}` |
| Score Manager → **Submit a score** | `POST /scores` with `{ "gameId", "username", "score" }` |

Because the frontend runs on a different domain, the browser checks **CORS**: the API answers only to the
origins listed in `score-manager.cors.allowed-origins` (`application.yaml`), currently
`http://localhost:4200`, `http://localhost:4201`, `https://nextnstream-frontend-791045478622.europe-west1.run.app`,
`https://nextnstream.web.app` and `https://nextnstream.firebaseapp.com`.
`nextnstream.web.app` and `nextnstream.firebaseapp.com` were added for Firebase Hosting: for the browser they are
different sites from the `run.app` address. When the frontend gets a new address, add it there (or with the `SCORE_MANAGER_CORS_ALLOWED_ORIGINS`
environment variable on Cloud Run), see [docs/configuration.md](docs/configuration.md#cors).

## Deploy from your PC with one command: `deploy.ps1`

```powershell
.\deploy.ps1
```

The script always uses **the code in this folder** (committed or not, no `git push` needed) and:

1. prints the CORS origins it is about to publish, and warns if `application.yaml` contains a real
   MongoDB connection string (it would end up in the public Docker Hub image)
2. builds the image and tags it twice: `europe-west1-docker.pkg.dev/score-manager-516407/nextnstream/score-manager:latest`
   (Google **Artifact Registry**, created automatically the first time) and `d8rcicco94/score-manager:latest` (Docker Hub)
3. pushes it to both registries
4. deploys the **Artifact Registry** image on Cloud Run (environment variables and secrets already on the service
   are kept) and checks that the new revision runs exactly the image just pushed. Cloud Run does not deploy from
   Docker Hub directly: it reads Docker Hub through Google's mirror (`mirror.gcr.io`), which may not have a freshly
   pushed image yet (*Image ... not found*)
5. checks CORS on the live API for every `https://` origin in `score-manager.cors.allowed-origins`

Requirements, once: Docker Desktop running and `docker login` (Docker Hub); the Google Cloud CLI installed
(`winget install --id Google.CloudSDK -e`, then reopen the terminal) and `gcloud init` with the project
`score-manager-516407`. The script stops immediately if `docker`, `gcloud` or `curl.exe` is missing.

## Features

- Leaderboard endpoint: `GET /scores?gameId={id}&username={name}`
- Score submission: `POST /scores` with `{ gameId, username, score }`, returns the new document id
- Database warm-up: `GET /status`, called by the frontend so the first real request isn't slow
- **CORS** for the browser frontends (NextNStream on Firebase Hosting and Cloud Run)
- MongoDB persistence with Spring Data derived queries
- OpenAPI 3 spec and Swagger UI (springdoc)
- Per-caller **rate limiting** via a custom `@RateLimit` annotation and Spring AOP
- MapStruct DTO mapping, Lombok
- Unit, web-slice and Testcontainers integration tests, run on GitHub Actions
- Multi-stage Docker image

## Tech stack

Java 27 · Spring Boot 4.2 (Web MVC, Data MongoDB, Validation, AOP) · springdoc-openapi 3 · MapStruct · Lombok ·
JUnit 5 · Mockito · Testcontainers · Maven Wrapper · Docker · MkDocs Material

## Quick start

### With Docker

```bash
docker run --rm -p 8080:8080 \
  -e SCORE_MANAGER_MONGODB_BASE_URI="mongodb+srv://<user>:<password>@<cluster>/<db>" \
  d8rcicco94/score-manager:latest
```

### From source

Requirements: JDK 27 and a MongoDB instance (`docker run -d -p 27017:27017 mongo:8` works).

```bash
git clone https://github.com/cicco94/score-manager.git
cd score-manager

export SCORE_MANAGER_MONGODB_BASE_URI="mongodb://localhost:27017/score-manager"
./mvnw spring-boot:run            # Windows: .\mvnw.cmd spring-boot:run
```

Alternatively put the connection string in `src/main/resources/application-local.yaml`
(git-ignored) and run with `-Dspring-boot.run.profiles=local`.

### Try it

```bash
# submit a score (returns the id of the new document)
curl -X POST "http://localhost:8080/scores" \
  -H "Content-Type: application/json" \
  -d '{"gameId": 1, "username": "cicco94", "score": 42}'

# read the leaderboard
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
| `GET` | `/scores?gameId={id}&username={name}` | Top 10 scores of a game + the player's best if outside the top 10 | 1 req / s per caller |
| `POST` | `/scores` | Store a new score `{ gameId, username, score }` | 1 req / s per caller |
| `GET` | `/status` | Wakes up the database: `true`/`false` (at least one score stored) | 1 req / s per caller |

**`GET /scores`**: `200` JSON array of `{ gameId, username, score }` (0 to 11 elements) ·
`400` missing parameter or non-numeric `gameId` · `429` rate limit exceeded.

**`POST /scores`**: `200` with the id of the new document as plain text · `400` malformed body,
missing `gameId`/`score` or blank `username` · `429` rate limit exceeded. Every call inserts a new score; existing ones are never overwritten.

**`GET /status`**: `200` with `true` or `false` · `429` rate limit exceeded. Used by the frontend as a warm-up
(Cloud Run and the database are slow on the first request after a pause), see [docs/api/status.md](docs/api/status.md).

Full reference: [docs/api/scores.md](docs/api/scores.md).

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
| `score-manager.mongodb.base-uri` | `SCORE_MANAGER_MONGODB_BASE_URI` | placeholder, **must be set** |
| `server.port` | `SERVER_PORT` / `PORT` (Docker) | `8080` |

See [docs/configuration.md](docs/configuration.md) for all options.

## Testing

```bash
./mvnw test
```

The suite covers the service, controller (both endpoints and validation), mapper, rate limiter and
Swagger configuration with unit tests, plus `ScoreRepositoryTest`, which uses Testcontainers and
needs a running Docker daemon. See [docs/development/testing.md](docs/development/testing.md).
CI runs the same command on every push and pull request.

## Project structure

```
src/main/java/com/academy/scoremanager/
├── annotation/   @RateLimit
├── aspect/       RateLimitAspect (AOP rate limiter)
├── config/       OpenApiConfig (Swagger metadata), CorsConfig (browser frontends)
├── controller/   ScoreController (GET/POST /scores), StatusController (GET /status)
├── dao/          ScoreDao (MongoDB document, "scores" collection)
├── dto/          Score (API model)
├── logging/      HttpLoggingFilter (one log per HTTP call, traceId), CloudLoggingFormatter (JSON logs)
├── mapper/       ScoreMapper (MapStruct)
├── repository/   ScoreRepository (Spring Data MongoDB)
├── service/      ScoreService (leaderboard logic, score storage)
└── warmer/       DbWarmer (database warm-up behind GET /status)
```

More details in [docs/architecture.md](docs/architecture.md).

## Docker

```bash
docker build --no-cache -t d8rcicco94/score-manager:latest -f dockerfile .
docker push d8rcicco94/score-manager:latest
docker run --name score-manager -p 8080:8080 d8rcicco94/score-manager:latest
```

See [docs/deployment.md](docs/deployment.md) for Docker Compose and a production checklist.

## GCP

```bash
gcloud run deploy score-manager \
--image=docker.io/d8rcicco94/score-manager:latest \
--region=europe-west1 \
--cpu-throttling \
--allow-unauthenticated \
--update-env-vars "DEBUG=true,LOGGING_LEVEL_IO_MICROMETER=DEBUG"
```