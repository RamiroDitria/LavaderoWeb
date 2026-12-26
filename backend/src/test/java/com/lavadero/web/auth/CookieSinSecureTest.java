package com.lavadero.web.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

/**
 * El otro lado de {@link CookieSeguraTest}: con HTTP plano la cookie tiene que viajar igual, o no
 * se puede ni entrar en desarrollo.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK, properties = "COOKIE_SECURE=false")
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CookieSinSecureTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void laCookieXsrfSaleSinSecure() throws Exception {
        Cookie xsrf = mockMvc.perform(get("/api/health"))
                .andReturn().getResponse().getCookie("XSRF-TOKEN");

        assertThat(xsrf).isNotNull();
        assertThat(xsrf.getSecure()).isFalse();
    }
}
