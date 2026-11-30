package com.academy.scoremanager.controller;

import com.academy.scoremanager.dto.Score;
import com.academy.scoremanager.service.ScoreService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequiredArgsConstructor
public class ScoreController {
    private final ScoreService scoreService;

    @GetMapping
    public List<Score> getScores(@RequestParam final Long gameId,
                                 @RequestParam final String username) {
        return scoreService.findScores(gameId, username);
    }
}
