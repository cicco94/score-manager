package com.academy.scoremanager.logging;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.LoggerContext;
import ch.qos.logback.classic.spi.LoggingEvent;
import org.junit.jupiter.api.Test;
import org.slf4j.event.KeyValuePair;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.test.json.JsonContent;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class CloudLoggingFormatterTest {

    private final Logger logger = new LoggerContext().getLogger("test");
    private final CloudLoggingFormatter formatter = new CloudLoggingFormatter(
            new MockEnvironment().withProperty("score-manager.gcp-project", "my-project"));

    private LoggingEvent event(Level level, Throwable error, Map<String, String> mdc) {
        var event = new LoggingEvent("caller", logger, level, "hello \"{}\"", error, new Object[]{"bob"});
        event.setMDCPropertyMap(mdc);
        return event;
    }

    @Test
    void shouldLinkTheLogToTheCloudRunRequest() {
        var event = event(Level.WARN, null, Map.of("traceId", "abc"));
        event.setKeyValuePairs(List.of(new KeyValuePair("http",
                Map.of("status", 429, "caller", Map.of("ip", "1.2.3.4")))));

        String line = formatter.format(event);

        assertThat(line).endsWith("\n").contains("\"logging.googleapis.com/trace\":\"projects/my-project/traces/abc\"",
                "\"status\":429");
        var json = assertThat(new JsonContent(line, null));
        json.extractingPath("$.severity").isEqualTo("WARNING");
        json.extractingPath("$.message").isEqualTo("hello \"bob\"");
        json.extractingPath("$.traceId").isEqualTo("abc");
        json.extractingPath("$.http.caller.ip").isEqualTo("1.2.3.4");
    }

    @Test
    void shouldKeepTheStackTraceOnOneLineAndOmitAMissingTrace() {
        String line = formatter.format(event(Level.ERROR, new IllegalStateException("boom"), Map.of()));

        assertThat(line.strip()).doesNotContain("\n").contains("IllegalStateException: boom", "\\n")
                .doesNotContain("trace\":", "traceId");
    }
}
