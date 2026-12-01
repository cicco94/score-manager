# Scores API

## Get the leaderboard of a game

Returns the **top 10 scores** of a game, ordered by score (highest first).
If the requesting player is not in the top 10, their **personal best** is appended as an 11th entry.

```
GET /scores?gameId={gameId}&username={username}
```

### Query parameters

| Name | Type | Required | Description | Example |
|---|---|---|---|---|
| `gameId` | integer (int64) | yes | Identifier of the game | `1` |
| `username` | string | yes | Player whose best score must be visible (case-sensitive) | `cicco94` |

### Responses

| Status | Meaning |
|---|---|
| `200 OK` | JSON array of [`Score`](#score-object) objects (0 to 11 elements) |
| `400 Bad Request` | `gameId` or `username` missing, or `gameId` is not a number |
| `429 Too Many Requests` | The caller already called this endpoint in the last 10 seconds |

See [Errors](errors.md) for the error body format.

### Score object

| Field | Type | Description |
|---|---|---|
| `gameId` | integer (int64) | Identifier of the game |
| `username` | string | Player name |
| `score` | integer (int64) | Points obtained; higher is better |

### Behaviour

| Situation | Result |
|---|---|
| Player is in the top 10 | Top 10 only (player already included) |
| Player is outside the top 10 | Top 10 + player's best score as the last element |
| Player has no score for the game | Top 10 only |
| Game has no scores | Empty array `[]` |

### Examples

=== "Player in the top 10"

    ```bash
    curl "http://localhost:8080/scores?gameId=1&username=cicco94"
    ```

    ```json
    [
      { "gameId": 1, "username": "player1", "score": 100 },
      { "gameId": 1, "username": "cicco94", "score": 90 },
      { "gameId": 1, "username": "player3", "score": 80 }
    ]
    ```

=== "Player outside the top 10"

    ```bash
    curl "http://localhost:8080/scores?gameId=1&username=cicco94"
    ```

    ```json
    [
      { "gameId": 1, "username": "player1",  "score": 1000 },
      { "gameId": 1, "username": "player2",  "score": 990 },
      { "gameId": 1, "username": "player3",  "score": 980 },
      { "gameId": 1, "username": "player4",  "score": 970 },
      { "gameId": 1, "username": "player5",  "score": 960 },
      { "gameId": 1, "username": "player6",  "score": 950 },
      { "gameId": 1, "username": "player7",  "score": 940 },
      { "gameId": 1, "username": "player8",  "score": 930 },
      { "gameId": 1, "username": "player9",  "score": 920 },
      { "gameId": 1, "username": "player10", "score": 910 },
      { "gameId": 1, "username": "cicco94",  "score": 50 }
    ]
    ```

=== "Missing parameter"

    ```bash
    curl -i "http://localhost:8080/scores?gameId=1"
    ```

    ```http
    HTTP/1.1 400 Bad Request
    ```

=== "Rate limited"

    ```bash
    curl -i "http://localhost:8080/scores?gameId=1&username=cicco94"
    curl -i "http://localhost:8080/scores?gameId=1&username=cicco94"   # within 10 s
    ```

    ```http
    HTTP/1.1 429 Too Many Requests
    ```

### Rate limiting

This endpoint accepts **one request every 10 seconds per caller**.
Additional requests return `429 Too Many Requests`. See [Rate limiting](rate-limiting.md).
