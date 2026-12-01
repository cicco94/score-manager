package com.academy.scoremanager.config;

import io.swagger.v3.oas.models.ExternalDocumentation;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.tags.Tag;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Global OpenAPI (Swagger) metadata for the Score Manager API.
 *
 * <p>The generated specification is served by springdoc at {@code /v3/api-docs}
 * and rendered by Swagger UI at {@code /swagger-ui/index.html}.</p>
 */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI scoreManagerOpenApi(
            @Value("${score-manager.api.version:0.0.1-SNAPSHOT}") final String version) {
        return new OpenAPI()
                .info(new Info()
                        .title("Score Manager API")
                        .version(version)
                        .description("""
                                REST API that serves game leaderboards backed by MongoDB.

                                Given a game and a player, the API returns the **top 10 scores** for that game.
                                If the player is not in the top 10, their personal best is appended as an
                                extra (11th) entry so the client can always show "where am I".

                                **Rate limiting:** every endpoint annotated with `@RateLimit` accepts one
                                request per caller per time window (10 seconds for `GET /scores`).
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
                        .description("Leaderboard queries"));
    }
}
