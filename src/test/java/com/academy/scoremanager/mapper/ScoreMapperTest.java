package com.academy.scoremanager.mapper;

import com.academy.scoremanager.dao.ScoreDao;
import com.academy.scoremanager.dto.Score;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ScoreMapperTest {

    private final ScoreMapper scoreMapper = new ScoreMapperImpl();

    @Test
    void shouldMapDaoToDtoWithoutId() {
        ScoreDao dao = ScoreDao.builder()
                .id("id1")
                .gameId(1L)
                .username("cicco94")
                .score(100L)
                .build();

        Score dto = scoreMapper.toDto(dao);

        assertThat(dto).isEqualTo(new Score(1L, "cicco94", 100L));
    }

    @Test
    void shouldMapDtoToDaoWithoutId() {
        ScoreDao dao = scoreMapper.toDao(new Score(1L, "cicco94", 100L));

        assertThat(dao.getId()).isNull();
        assertThat(dao.getGameId()).isEqualTo(1L);
        assertThat(dao.getUsername()).isEqualTo("cicco94");
        assertThat(dao.getScore()).isEqualTo(100L);
    }

    @Test
    void shouldMapListsPreservingOrder() {
        List<ScoreDao> daos = List.of(
                ScoreDao.builder().id("a").gameId(1L).username("player1").score(300L).build(),
                ScoreDao.builder().id("b").gameId(1L).username("player2").score(200L).build());

        assertThat(scoreMapper.toDto(daos))
                .extracting(Score::getUsername)
                .containsExactly("player1", "player2");
    }

    @Test
    void shouldReturnNullForNullInput() {
        assertThat(scoreMapper.toDto((ScoreDao) null)).isNull();
        assertThat(scoreMapper.toDao((Score) null)).isNull();
    }
}
