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
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** GET /status is called by the frontend and by Grafana, whatever Origin they send: it must never answer 403. */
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
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "*"));
    }

    @Test
    void shouldAllowStatusFromOriginNotInTheList() throws Exception {
        when(dbWarmer.warmDb()).thenReturn(true);

        mockMvc.perform(get("/status").header(HttpHeaders.ORIGIN, "https://grafana.example.com"))
                .andExpect(status().isOk())
                .andExpect(content().string("true"));
    }

    @Test
    void shouldRejectPreflightForOtherMethods() throws Exception {
        mockMvc.perform(options("/status")
                        .header(HttpHeaders.ORIGIN, "https://grafana.example.com")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "POST"))
                .andExpect(status().isForbidden());
    }
}
