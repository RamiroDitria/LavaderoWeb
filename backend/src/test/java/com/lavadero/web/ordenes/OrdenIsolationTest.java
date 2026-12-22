package com.lavadero.web.ordenes;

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
import com.lavadero.web.servicios.Servicio;
import com.lavadero.web.servicios.ServicioRepository;
import com.lavadero.web.vehiculos.TipoVehiculo;
import jakarta.servlet.http.Cookie;
import java.math.BigDecimal;
import java.util.List;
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
 * Test de aislamiento obligatorio por PLAN.md: dos lavaderos, cada uno con su cliente, vehículo
 * y orden (mismo patente en ambos, a propósito), verifica que uno no ve nada del otro.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK)
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class OrdenIsolationTest {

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
    void unLavaderoNoVeOrdenesDeOtro() throws Exception {
        Long servicioA = crearLavaderoConUsuarioYServicio("Lavadero A", "usuarioA");
        Long servicioB = crearLavaderoConUsuarioYServicio("Lavadero B", "usuarioB");

        MockHttpSession sessionA = login("usuarioA");
        crearIngreso(sessionA, "AA111AA", servicioA);

        MockHttpSession sessionB = login("usuarioB");
        crearIngreso(sessionB, "AA111AA", servicioB);

        mockMvc.perform(get("/api/ordenes/tablero").session(sessionA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
        mockMvc.perform(get("/api/ordenes/contadores").session(sessionA))
                .andExpect(jsonPath("$.autosIngresadosHoy").value(1));

        mockMvc.perform(get("/api/ordenes/tablero").session(sessionB))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
        mockMvc.perform(get("/api/ordenes/contadores").session(sessionB))
                .andExpect(jsonPath("$.autosIngresadosHoy").value(1));
    }

    private Long crearLavaderoConUsuarioYServicio(String nombreLavadero, String username) {
        Lavadero lavadero = new Lavadero();
        lavadero.setNombre(nombreLavadero);
        lavadero = lavaderoRepository.save(lavadero);

        Usuario usuario = new Usuario();
        usuario.setLavaderoId(lavadero.getId());
        usuario.setUsername(username);
        usuario.setPasswordHash(passwordEncoder.encode("secreta123"));
        usuario.setNombre(username);
        usuario.setRol(RolUsuario.DUENO);
        usuario.setActivo(true);
        usuarioRepository.save(usuario);

        Servicio servicio = new Servicio();
        servicio.setLavaderoId(lavadero.getId());
        servicio.setNombre("Lavado express");
        servicio.getPrecios().put(TipoVehiculo.AUTO, new BigDecimal("1000"));
        servicio = servicioRepository.save(servicio);
        return servicio.getId();
    }

    private void crearIngreso(MockHttpSession session, String patente, Long servicioId) throws Exception {
        Cookie xsrf = obtenerCsrfCookie();
        mockMvc.perform(post("/api/ordenes")
                        .session(session)
                        .cookie(xsrf)
                        .header("X-XSRF-TOKEN", xsrf.getValue())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new NuevoIngresoRequest(
                                patente, TipoVehiculo.AUTO, "Juan", "Pérez", "11-2233-4455", null,
                                List.of(servicioId)))))
                .andExpect(status().isOk());
    }

    private MockHttpSession login(String username) throws Exception {
        Cookie xsrf = obtenerCsrfCookie();
        MvcResult loginResult = mockMvc.perform(post("/api/auth/login")
                        .cookie(xsrf)
                        .header("X-XSRF-TOKEN", xsrf.getValue())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest(username, "secreta123"))))
                .andExpect(status().isOk())
                .andReturn();
        return (MockHttpSession) loginResult.getRequest().getSession(false);
    }

    private Cookie obtenerCsrfCookie() throws Exception {
        return mockMvc.perform(get("/api/health")).andReturn().getResponse().getCookie("XSRF-TOKEN");
    }
}
