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
 * La cookie de sesión la marca el contenedor a partir de COOKIE_SECURE, pero la XSRF-TOKEN la
 * escribe {@link SecurityConfig} y quedó sin el flag `Secure` hasta el 26/12/2026 (se vio en la
 * respuesta del backend ya desplegado). Esto verifica que la misma perilla alcance a las dos.
 *
 * <p>El caso contrario (COOKIE_SECURE=false, que es el de desarrollo) está en
 * {@link CookieSinSecureTest}: hacen falta dos clases porque cada una necesita su propio contexto.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK, properties = "COOKIE_SECURE=true")
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CookieSeguraTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void laCookieXsrfSaleConSecure() throws Exception {
        Cookie xsrf = mockMvc.perform(get("/api/health"))
                .andReturn().getResponse().getCookie("XSRF-TOKEN");

        assertThat(xsrf).isNotNull();
        assertThat(xsrf.getSecure()).isTrue();
    }
}
