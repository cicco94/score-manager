package com.academy.scoremanager.service;

import com.academy.scoremanager.dto.Score;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ScoreService {

    public List<Score> findScores(final Long gameId, final String username) {
        return List.of(
                Score.builder().gameId(gameId).username("player1").score(100L).build(),
                Score.builder().gameId(gameId).username("player2").score(90L).build(),
                Score.builder().gameId(gameId).username("player3").score(80L).build(),
                Score.builder().gameId(gameId).username(username).score(69L).build()
        );
    }
}
