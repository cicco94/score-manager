package com.academy.scoremanager.repository;

import com.academy.scoremanager.dao.ScoreDao;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

/**
 * Spring Data MongoDB repository for the {@code scores} collection.
 */
public interface ScoreRepository extends MongoRepository<ScoreDao, String> {

    List<ScoreDao> findTop10ByGameIdOrderByScoreDesc(Long gameId);

    Optional<ScoreDao> findTopByGameIdAndUsernameOrderByScoreDesc(Long gameId, String username);
}
