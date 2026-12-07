# Getting Started

## Prerequisites

| Tool | Version | Needed for |
|---|---|---|
| JDK | 27 | building and running locally |
| MongoDB | any recent version, local or Atlas | storing scores |
| Docker | recent | running the image, integration tests |

Maven does not need to be installed: the project ships with the Maven Wrapper (`mvnw` / `mvnw.cmd`).

## 1. Clone the repository

```bash
git clone https://github.com/cicco94/score-manager.git
cd score-manager
```

## 2. Point the app to MongoDB

The committed `application.yaml` only contains a placeholder connection string.
Provide a real one in one of these ways (see [Configuration](configuration.md)):

=== "Environment variable"

    ```bash
    export SCORE_MANAGER_MONGODB_BASE_URI="mongodb://localhost:27017/score-manager"
    ```

=== "Local profile"

    Create `src/main/resources/application-local.yaml` (it is git-ignored):

    ```yaml
    spring:
      mongodb:
        uri: mongodb://localhost:27017/score-manager
    ```

!!! tip "No MongoDB at hand?"
    Start one with Docker:
    `docker run -d --name mongo -p 27017:27017 mongo:8`

## 3. Run the application

=== "Linux / macOS"

    ```bash
    ./mvnw spring-boot:run
    # or, with the local profile
    ./mvnw spring-boot:run -Dspring-boot.run.profiles=local
    ```

=== "Windows"

    ```powershell
    .\mvnw.cmd spring-boot:run
    # or, with the local profile
    .\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=local"
    ```

=== "Docker"

    ```bash
    docker run --rm -p 8080:8080 \
      -e SCORE_MANAGER_MONGODB_BASE_URI="mongodb+srv://<user>:<password>@<cluster>/<db>" \
      d8rcicco94/score-manager:latest
    ```

The API listens on <http://localhost:8080>.

## 4. Load some data

Submit a few scores through the API (each call returns the id of the new document):

```bash
curl -X POST http://localhost:8080/scores -H "Content-Type: application/json" \
  -d '{"gameId": 1, "username": "player1", "score": 100}'
curl -X POST http://localhost:8080/scores -H "Content-Type: application/json" \
  -d '{"gameId": 1, "username": "player2", "score": 90}'
curl -X POST http://localhost:8080/scores -H "Content-Type: application/json" \
  -d '{"gameId": 1, "username": "cicco94", "score": 42}'
```

Or insert them directly into the `scores` collection with `mongosh`:

```javascript
use score-manager
db.scores.insertMany([
  { gameId: NumberLong(1), username: "player1", score: NumberLong(100) },
  { gameId: NumberLong(1), username: "player2", score: NumberLong(90) },
  { gameId: NumberLong(1), username: "cicco94", score: NumberLong(42) }
])
```

## 5. Call the API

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

!!! note
    The endpoint is rate limited: calling it again from the same client within 1 second returns
    `429 Too Many Requests`. See [Rate limiting](api/rate-limiting.md).

Or explore it interactively in Swagger UI: <http://localhost:8080/swagger-ui/index.html>.
On non-local hosts Swagger UI always calls the API over HTTPS
(see [Configuration](configuration.md#swagger-uses-https-outside-localhost)).
