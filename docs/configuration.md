# Configuration

Configuration lives in `src/main/resources/application.yaml` and can be overridden with
Spring profiles, environment variables or command-line arguments.

## Properties

| Property | Environment variable | Default | Description |
|---|---|---|---|
| `spring.mongodb.uri` | `SPRING_MONGODB_URI` | placeholder (must be set) | MongoDB connection string |
| `server.port` | `SERVER_PORT` (or `PORT` in Docker) | `8080` | HTTP port |
| `server.forward-headers-strategy` | `SERVER_FORWARD_HEADERS_STRATEGY` | `framework` | Trust `X-Forwarded-*` headers from the reverse proxy |
| `springdoc.api-docs.path` | `SPRINGDOC_API_DOCS_PATH` | `/v3/api-docs` | OpenAPI JSON path |
| `springdoc.swagger-ui.path` | `SPRINGDOC_SWAGGER_UI_PATH` | `/swagger-ui.html` | Swagger UI path (redirects to `/swagger-ui/index.html`) |
| `score-manager.api.version` | `SCORE_MANAGER_API_VERSION` | `0.0.1-SNAPSHOT` | Version shown in the OpenAPI document |

## Profiles

### `local`

`application-local.yaml` is **git-ignored** and meant to hold your personal connection string:

```yaml
spring:
  mongodb:
    uri: mongodb+srv://<user>:<password>@<cluster>/score-manager
```

Activate it with:

```bash
./mvnw spring-boot:run -Dspring-boot.run.profiles=local
# or
java -jar target/score-manager-0.0.1-SNAPSHOT.jar --spring.profiles.active=local
```

!!! warning "Keep secrets out of the image"
    The Dockerfile copies the whole `src` folder, so an `application-local.yaml` present on the
    build machine ends up inside the JAR. Prefer passing `SPRING_MONGODB_URI` at runtime and
    add a `.dockerignore` that excludes `src/main/resources/application-local.yaml`.

## Behind a reverse proxy

In production TLS is usually terminated by a proxy and the app receives plain HTTP.
`server.forward-headers-strategy: framework` makes the app trust `X-Forwarded-Proto/Host/For`,
so the public host name is used in generated URLs and the rate limiter sees the real client IP.

## Swagger uses HTTPS outside localhost

`OpenApiConfig` registers a springdoc `ServerBaseUrlCustomizer` that rewrites the server URL of the
OpenAPI document from `http://` to `https://` (host and port unchanged), so Swagger UI's
"Try it out" calls go over HTTPS. Local hosts are left untouched, so no certificate is needed for
development:

| Environment | Swagger UI calls |
|---|---|
| `localhost`, `127.0.0.1`, `[::1]` | `http://localhost:8080/...` (unchanged) |
| Cloud / production / any other host | `https://<your-host>/...` |

!!! note
    The rewrite only affects the URLs Swagger UI uses. The API must be reachable over HTTPS on
    non-local hosts, which is normally the case behind a TLS-terminating proxy.

## Disabling Swagger in production

If you don't want to expose the API docs publicly:

```bash
SPRINGDOC_API_DOCS_ENABLED=false
SPRINGDOC_SWAGGER_UI_ENABLED=false
```
