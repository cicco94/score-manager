package com.academy.scoremanager.service;

import com.academy.scoremanager.dao.ScoreDao;
import com.academy.scoremanager.dto.Score;
import com.academy.scoremanager.mapper.ScoreMapper;
import com.academy.scoremanager.repository.ScoreRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Business logic for building game leaderboards.
 */
@Service
@RequiredArgsConstructor
public class ScoreService {
    private final ScoreRepository scoreRepository;
    private final ScoreMapper scoreMapper;

    /**
     * Builds the leaderboard of a game for a given player.
     *
     * @param gameId   identifier of the game
     * @param username player whose best score must be visible
     * @return the top 10 scores, plus the player's best score appended at the end
     *         if the player is not already in the top 10
     */
    public List<Score> findScores(final Long gameId, final String username) {
        List<ScoreDao> top10ByGameIdOrderByScoreDesc = scoreRepository.findTop10ByGameIdOrderByScoreDesc(gameId);
        if(top10ByGameIdOrderByScoreDesc.stream().noneMatch(s -> s.getUsername().equals(username))) {
            scoreRepository.findTopByGameIdAndUsernameOrderByScoreDesc(gameId, username)
                    .ifPresent(top10ByGameIdOrderByScoreDesc::add);
        }
        return  scoreMapper.toDto(top10ByGameIdOrderByScoreDesc);
    }
}
