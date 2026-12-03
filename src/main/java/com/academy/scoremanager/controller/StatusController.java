package com.academy.scoremanager.controller;

import com.academy.scoremanager.annotation.RateLimit;
import com.academy.scoremanager.warmer.DbWarmer;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Database warm-up: the NextNStream frontend calls it when it loads, so that Cloud Run and the database
 * are awake before the first real request.
 */
@RestController
@RequestMapping("/status")
@RequiredArgsConstructor
@Tag(name = "Status", description = "Database warm-up")
public class StatusController {
    private final DbWarmer dbWarmer;

    @GetMapping(produces = MediaType.APPLICATION_JSON_VALUE)
    @RateLimit(seconds = 1)
    @Operation(
            summary = "Wake up the database",
            description = """
                    Runs a tiny query on the `scores` collection so that the service and the database are awake
                    before the first real request. The NextNStream frontend calls it when it starts and when the
                    Score Manager page opens.

                    Returns `true` if at least one score is stored, `false` if the collection is empty.

                    Rate limited: **1 request per second per caller**.
                    """)
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "The database answered",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(type = "boolean", example = "true"))),
            @ApiResponse(responseCode = "429",
                    description = "Too many requests: the caller already called this endpoint in the last second",
                    content = @Content)
    })
    public boolean dbAlive() {
        return dbWarmer.warmDb();
    }
}
