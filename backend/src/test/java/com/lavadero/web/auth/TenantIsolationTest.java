package com.lavadero.web.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.lavadero.web.lavaderos.Lavadero;
import com.lavadero.web.lavaderos.LavaderoRepository;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

/**
 * Test de aislamiento obligatorio por PLAN.md: dos lavaderos, cada uno con su usuario,
 * verifica que las consultas de uno no traen nada del otro.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK)
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class TenantIsolationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private LavaderoRepository lavaderoRepository;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void unUsuarioNoVeDatosDeOtroLavadero() throws Exception {
        Lavadero lavaderoA = crearLavadero("Lavadero A");
        Lavadero lavaderoB = crearLavadero("Lavadero B");
        crearUsuario(lavaderoA, "usuarioA");
        crearUsuario(lavaderoB, "usuarioB");

        Cookie xsrf = obtenerCsrfCookie();
        MvcResult loginResult = mockMvc.perform(post("/api/auth/login")
                        .cookie(xsrf)
                        .header("X-XSRF-TOKEN", xsrf.getValue())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest("usuarioA", "secreta123"))))
                .andExpect(status().isOk())
                .andReturn();
        MockHttpSession session = (MockHttpSession) loginResult.getRequest().getSession(false);

        mockMvc.perform(get("/api/auth/me").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("usuarioA"))
                .andExpect(jsonPath("$.lavaderoNombre").value("Lavadero A"));

        assertThat(usuarioRepository.findByLavaderoId(lavaderoA.getId()))
                .extracting(Usuario::getUsername)
                .containsExactly("usuarioA");
        assertThat(usuarioRepository.findByLavaderoId(lavaderoB.getId()))
                .extracting(Usuario::getUsername)
                .containsExactly("usuarioB");
    }

    private Lavadero crearLavadero(String nombre) {
        Lavadero lavadero = new Lavadero();
        lavadero.setNombre(nombre);
        return lavaderoRepository.save(lavadero);
    }

    private void crearUsuario(Lavadero lavadero, String username) {
        Usuario usuario = new Usuario();
        usuario.setLavaderoId(lavadero.getId());
        usuario.setUsername(username);
        usuario.setPasswordHash(passwordEncoder.encode("secreta123"));
        usuario.setNombre(username);
        usuario.setRol(RolUsuario.DUENO);
        usuario.setActivo(true);
        usuarioRepository.save(usuario);
    }

    private Cookie obtenerCsrfCookie() throws Exception {
        return mockMvc.perform(get("/api/health")).andReturn().getResponse().getCookie("XSRF-TOKEN");
    }
}
