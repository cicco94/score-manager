package com.academy.scoremanager.service;

import com.academy.scoremanager.dao.ScoreDao;
import com.academy.scoremanager.dto.Score;
import com.academy.scoremanager.mapper.ScoreMapper;
import com.academy.scoremanager.repository.ScoreRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ScoreServiceTest {

    @Mock
    private ScoreRepository scoreRepository;

    @Mock
    private ScoreMapper scoreMapper;

    @InjectMocks
    private ScoreService scoreService;

    @Test
    void shouldReturnTop10Scores() {
        Long gameId = 1L;
        String username = "player5";

        List<ScoreDao> top10 = createScores(10);
        List<Score> expected = List.of();

        when(scoreRepository.findTop10ByGameIdOrderByScoreDesc(gameId))
                .thenReturn(top10);

        when(scoreMapper.toDto(top10))
                .thenReturn(expected);

        List<Score> result = scoreService.findScores(gameId, username);

        assertEquals(expected, result);

        verify(scoreRepository)
                .findTop10ByGameIdOrderByScoreDesc(gameId);

        verify(scoreRepository, never())
                .findTopByGameIdAndUsernameOrderByScoreDesc(anyLong(), anyString());

        verify(scoreMapper).toDto(top10);
    }

    @Test
    void shouldAddUserScoreWhenUserIsNotInTop10() {
        Long gameId = 1L;
        String username = "player11";

        List<ScoreDao> top10 = new ArrayList<>(createScores(10));

        ScoreDao userScore = createScore(
                username,
                50L
        );

        when(scoreRepository.findTop10ByGameIdOrderByScoreDesc(gameId))
                .thenReturn(top10);

        when(scoreRepository.findTopByGameIdAndUsernameOrderByScoreDesc(
                gameId,
                username
        )).thenReturn(Optional.of(userScore));

        List<Score> expected = List.of();

        when(scoreMapper.toDto(top10))
                .thenReturn(expected);

        List<Score> result = scoreService.findScores(gameId, username);

        assertEquals(expected, result);

        assertEquals(11, top10.size());
        assertEquals(username, top10.get(10).getUsername());
        assertEquals(50L, top10.get(10).getScore());

        verify(scoreRepository)
                .findTop10ByGameIdOrderByScoreDesc(gameId);

        verify(scoreRepository)
                .findTopByGameIdAndUsernameOrderByScoreDesc(
                        gameId,
                        username
                );

        verify(scoreMapper).toDto(top10);
    }

    @Test
    void shouldNotAddUserScoreWhenUserIsAlreadyInTop10() {
        Long gameId = 1L;
        String username = "player5";

        List<ScoreDao> top10 = new ArrayList<>(createScores(10));

        when(scoreRepository.findTop10ByGameIdOrderByScoreDesc(gameId))
                .thenReturn(top10);

        List<Score> expected = List.of();

        when(scoreMapper.toDto(top10))
                .thenReturn(expected);

        List<Score> result = scoreService.findScores(gameId, username);

        assertEquals(expected, result);
        assertEquals(10, top10.size());

        verify(scoreRepository)
                .findTop10ByGameIdOrderByScoreDesc(gameId);

        verify(scoreRepository, never())
                .findTopByGameIdAndUsernameOrderByScoreDesc(
                        anyLong(),
                        anyString()
                );

        verify(scoreMapper).toDto(top10);
    }

    @Test
    void shouldReturnTop10WhenUserHasNoScore() {
        Long gameId = 1L;
        String username = "unknown";

        List<ScoreDao> top10 = new ArrayList<>(createScores(10));

        when(scoreRepository.findTop10ByGameIdOrderByScoreDesc(gameId))
                .thenReturn(top10);

        when(scoreRepository.findTopByGameIdAndUsernameOrderByScoreDesc(
                gameId,
                username
        )).thenReturn(Optional.empty());

        List<Score> expected = List.of();

        when(scoreMapper.toDto(top10))
                .thenReturn(expected);

        List<Score> result = scoreService.findScores(gameId, username);

        assertEquals(expected, result);
        assertEquals(10, top10.size());

        verify(scoreRepository)
                .findTop10ByGameIdOrderByScoreDesc(gameId);

        verify(scoreRepository)
                .findTopByGameIdAndUsernameOrderByScoreDesc(
                        gameId,
                        username
                );

        verify(scoreMapper).toDto(top10);
    }

    private List<ScoreDao> createScores(int count) {
        List<ScoreDao> scores = new ArrayList<>();

        for (int i = 1; i <= count; i++) {
            scores.add(createScore(
                    "player" + i,
                    1000L - (i * 10L)
            ));
        }

        return scores;
    }

    private ScoreDao createScore(String username, Long score) {
        return ScoreDao.builder()
                .id("id" + username + score)
                .gameId(1L)
                .username(username)
                .score(score)
                .build();
    }

    @Test
    void shouldSaveScoreAndReturnGeneratedId() {
        Score input = Score.builder()
                .gameId(1L)
                .username("cicco94")
                .score(100L)
                .build();

        ScoreDao toSave = ScoreDao.builder()
                .gameId(1L)
                .username("cicco94")
                .score(100L)
                .build();

        ScoreDao saved = ScoreDao.builder()
                .id("generated-id")
                .gameId(1L)
                .username("cicco94")
                .score(100L)
                .build();

        when(scoreMapper.toDao(any(Score.class))).thenReturn(toSave);
        when(scoreRepository.save(toSave)).thenReturn(saved);

        String result = scoreService.save(input);

        assertEquals("generated-id", result);

        ArgumentCaptor<Score> captor = ArgumentCaptor.forClass(Score.class);
        verify(scoreMapper).toDao(captor.capture());
        Score mapped = captor.getValue();
        assertNotSame(input, mapped);
        assertEquals(input, mapped);

        verify(scoreRepository).save(toSave);
    }
}
