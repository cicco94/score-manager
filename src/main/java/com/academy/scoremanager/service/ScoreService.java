package com.academy.scoremanager.service;

import com.academy.scoremanager.dao.ScoreDao;
import com.academy.scoremanager.dto.Score;
import com.academy.scoremanager.mapper.ScoreMapper;
import com.academy.scoremanager.repository.ScoreRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ScoreService {
    private final ScoreRepository scoreRepository;
    private final ScoreMapper scoreMapper;

    public List<Score> findScores(final Long gameId, final String username) {
        List<ScoreDao> top10ByGameIdOrderByScoreDesc = scoreRepository.findTop10ByGameIdOrderByScoreDesc(gameId);
        if(top10ByGameIdOrderByScoreDesc.stream().noneMatch(s -> s.getUsername().equals(username))) {
            scoreRepository.findTopByGameIdAndUsernameOrderByScoreDesc(gameId, username)
                    .ifPresent(top10ByGameIdOrderByScoreDesc::add);
        }
        return  scoreMapper.toDto(top10ByGameIdOrderByScoreDesc);
    }
}
