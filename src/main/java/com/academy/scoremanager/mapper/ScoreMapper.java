package com.academy.scoremanager.mapper;

import com.academy.scoremanager.dao.ScoreDao;
import com.academy.scoremanager.dto.Score;
import org.mapstruct.Mapper;

import java.util.List;

/**
 * MapStruct mapper converting MongoDB documents into API DTOs.
 */
@Mapper(componentModel = "spring")
public interface ScoreMapper {

    Score toDto(final ScoreDao score);

    List<Score> toDto(final List<ScoreDao> scores);
}
