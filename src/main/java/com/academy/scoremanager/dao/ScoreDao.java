package com.academy.scoremanager.dao;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

/**
 * MongoDB document stored in the {@code scores} collection.
 */
@Document("scores")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ScoreDao {
    @Id
    String id;

    @Field(name = "gameId")
    Long gameId;

    @Field(name = "username")
    String username;

    @Field(name = "score")
    Long score;
}
