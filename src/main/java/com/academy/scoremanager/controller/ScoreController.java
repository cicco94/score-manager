package com.academy.scoremanager.controller;

import com.academy.scoremanager.annotation.RateLimit;
import com.academy.scoremanager.dto.Score;
import com.academy.scoremanager.service.ScoreService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * REST entry point for leaderboard queries.
 */
@RestController
@RequestMapping("/scores")
@RequiredArgsConstructor
@Tag(name = "Scores", description = "Leaderboard queries")
public class ScoreController {
    private final ScoreService scoreService;

    /**
     * Returns the top 10 scores of a game, plus the requesting player's best score
     * when that player is not already in the top 10.
     *
     * @param gameId   identifier of the game
     * @param username player whose position should always be visible
     * @return up to 11 scores, ordered by score descending (the optional 11th entry is the player's best)
     */
    @GetMapping(produces = MediaType.APPLICATION_JSON_VALUE)
    @RateLimit(seconds = 10)
    @Operation(
            summary = "Get the leaderboard of a game",
            description = """
                    Returns the **top 10 scores** of the given game, ordered by score (highest first).

                    If `username` is not among the top 10 and has at least one score for the game,
                    their **personal best** is appended as an 11th entry. If the player has no score,
                    only the top 10 are returned. Username matching is case-sensitive.

                    Rate limited: **1 request every 10 seconds per caller** (authenticated principal
                    name, otherwise client IP address).
                    """)
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Leaderboard returned (may be empty if the game has no scores)",
                    content = @Content(
                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                            array = @ArraySchema(schema = @Schema(implementation = Score.class)),
                            examples = {
                                    @ExampleObject(
                                            name = "Player in the top 10",
                                            value = """
                                                    [
                                                      {"gameId": 1, "username": "player1", "score": 100},
                                                      {"gameId": 1, "username": "cicco94", "score": 90},
                                                      {"gameId": 1, "username": "player3", "score": 80}
                                                    ]
                                                    """),
                                    @ExampleObject(
                                            name = "Player outside the top 10",
                                            summary = "The 11th entry is the requesting player's best score",
                                            value = """
                                                    [
                                                      {"gameId": 1, "username": "player1",  "score": 100},
                                                      {"gameId": 1, "username": "player2",  "score": 90},
                                                      {"gameId": 1, "username": "player3",  "score": 80},
                                                      {"gameId": 1, "username": "cicco94",  "score": 69}
                                                    ]
                                                    """)
                            })),
            @ApiResponse(
                    responseCode = "400",
                    description = "A required query parameter is missing or `gameId` is not a valid number",
                    content = @Content),
            @ApiResponse(
                    responseCode = "429",
                    description = "Too many requests: the caller already called this endpoint in the last 10 seconds",
                    content = @Content)
    })
    public List<Score> getScores(
            @Parameter(description = "Identifier of the game", example = "1", required = true)
            @RequestParam final Long gameId,
            @Parameter(description = "Player whose best score must be included in the result", example = "cicco94", required = true)
            @RequestParam final String username) {
        return scoreService.findScores(gameId, username);
    }
}
