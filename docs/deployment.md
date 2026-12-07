# Deployment

## Docker image

A prebuilt image is published on Docker Hub as `d8rcicco94/score-manager`.

```bash
docker run --rm -p 8080:8080 \
  -e SCORE_MANAGER_MONGODB_BASE_URI="mongodb+srv://<user>:<password>@<cluster>/<db>" \
  d8rcicco94/score-manager:latest
```

| Variable | Default | Description |
|---|---|---|
| `SCORE_MANAGER_MONGODB_BASE_URI` | — (required) | MongoDB connection string |
| `PORT` | `8080` | Port the app listens on inside the container |

## Building the image

The `dockerfile` is a multi-stage build:

1. **build** stage: Ubuntu 24.04 + Temurin JDK 27, resolves dependencies with the Maven Wrapper
   (`dependency:go-offline`, cached as a layer) and runs `./mvnw clean package -DskipTests`.
2. **runtime** stage: Ubuntu 24.04 + Temurin JRE 27, copies only the JAR and starts it with
   `java -Dserver.port=${PORT:-8080} -jar app.jar`.

```bash
docker build -t score-manager -f dockerfile .
docker tag score-manager d8rcicco94/score-manager:latest
docker push d8rcicco94/score-manager:latest
```

!!! info "Secrets"
    `.dockerignore` excludes `src/main/resources/application-local.yaml` (plus `target/`, `.venv/`,
    `site/`, `docs/`, `.git/`), so local credentials never end up inside the image.

## Docker Compose example

```yaml
services:
  mongo:
    image: mongo:8
    ports: ["27017:27017"]
  score-manager:
    image: d8rcicco94/score-manager:latest
    ports: ["8080:8080"]
    environment:
      SCORE_MANAGER_MONGODB_BASE_URI: mongodb://mongo:27017/score-manager
    depends_on: [mongo]
```

## Production checklist

- Provide `SCORE_MANAGER_MONGODB_BASE_URI` through a secret manager, not baked into the image.
- Create the indexes listed in [Architecture](architecture.md#data-model).
- Run a single replica, or replace the in-memory [rate limiter](api/rate-limiting.md) with a shared one.
- Behind a reverse proxy, set `SERVER_FORWARD_HEADERS_STRATEGY=framework` so rate limiting uses the real client IP.
- Consider disabling Swagger UI publicly (see [Configuration](configuration.md)).
