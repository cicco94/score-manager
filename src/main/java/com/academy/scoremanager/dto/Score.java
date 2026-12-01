package com.academy.scoremanager.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Public representation of a single score, as returned by the API.
 * The MongoDB document id is intentionally not exposed.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(name = "Score", description = "A score obtained by a player in a game")
public class Score {
    @Schema(description = "Identifier of the game", example = "1")
    private Long gameId;

    @Schema(description = "Player name", example = "cicco94")
    private String username;

    @Schema(description = "Points obtained (higher is better)", example = "100")
    private Long score;
}
