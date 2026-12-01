package com.academy.scoremanager.repository;

import com.academy.scoremanager.dao.ScoreDao;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.MongoDBContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Testcontainers
class ScoreRepositoryTest {

    @Container
    static final MongoDBContainer mongoDBContainer =
            new MongoDBContainer("mongo:8.3.17");

    @DynamicPropertySource
    static void configureMongo(DynamicPropertyRegistry registry) {
        registry.add(
                "spring.mongodb.uri",
                mongoDBContainer::getReplicaSetUrl
        );
    }

    @Autowired
    private ScoreRepository scoreRepository;

    @BeforeEach
    void setUp() {
        scoreRepository.deleteAll();
    }

    @Test
    void shouldFindTop10ScoresOrderedByScoreDescending() {
        scoreRepository.save(createScore(1L, "player1", 100L));
        scoreRepository.save(createScore(1L, "player2", 500L));
        scoreRepository.save(createScore(1L, "player3", 300L));
        scoreRepository.save(createScore(1L, "player4", 900L));

        var result = scoreRepository.findTop10ByGameIdOrderByScoreDesc(1L);

        assertThat(result)
                .hasSize(4)
                .extracting(ScoreDao::getScore)
                .containsExactly(900L, 500L, 300L, 100L);
    }

    @Test
    void shouldFindHighestScoreForUserAndGame() {
        scoreRepository.save(createScore(1L, "player1", 100L));
        scoreRepository.save(createScore(1L, "player1", 500L));
        scoreRepository.save(createScore(1L, "player2", 900L));

        var result = scoreRepository
                .findTopByGameIdAndUsernameOrderByScoreDesc(1L, "player1");

        assertThat(result).isPresent();
        assertThat(result.get().getScore()).isEqualTo(500L);
    }

    @Test
    void shouldNotFindScoreForDifferentGame() {
        scoreRepository.save(createScore(1L, "player1", 500L));

        var result = scoreRepository
                .findTopByGameIdAndUsernameOrderByScoreDesc(2L, "player1");

        assertThat(result).isEmpty();
    }

    @Test
    void shouldOnlyReturnScoresForRequestedGame() {
        scoreRepository.save(createScore(1L, "player1", 100L));
        scoreRepository.save(createScore(1L, "player2", 200L));
        scoreRepository.save(createScore(2L, "player3", 900L));

        var result = scoreRepository.findTop10ByGameIdOrderByScoreDesc(1L);

        assertThat(result)
                .hasSize(2)
                .allMatch(score -> score.getGameId().equals(1L));
    }

    private ScoreDao createScore(
            Long gameId,
            String username,
            Long score
    ) {
        return ScoreDao.builder()
                .id("id" + gameId + username + score)
                .gameId(gameId)
                .username(username)
                .score(score)
                .build();
    }

    @Test
    void shouldGenerateIdWhenSavingNewScore() {
        ScoreDao saved = scoreRepository.save(ScoreDao.builder()
                .gameId(1L)
                .username("player1")
                .score(100L)
                .build());

        assertThat(saved.getId()).isNotBlank();
        assertThat(scoreRepository.findById(saved.getId()))
                .get()
                .extracting(ScoreDao::getUsername, ScoreDao::getScore)
                .containsExactly("player1", 100L);
    }

    @Test
    void shouldKeepPreviousScoresWhenSavingAgainForSamePlayer() {
        scoreRepository.save(ScoreDao.builder().gameId(1L).username("player1").score(100L).build());
        scoreRepository.save(ScoreDao.builder().gameId(1L).username("player1").score(300L).build());

        assertThat(scoreRepository.findTop10ByGameIdOrderByScoreDesc(1L))
                .extracting(ScoreDao::getScore)
                .containsExactly(300L, 100L);
    }
}
