package com.academy.scoremanager.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Public representation of a single score, used both as the {@code POST /scores} request body
 * and in {@code GET /scores} responses. The MongoDB document id is intentionally not exposed.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(name = "Score", description = "A score obtained by a player in a game")
public class Score {
    @Schema(description = "Identifier of the game", example = "1")
    @NotNull
    private Long gameId;

    @Schema(description = "Player name (must not be blank)", example = "cicco94")
    @NotBlank
    private String username;

    @Schema(description = "Points obtained (higher is better)", example = "100")
    @NotNull
    private Long score;
}
