package com.academy.scoremanager.controller;

import com.academy.scoremanager.dto.Score;
import com.academy.scoremanager.service.ScoreService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(ScoreController.class)
class ScoreControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ScoreService scoreService;

    @Test
    void shouldReturnScores() throws Exception {
        // Given
        Long gameId = 1L;
        String username = "player4";

        List<Score> scores = List.of(
                Score.builder()
                        .gameId(gameId)
                        .username("player1")
                        .score(100L)
                        .build(),
                Score.builder()
                        .gameId(gameId)
                        .username("player2")
                        .score(90L)
                        .build(),
                Score.builder()
                        .gameId(gameId)
                        .username("player3")
                        .score(80L)
                        .build(),
                Score.builder()
                        .gameId(gameId)
                        .username(username)
                        .score(69L)
                        .build()
        );

        when(scoreService.findScores(gameId, username))
                .thenReturn(scores);

        // When & Then
        mockMvc.perform(get("/scores")
                        .param("gameId", gameId.toString())
                        .param("username", username)
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(4))
                .andExpect(jsonPath("$[0].gameId").value(1))
                .andExpect(jsonPath("$[0].username").value("player1"))
                .andExpect(jsonPath("$[0].score").value(100))
                .andExpect(jsonPath("$[1].gameId").value(1))
                .andExpect(jsonPath("$[1].username").value("player2"))
                .andExpect(jsonPath("$[1].score").value(90))
                .andExpect(jsonPath("$[2].gameId").value(1))
                .andExpect(jsonPath("$[2].username").value("player3"))
                .andExpect(jsonPath("$[2].score").value(80))
                .andExpect(jsonPath("$[3].gameId").value(1))
                .andExpect(jsonPath("$[3].username").value("player4"))
                .andExpect(jsonPath("$[3].score").value(69));

        verify(scoreService).findScores(gameId, username);
    }

    @Test
    void shouldReturnBadRequestWhenGameIdIsMissing() throws Exception {
        mockMvc.perform(get("/scores")
                        .param("username", "player4")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest());
    }

    @Test
    void shouldReturnBadRequestWhenUsernameIsMissing() throws Exception {
        mockMvc.perform(get("/scores")
                        .param("gameId", "1")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest());
    }

    @Test
    void shouldReturnBadRequestWhenGameIdIsNotANumber() throws Exception {
        mockMvc.perform(get("/scores")
                        .param("gameId", "invalid")
                        .param("username", "player4")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest());
    }

    @Test
    void shouldAllowRequestsFromDifferentCallers() throws Exception {
        mockMvc.perform(get("/scores")
                        .with(request -> {
                            request.setRemoteAddr("127.0.0.1");
                            return request;
                        })
                        .param("gameId", "1")
                        .param("username", "player1"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/scores")
                        .with(request -> {
                            request.setRemoteAddr("127.0.0.2");
                            return request;
                        })
                        .param("gameId", "1")
                        .param("username", "player2"))
                .andExpect(status().isOk());

        verify(scoreService, times(2))
                .findScores(anyLong(), anyString());
    }

    @Test
    void shouldSaveScoreAndReturnId() throws Exception {
        Score expected = Score.builder()
                .gameId(1L)
                .username("cicco94")
                .score(100L)
                .build();

        when(scoreService.save(expected)).thenReturn("generated-id");

        mockMvc.perform(post("/scores")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"gameId": 1, "username": "cicco94", "score": 100}
                                """))
                .andExpect(status().isOk())
                .andExpect(content().string("generated-id"));

        verify(scoreService).save(expected);
    }

    @Test
    void shouldReturnBadRequestWhenSavingWithoutGameId() throws Exception {
        assertSaveRejected("""
                {"username": "cicco94", "score": 100}
                """);
    }

    @Test
    void shouldReturnBadRequestWhenSavingWithoutUsername() throws Exception {
        assertSaveRejected("""
                {"gameId": 1, "score": 100}
                """);
    }

    @Test
    void shouldReturnBadRequestWhenSavingWithBlankUsername() throws Exception {
        assertSaveRejected("""
                {"gameId": 1, "username": "   ", "score": 100}
                """);
    }

    @Test
    void shouldReturnBadRequestWhenSavingWithoutScore() throws Exception {
        assertSaveRejected("""
                {"gameId": 1, "username": "cicco94"}
                """);
    }

    @Test
    void shouldReturnBadRequestWhenSavingWithNonNumericScore() throws Exception {
        assertSaveRejected("""
                {"gameId": 1, "username": "cicco94", "score": "abc"}
                """);
    }

    @Test
    void shouldReturnBadRequestWhenSavingMalformedJson() throws Exception {
        assertSaveRejected("{\"gameId\": 1,");
    }

    @Test
    void shouldReturnBadRequestWhenSavingWithoutBody() throws Exception {
        mockMvc.perform(post("/scores")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(scoreService);
    }

    private void assertSaveRejected(final String body) throws Exception {
        mockMvc.perform(post("/scores")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(scoreService);
    }
}
