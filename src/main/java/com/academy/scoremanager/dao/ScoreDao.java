package com.academy.scoremanager.dao;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

import java.time.Instant;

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
    private String id;

    @Field(name = "gameId")
    private Long gameId;

    @Field(name = "username")
    private String username;

    @Field(name = "score")
    private Long score;

    @CreatedDate
    private Instant written;
}
