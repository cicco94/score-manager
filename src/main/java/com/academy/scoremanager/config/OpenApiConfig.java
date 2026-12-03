package com.academy.scoremanager.config;

import io.swagger.v3.oas.models.ExternalDocumentation;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.tags.Tag;
import org.springdoc.core.customizers.ServerBaseUrlCustomizer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.net.URI;
import java.util.Locale;
import java.util.Set;

/**
 * Global OpenAPI (Swagger) metadata for the Score Manager API.
 *
 * <p>The generated specification is served by springdoc at {@code /v3/api-docs}
 * and rendered by Swagger UI at {@code /swagger-ui/index.html}. Swagger UI calls the API over HTTPS, except on localhost.</p>
 */
@Configuration
public class OpenApiConfig {

    private static final Set<String> LOCAL_HOSTS = Set.of("localhost", "127.0.0.1", "[::1]", "::1");

    @Bean
    public OpenAPI scoreManagerOpenApi(
            @Value("${score-manager.api.version:0.0.1-SNAPSHOT}") final String version) {
        return new OpenAPI()
                .info(new Info()
                        .title("Score Manager API")
                        .version(version)
                        .description("""
                                REST API that stores game scores and serves leaderboards, backed by MongoDB.

                                Clients submit scores with `POST /scores` and read leaderboards with `GET /scores`.

                                Given a game and a player, the API returns the **top 10 scores** for that game.
                                If the player is not in the top 10, their personal best is appended as an
                                extra (11th) entry so the client can always show "where am I".

                                **Rate limiting:** every endpoint annotated with `@RateLimit` accepts one
                                request per caller per time window (1 second for `GET /scores`, `POST /scores` and `GET /status`).
                                Extra requests receive `429 Too Many Requests`.
                                """)
                        .contact(new Contact()
                                .name("cicco94")
                                .url("https://github.com/cicco94/score-manager")))
                .externalDocs(new ExternalDocumentation()
                        .description("Project documentation (MkDocs)")
                        .url("https://github.com/cicco94/score-manager/tree/main/docs"))
                .addTagsItem(new Tag()
                        .name("Scores")
                        .description("Leaderboard queries and score submission"));
    }

    /**
     * Forces Swagger UI to call the API over HTTPS everywhere except on the local machine.
     *
     * <p>springdoc derives the server URL from the incoming request; behind a TLS-terminating proxy
     * the app sees {@code http}, so the scheme is rewritten to {@code https} while host and port
     * are kept. Requests to {@code localhost}, {@code 127.0.0.1} or {@code [::1]} keep plain
     * {@code http}, so local development works without certificates.</p>
     */
    @Bean
    public ServerBaseUrlCustomizer httpsServerBaseUrlCustomizer() {
        return (serverBaseUrl, request) -> {
            if (!serverBaseUrl.startsWith("http://") || isLocalhost(serverBaseUrl)) {
                return serverBaseUrl;
            }
            return "https://" + serverBaseUrl.substring("http://".length());
        };
    }

    private static boolean isLocalhost(final String url) {
        try {
            final String host = URI.create(url).getHost();
            return host != null && LOCAL_HOSTS.contains(host.toLowerCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return false;
        }
    }
}
