package com.academy.scoremanager.logging;

import com.academy.scoremanager.controller.ScoreController;
import com.academy.scoremanager.service.ScoreService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Runs against the text format; the JSON one is covered by CloudLoggingFormatterTest. */
@WebMvcTest(ScoreController.class)
@ExtendWith(OutputCaptureExtension.class)
class HttpLoggingFilterTest {

    private static final String TRACE = "2261ab395568909c8e829cf8d8249586";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ScoreService scoreService;

    @Test
    void shouldLogCallerRequestAndResponseWithTheIncomingTraceId(CapturedOutput output) throws Exception {
        String[] traceIdInService = new String[1];
        when(scoreService.save(any())).thenAnswer(call -> {
            traceIdInService[0] = MDC.get("traceId");
            return "new-id";
        });

        mockMvc.perform(post("/scores").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"gameId\":1,\n\"username\":\"bob\",\"score\":5}")
                        .header("traceparent", "00-" + TRACE + "-36b1deada9e6dc01-01")
                        .header("User-Agent", "n8n").header("Referer", "https://nextnstream.web.app/")
                        .header("Authorization", "Bearer secret"))
                .andExpect(status().isOk())
                .andExpect(content().string("new-id"))
                .andExpect(header().string("X-Trace-Id", TRACE));

        assertThat(traceIdInService[0]).isEqualTo(TRACE);
        assertThat(MDC.get("traceId")).isNull();
        assertThat(output.getOut().lines().filter(line -> line.contains("POST /scores -> 200"))).singleElement().asString()
                .contains(TRACE, "ip=127.0.0.1", "userAgent=n8n", "referer=https://nextnstream.web.app/",
                        "request={\"gameId\":1, \"username\":\"bob\",\"score\":5}", "response=new-id")
                .doesNotContain("secret");
    }

    @Test
    void shouldReadTheCloudRunHeaderAndLogRejectedCalls(CapturedOutput output) throws Exception {
        mockMvc.perform(get("/scores").header("X-Cloud-Trace-Context", TRACE + "/123;o=1"))
                .andExpect(status().isBadRequest())
                .andExpect(header().string("X-Trace-Id", TRACE));

        assertThat(output).contains("GET /scores -> 400");
    }

    @Test
    void shouldCreateATraceIdWhenTheIncomingOneIsInvalid() throws Exception {
        String traceId = mockMvc.perform(get("/scores").header("traceparent", "bad\u0000value"))
                .andReturn().getResponse().getHeader("X-Trace-Id");

        assertThat(traceId).matches("[0-9a-f]{32}");
    }

    @Test
    void shouldLogUnhandledExceptionsAs500(CapturedOutput output) {
        when(scoreService.findScores(any(), any())).thenThrow(new IllegalStateException("database down"));

        assertThatThrownBy(() -> mockMvc.perform(get("/scores?gameId=7&username=eve")))
                .hasRootCauseMessage("database down");

        assertThat(output).contains("GET /scores?gameId=7&username=eve -> 500", "database down");
        assertThat(MDC.get("traceId")).isNull();
    }

    @Test
    void shouldTruncateLongBodies(CapturedOutput output) throws Exception {
        String longId = "x".repeat(5_000);
        when(scoreService.save(any())).thenReturn(longId);

        mockMvc.perform(post("/scores").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"gameId\":2,\"username\":\"al\",\"score\":1}"))
                .andExpect(content().string(longId));

        assertThat(output).contains("x".repeat(2_000) + "...(truncated)").doesNotContain("x".repeat(2_001));
    }
}
