package com.academy.scoremanager.controller;

import com.academy.scoremanager.annotation.RateLimit;
import com.academy.scoremanager.dto.Score;
import com.academy.scoremanager.service.ScoreService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping(("/scores"))
@RequiredArgsConstructor
public class ScoreController {
    private final ScoreService scoreService;

    @GetMapping
    @RateLimit(seconds = 10)
    public List<Score> getScores(@RequestParam final Long gameId,
                                 @RequestParam final String username) {
        return scoreService.findScores(gameId, username);
    }
}
