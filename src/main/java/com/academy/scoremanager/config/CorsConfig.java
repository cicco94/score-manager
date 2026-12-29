package com.academy.scoremanager.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Lets browser frontends hosted on other domains (e.g. the NextNStream Angular apps) call the API.
 *
 * <p>Allowed origins come from {@code score-manager.cors.allowed-origins} (comma-separated). Patterns
 * such as {@code https://*.nextnstream.com} are accepted. On Cloud Run, override the list with the
 * {@code SCORE_MANAGER_CORS_ALLOWED_ORIGINS} environment variable. The list protects {@code /scores} only:
 * {@code GET /status} accepts any origin.</p>
 */
@Configuration
public class CorsConfig implements WebMvcConfigurer {

    private final String[] allowedOrigins;

    public CorsConfig(@Value("${score-manager.cors.allowed-origins}") final String[] allowedOrigins) {
        this.allowedOrigins = allowedOrigins;
    }

    @Override
    public void addCorsMappings(final CorsRegistry registry) {
        registry.addMapping("/scores/**")
                .allowedOriginPatterns(allowedOrigins)
                .allowedMethods("GET", "POST")
                .allowedHeaders("Content-Type")
                .maxAge(3600);
        // GET /status wakes up the database: the frontend calls it when it loads, Grafana every 10 minutes.
        // Any origin is accepted: with a list, Spring answers 403 to a GET whose Origin header is not in it,
        // and the endpoint is public, read-only and returns just true/false
        registry.addMapping("/status/**")
                .allowedOrigins("*")
                .allowedMethods("GET")
                .maxAge(3600);
    }
}
