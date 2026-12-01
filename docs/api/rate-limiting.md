# Rate limiting

Score Manager protects its endpoints with a lightweight, in-memory rate limiter built on Spring AOP.

Currently only `GET /scores` is rate limited (1 request / 10 s per caller); `POST /scores` is not.

## Usage

Annotate a controller method with `@RateLimit` and set the window length in seconds:

```java
@GetMapping
@RateLimit(seconds = 10)
public List<Score> getScores(@RequestParam Long gameId, @RequestParam String username) { ... }
```

| Attribute | Default | Meaning |
|---|---|---|
| `seconds` | `1` | Window during which a caller may make **one** request |

## How it works

`RateLimitAspect` wraps every method annotated with `@RateLimit`:

1. **Identify the caller**: the authenticated principal name if present, otherwise the client IP
   (`HttpServletRequest#getRemoteAddr`).
2. **Build a key**: `<method signature>:<caller>`, so limits are per endpoint *and* per caller.
3. **Check the window** atomically (`ConcurrentHashMap#compute`): if there was no previous accepted
   request, or it is older than the window, the request is accepted and its timestamp stored.
4. Otherwise a `ResponseStatusException(429 TOO_MANY_REQUESTS)` is thrown.

Rejected requests **do not** extend the window: the caller can retry as soon as the window that
started with the last *accepted* request has elapsed.

```mermaid
flowchart TD
    A[Request] --> B{Last accepted request<br/>for method+caller?}
    B -- none --> OK[Store now, proceed]
    B -- older than window --> OK
    B -- inside window --> KO[429 Too Many Requests]
```

## Limitations

!!! warning "Things to keep in mind"
    - **Single instance only**: state is held in the JVM. With several replicas each one has its own
      counters; restarting the app resets them. Use a shared store (e.g. Redis, Bucket4j) to scale out.
    - **Behind a proxy / load balancer** `getRemoteAddr()` returns the proxy address, so all clients
      share one limit. Enable `server.forward-headers-strategy=framework` (or `native`) so the real
      client IP from `X-Forwarded-For` is used.
    - **No eviction**: one entry per method+caller is kept forever. Fine for small deployments, but
      memory grows with the number of distinct callers.
    - **No `Retry-After` header** is sent with `429` responses.
