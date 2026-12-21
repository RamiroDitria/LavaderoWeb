package com.lavadero.web.servicios;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.lavadero.web.auth.LoginRequest;
import com.lavadero.web.auth.RolUsuario;
import com.lavadero.web.auth.Usuario;
import com.lavadero.web.auth.UsuarioRepository;
import com.lavadero.web.lavaderos.Lavadero;
import com.lavadero.web.lavaderos.LavaderoRepository;
import com.lavadero.web.vehiculos.TipoVehiculo;
import jakarta.servlet.http.Cookie;
import java.math.BigDecimal;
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
 * Test de aislamiento obligatorio por PLAN.md: dos lavaderos, cada uno con un servicio del mismo
 * nombre (prueba que la unicidad es por lavadero, no global), verifica que uno no ve el del otro.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK)
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class ServicioIsolationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private LavaderoRepository lavaderoRepository;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private ServicioRepository servicioRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void unLavaderoNoVeServiciosDeOtro() throws Exception {
        Lavadero lavaderoA = crearLavadero("Lavadero A");
        Lavadero lavaderoB = crearLavadero("Lavadero B");
        crearUsuario(lavaderoA, "duenoA", RolUsuario.DUENO);
        crearUsuario(lavaderoB, "duenoB", RolUsuario.DUENO);
        crearServicio(lavaderoA, "Lavado express");
        crearServicio(lavaderoB, "Lavado express");

        Cookie xsrf = obtenerCsrfCookie();
        MvcResult loginResult = mockMvc.perform(post("/api/auth/login")
                        .cookie(xsrf)
                        .header("X-XSRF-TOKEN", xsrf.getValue())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest("duenoA", "secreta123"))))
                .andExpect(status().isOk())
                .andReturn();
        MockHttpSession session = (MockHttpSession) loginResult.getRequest().getSession(false);

        mockMvc.perform(get("/api/servicios").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].nombre").value("Lavado express"));

        assertThat(servicioRepository.findByLavaderoIdOrderByIdAsc(lavaderoA.getId()))
                .extracting(Servicio::getNombre)
                .containsExactly("Lavado express");
        assertThat(servicioRepository.findByLavaderoIdOrderByIdAsc(lavaderoB.getId()))
                .extracting(Servicio::getNombre)
                .containsExactly("Lavado express");
    }

    private Lavadero crearLavadero(String nombre) {
        Lavadero lavadero = new Lavadero();
        lavadero.setNombre(nombre);
        return lavaderoRepository.save(lavadero);
    }

    private void crearUsuario(Lavadero lavadero, String username, RolUsuario rol) {
        Usuario usuario = new Usuario();
        usuario.setLavaderoId(lavadero.getId());
        usuario.setUsername(username);
        usuario.setPasswordHash(passwordEncoder.encode("secreta123"));
        usuario.setNombre(username);
        usuario.setRol(rol);
        usuario.setActivo(true);
        usuarioRepository.save(usuario);
    }

    private void crearServicio(Lavadero lavadero, String nombre) {
        Servicio servicio = new Servicio();
        servicio.setLavaderoId(lavadero.getId());
        servicio.setNombre(nombre);
        servicio.getPrecios().put(TipoVehiculo.AUTO, new BigDecimal("1000.00"));
        servicioRepository.save(servicio);
    }

    private Cookie obtenerCsrfCookie() throws Exception {
        return mockMvc.perform(get("/api/health")).andReturn().getResponse().getCookie("XSRF-TOKEN");
    }
}
