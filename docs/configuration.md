# Configuration

Configuration lives in `src/main/resources/application.yaml` and can be overridden with
Spring profiles, environment variables or command-line arguments.

## Properties

| Property | Environment variable | Default | Description |
|---|---|---|---|
| `score-manager.mongodb.base-uri` | `SCORE_MANAGER_MONGODB_BASE_URI` | placeholder (must be set) | MongoDB connection string without query options (`spring.mongodb.uri` is built from it) |
| `server.port` | `SERVER_PORT` (or `PORT` in Docker) | `8080` | HTTP port |
| `server.forward-headers-strategy` | `SERVER_FORWARD_HEADERS_STRATEGY` | `framework` | Trust `X-Forwarded-*` headers from the reverse proxy |
| `springdoc.api-docs.path` | `SPRINGDOC_API_DOCS_PATH` | `/v3/api-docs` | OpenAPI JSON path |
| `springdoc.swagger-ui.path` | `SPRINGDOC_SWAGGER_UI_PATH` | `/swagger-ui.html` | Swagger UI path (redirects to `/swagger-ui/index.html`) |
| `score-manager.api.version` | `SCORE_MANAGER_API_VERSION` | `0.0.1-SNAPSHOT` | Version shown in the OpenAPI document |
| `score-manager.cors.allowed-origins` | `SCORE_MANAGER_CORS_ALLOWED_ORIGINS` | `http://localhost:4200,http://localhost:4201,https://nextnstream-frontend-791045478622.europe-west1.run.app,https://nextnstream.web.app,https://nextnstream.firebaseapp.com` | Browser frontends allowed to call the API (see [CORS](#cors)) |
| `score-manager.mongodb.options.*` | e.g. `SCORE_MANAGER_MONGODB_OPTIONS_MINPOOLSIZE` | driver defaults, except `minPoolSize: 1` and `maxIdleTimeMS: 300000` | MongoDB pool, timeouts, retries, read/write concern (see [MongoDB client settings](#mongodb-client-settings)) |
| `management.otlp.metrics.export.enabled` | `GRAFANA_OTLP_ENABLED` | `false` | Push metrics to Grafana Cloud (see [Monitoring](#monitoring-grafana-cloud)) |
| `management.otlp.metrics.export.url` | `GRAFANA_OTLP_URL` | `https://otlp-gateway-prod-eu-west-4.grafana.net/otlp/v1/metrics` | Grafana Cloud OTLP metrics endpoint |
| `management.otlp.metrics.export.headers.Authorization` | `GRAFANA_OTLP_AUTH` (Base64 part only) | empty | `Basic` credentials for Grafana Cloud |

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
    the Dockerfile. In containers pass `SCORE_MANAGER_MONGODB_BASE_URI` at runtime instead.

## MongoDB client settings

Spring Boot configures the MongoDB connection (`spring.mongodb.uri`) but has no properties for the
driver's pool, timeouts or retries. They live under `score-manager.mongodb.options` in
`application.yaml`, each with a comment, using the standard
[connection string option](https://www.mongodb.com/docs/manual/reference/connection-string-options/)
names. `spring.mongodb.uri` is composed in `application.yaml` from `score-manager.mongodb.base-uri`
plus every option as a query parameter, so no Java code is involved. Keep `base-uri` free of query
options, and do not set `SPRING_MONGODB_URI`: it would replace the whole URI, options included.

All values are the driver/server defaults except two, chosen for a low-traffic service on Cloud Run:

| Option | Value | Default | Why |
|---|---|---|---|
| `minPoolSize` | `1` | `0` | One connection is always ready, so the first request after a quiet period does not pay the TCP + TLS + authentication handshake |
| `maxIdleTimeMS` | `300000` (5 min) | `0` (never) | A connection silently dropped by the network is never reused; thanks to `minPoolSize` the replacement is opened in the background |

Any option can be overridden with an environment variable, e.g.
`SCORE_MANAGER_MONGODB_OPTIONS_SOCKETTIMEOUTMS=15000` (option names are case-insensitive).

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
Only `GET` and `POST` with a `Content-Type` header are allowed; any request with an `Origin` header not in
the list gets `403` and no `Access-Control-Allow-Origin` header.

`GET /status` (database warm-up, called by the frontend and by Grafana) accepts any origin.

On Cloud Run, set the list with an environment variable. Use `^;^` as delimiter, because the
value contains commas:

```bash
gcloud run services update score-manager --region europe-west1 \
  --update-env-vars "^;^SCORE_MANAGER_CORS_ALLOWED_ORIGINS=http://localhost:4200,http://localhost:4201,https://www.nextnstream.com"
```

Calls from tools such as `curl` or Swagger UI on the same domain are not affected: CORS is
enforced by browsers only.

## Monitoring (Grafana Cloud)

The app pushes its metrics to Grafana Cloud with Micrometer's OTLP registry
(`micrometer-registry-otlp`, plus `spring-boot-starter-actuator` and `spring-boot-opentelemetry`,
which Spring Boot 4 needs to auto-configure the OTLP export) during requests, at most every 30 seconds:

- HTTP requests per endpoint and status code (`http_server_requests_*`, `429` included), with
  histogram buckets for latency percentiles
- JVM: heap, garbage collection, threads, CPU
- MongoDB driver: command durations and connection pool

Export is **off by default**, so local runs and tests need no credentials. On Cloud Run it is
enabled once with an environment variable and a secret (run the same commands again to rotate the token):

```bash
# 1. Base64 of "<instance id>:<token>" (Grafana Cloud > stack > OpenTelemetry > Generate token,
#    scope metrics:write), stored in Secret Manager
printf '%s' "<instance id>:<token>" | base64 -w0 | \
  gcloud secrets create grafana-otlp-auth --data-file=- --project score-manager-516407

# 2. Let the Cloud Run runtime service account read it
SA=$(gcloud run services describe score-manager --region europe-west1 \
  --format 'value(spec.template.spec.serviceAccountName)')
gcloud secrets add-iam-policy-binding grafana-otlp-auth --project score-manager-516407 \
  --member "serviceAccount:$SA" --role roles/secretmanager.secretAccessor

# 3. Wire it into the service (kept by deploy.ps1 on later deploys)
gcloud run services update score-manager --region europe-west1 \
  --update-secrets GRAFANA_OTLP_AUTH=grafana-otlp-auth:latest \
  --update-env-vars GRAFANA_OTLP_ENABLED=true
```

In Grafana the series carry `job="nextnstream/score-manager"` (`service.namespace` + `spring.application.name`).

!!! note "Cloud Run and idle instances"
    With request-based billing (`--cpu-throttling`) Cloud Run gives the container CPU only while it serves
    a request, so a background push would time out. The app pushes at the end of a request instead, at most
    once per `step` (30 s), and once more on shutdown (`metrics/RequestDrivenOtlpMeterRegistry`). A push can
    delay that response by at most 2 seconds. While nobody calls the service, graphs have gaps.

## HTTP logs and traceId

`logging/HttpLoggingFilter` writes one log per HTTP call with the caller (IP, user agent, origin, referer), the
request (method, path, query, body), the response (status, body) and the duration. Bodies are cut at 2000 bytes;
Swagger bodies and the generic error body of a 4xx/5xx are not logged. The logs contain IP addresses and usernames.

Every log written while serving a call, MongoDB commands included, carries the same `traceId`: the one received in
`traceparent` or `X-Cloud-Trace-Context` (Cloud Run always sends it), otherwise a new one. The response returns it
in the `X-Trace-Id` header.

On Cloud Run `deploy.ps1` switches the logs to JSON. In Logs Explorer:

```
-- everything generated by one call, the Cloud Run request log included
trace="projects/score-manager-516407/traces/<traceId>"

-- who calls /status
jsonPayload.http.path="/status"
jsonPayload.http.caller.userAgent:"synthetic-monitoring-agent"
```

## Disabling Swagger in production

If you don't want to expose the API docs publicly:

```bash
SPRINGDOC_API_DOCS_ENABLED=false
SPRINGDOC_SWAGGER_UI_ENABLED=false
```
