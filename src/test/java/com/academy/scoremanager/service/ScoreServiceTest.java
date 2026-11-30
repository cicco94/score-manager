package com.academy.scoremanager.service;

import com.academy.scoremanager.dto.Score;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ScoreServiceTest {

    private final ScoreService scoreService = new ScoreService();

    @Test
    void shouldReturnScoresForGame() {
        // Given
        Long gameId = 1L;
        String username = "player4";

        // When
        List<Score> scores = scoreService.findScores(gameId, username);

        // Then
        assertNotNull(scores);
        assertEquals(4, scores.size());

        assertEquals(gameId, scores.get(0).gameId());
        assertEquals(gameId, scores.get(1).gameId());
        assertEquals(gameId, scores.get(2).gameId());
        assertEquals(gameId, scores.get(3).gameId());
    }

    @Test
    void shouldReturnExpectedPlayersAndScores() {
        // Given
        Long gameId = 1L;
        String username = "player4";

        // When
        List<Score> scores = scoreService.findScores(gameId, username);

        // Then
        assertEquals("player1", scores.get(0).username());
        assertEquals(100L, scores.get(0).score());

        assertEquals("player2", scores.get(1).username());
        assertEquals(90L, scores.get(1).score());

        assertEquals("player3", scores.get(2).username());
        assertEquals(80L, scores.get(2).score());

        assertEquals(username, scores.get(3).username());
        assertEquals(69L, scores.get(3).score());
    }

    @Test
    void shouldUseProvidedUsernameForLastScore() {
        // Given
        Long gameId = 42L;
        String username = "cicco94";

        // When
        List<Score> scores = scoreService.findScores(gameId, username);

        // Then
        Score lastScore = scores.get(3);

        assertEquals(gameId, lastScore.gameId());
        assertEquals(username, lastScore.username());
        assertEquals(69L, lastScore.score());
    }

    @Test
    void shouldReturnScoresInExpectedOrder() {
        // Given
        Long gameId = 1L;
        String username = "player4";

        // When
        List<Score> scores = scoreService.findScores(gameId, username);

        // Then
        assertEquals(
                List.of("player1", "player2", "player3", username),
                scores.stream()
                        .map(Score::username)
                        .toList()
        );

        assertEquals(
                List.of(100L, 90L, 80L, 69L),
                scores.stream()
                        .map(Score::score)
                        .toList()
        );
    }
}
