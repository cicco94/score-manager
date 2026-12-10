package com.academy.scoremanager.repository;

import com.academy.scoremanager.dao.ScoreDao;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;

import java.util.List;
import java.util.Optional;

/**
 * Spring Data MongoDB repository for the {@code scores} collection.
 */
public interface ScoreRepository extends MongoRepository<ScoreDao, String> {

    @Query(value = "{}", exists = true)
    boolean existsAny();

    boolean existsByGameIdAndUsernameAndScore(Long gameId, String username, Long score);

    List<ScoreDao> findTop10ByGameIdOrderByScoreDesc(Long gameId);

    Optional<ScoreDao> findTopByGameIdAndUsernameOrderByScoreDesc(Long gameId, String username);
}
