package com.academy.scoremanager.config;

import com.academy.scoremanager.controller.StatusController;
import com.academy.scoremanager.warmer.DbWarmer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** The frontend calls GET /status from the browser to warm up the database: it needs CORS too. */
@WebMvcTest(value = StatusController.class,
        properties = "score-manager.cors.allowed-origins=https://nextnstream.web.app")
class StatusCorsTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private DbWarmer dbWarmer;

    @Test
    void shouldAllowStatusFromConfiguredOrigin() throws Exception {
        when(dbWarmer.warmDb()).thenReturn(true);

        mockMvc.perform(get("/status").header(HttpHeaders.ORIGIN, "https://nextnstream.web.app"))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "https://nextnstream.web.app"));
    }

    @Test
    void shouldRejectStatusFromUnknownOrigin() throws Exception {
        mockMvc.perform(options("/status")
                        .header(HttpHeaders.ORIGIN, "https://evil.example.com")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET"))
                .andExpect(status().isForbidden());
    }
}
