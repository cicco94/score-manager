
# Scores API

## Get scores

Retrieves scores for a specific game and user.

### Endpoint

`GET /scores`

### Parameters

| Parameter | Type | Required |
|---|---|---|
| gameId | Long | Yes |
| username | String | Yes |

### Example request

```http
GET /scores?gameId=1&username=cicco94
```

### Example response

```json
[
  {
    "gameId": 1,
    "username": "player1",
    "score": 100
  }
]
```

### Rate limiting

This endpoint allows one request every 10 seconds
per caller.

Additional requests return HTTP 429.
