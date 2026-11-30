package com.academy.scoremanager.dto;

import lombok.Builder;

@Builder
public record Score(Long gameId, String username, Long score) { }
