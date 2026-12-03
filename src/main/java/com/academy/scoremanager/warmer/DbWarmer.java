package com.academy.scoremanager.warmer;

import com.academy.scoremanager.service.ScoreService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class DbWarmer {
    private final ScoreService scoreService;

    public boolean warmDb() {
        return scoreService.existsAny();
    }
}
