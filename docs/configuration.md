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
| `score-manager.cors.allowed-origins` | `SCORE_MANAGER_CORS_ALLOWED_ORIGINS` | `http://localhost:4200,http://localhost:4201,https://nextnstream-frontend-791045478622.europe-west1.run.app,https://nextnstream.web.app,https://nextnstream.firebaseapp.com` | Browser frontends allowed to call the API (see [CORS](#cors)) |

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

!!! info "Kept out of the Docker image"
    `.dockerignore` excludes `application-local.yaml`, so it never ends up inside the JAR built by
    the Dockerfile. In containers pass `SPRING_MONGODB_URI` at runtime instead.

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

## CORS

Browser frontends served from another domain (for example the NextNStream Angular apps) can call
`/scores` only if their origin is listed in `score-manager.cors.allowed-origins`
(comma-separated). Patterns are accepted, e.g. `https://*.nextnstream.com`.
For `/scores` only `GET` and `POST` with a `Content-Type` header are allowed, for `/status` (database warm-up,
called by the frontend when it loads) only `GET`; other origins get `403` on the
preflight request and no `Access-Control-Allow-Origin` header.

On Cloud Run, set the list with an environment variable. Use `^;^` as delimiter, because the
value contains commas:

```bash
gcloud run services update score-manager --region europe-west1 \
  --update-env-vars "^;^SCORE_MANAGER_CORS_ALLOWED_ORIGINS=http://localhost:4200,http://localhost:4201,https://www.nextnstream.com"
```

Calls from tools such as `curl` or Swagger UI on the same domain are not affected: CORS is
enforced by browsers only.

## Disabling Swagger in production

If you don't want to expose the API docs publicly:

```bash
SPRINGDOC_API_DOCS_ENABLED=false
SPRINGDOC_SWAGGER_UI_ENABLED=false
```
