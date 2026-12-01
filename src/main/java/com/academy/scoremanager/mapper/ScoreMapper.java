package com.academy.scoremanager.mapper;

import com.academy.scoremanager.dao.ScoreDao;
import com.academy.scoremanager.dto.Score;
import org.mapstruct.Mapper;

import java.util.List;

/**
 * MapStruct mapper converting between MongoDB documents and API DTOs.
 */
@Mapper(componentModel = "spring")
public interface ScoreMapper {

    Score toDto(final ScoreDao score);

    List<Score> toDto(final List<ScoreDao> scores);

    ScoreDao toDao(final Score score);
}
