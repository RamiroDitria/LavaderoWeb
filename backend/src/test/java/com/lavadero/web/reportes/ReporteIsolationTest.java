package com.lavadero.web.reportes;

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
import com.lavadero.web.ordenes.NuevoIngresoRequest;
import com.lavadero.web.servicios.Servicio;
import com.lavadero.web.servicios.ServicioRepository;
import com.lavadero.web.vehiculos.TipoVehiculo;
import jakarta.servlet.http.Cookie;
import java.math.BigDecimal;
import java.time.LocalDate;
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

/** Test de aislamiento obligatorio por PLAN.md: el reporte de un lavadero no ve datos de otro. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK)
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class ReporteIsolationTest {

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
    void elResumenDeUnLavaderoNoIncluyeOrdenesDeOtro() throws Exception {
        Long servicioA = crearLavadero("Lavadero A", "duenoA");
        Long servicioB = crearLavadero("Lavadero B", "duenoB");

        MockHttpSession sessionA = login("duenoA");
        MockHttpSession sessionB = login("duenoB");

        crearOrden(sessionA, "AA111AA", servicioA);
        crearOrden(sessionB, "BB222BB", servicioB);
        crearOrden(sessionB, "CC333CC", servicioB);

        String hoy = LocalDate.now().toString();
        mockMvc.perform(get("/api/reportes/resumen").session(sessionA).param("desde", hoy).param("hasta", hoy))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.vehiculosIngresados").value(1));

        mockMvc.perform(get("/api/reportes/resumen").session(sessionB).param("desde", hoy).param("hasta", hoy))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.vehiculosIngresados").value(2));
    }

    private Long crearLavadero(String nombreLavadero, String username) {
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
        return servicioRepository.save(servicio).getId();
    }

    private void crearOrden(MockHttpSession session, String patente, Long servicioId) throws Exception {
        Cookie xsrf = obtenerCsrfCookie();
        mockMvc.perform(post("/api/ordenes")
                        .session(session)
                        .cookie(xsrf)
                        .header("X-XSRF-TOKEN", xsrf.getValue())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new NuevoIngresoRequest(
                                patente, TipoVehiculo.AUTO, "Juan", "Pérez", "11-" + patente, null,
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
