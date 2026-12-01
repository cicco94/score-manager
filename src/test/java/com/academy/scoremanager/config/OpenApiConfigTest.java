package com.academy.scoremanager.config;

import io.swagger.v3.oas.models.OpenAPI;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springdoc.core.customizers.ServerBaseUrlCustomizer;

import static org.assertj.core.api.Assertions.assertThat;

class OpenApiConfigTest {

    private final OpenApiConfig config = new OpenApiConfig();
    private final ServerBaseUrlCustomizer customizer = config.httpsServerBaseUrlCustomizer();

    @ParameterizedTest
    @CsvSource({
            "http://localhost:8080,            http://localhost:8080",
            "http://LOCALHOST:8080,            http://LOCALHOST:8080",
            "http://127.0.0.1:8080,            http://127.0.0.1:8080",
            "http://[::1]:8080,                http://[::1]:8080",
            "http://score-manager.example.com, https://score-manager.example.com",
            "http://10.0.0.5:8080,             https://10.0.0.5:8080",
            "https://score-manager.example.com, https://score-manager.example.com"
    })
    void shouldForceHttpsExceptOnLocalhost(final String input, final String expected) {
        assertThat(customizer.customize(input, null)).isEqualTo(expected);
    }

    @Test
    void shouldExposeApiMetadata() {
        OpenAPI openApi = config.scoreManagerOpenApi("1.2.3");

        assertThat(openApi.getInfo().getTitle()).isEqualTo("Score Manager API");
        assertThat(openApi.getInfo().getVersion()).isEqualTo("1.2.3");
        assertThat(openApi.getTags()).extracting("name").containsExactly("Scores");
        assertThat(openApi.getServers()).isNullOrEmpty();
    }
}
