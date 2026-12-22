package com.lavadero.web.ordenes;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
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
import org.junit.jupiter.api.BeforeEach;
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

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK)
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class OrdenControllerTest {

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

    private Long servicioId;
    private MockHttpSession session;

    @BeforeEach
    void setUp() throws Exception {
        Lavadero lavadero = new Lavadero();
        lavadero.setNombre("Lavadero Test");
        lavadero = lavaderoRepository.save(lavadero);

        Usuario usuario = new Usuario();
        usuario.setLavaderoId(lavadero.getId());
        usuario.setUsername("empleado");
        usuario.setPasswordHash(passwordEncoder.encode("secreta123"));
        usuario.setNombre("Empleado Test");
        usuario.setRol(RolUsuario.EMPLEADO);
        usuario.setActivo(true);
        usuarioRepository.save(usuario);

        Servicio servicio = new Servicio();
        servicio.setLavaderoId(lavadero.getId());
        servicio.setNombre("Lavado express");
        servicio.getPrecios().put(TipoVehiculo.AUTO, new BigDecimal("1000"));
        servicio = servicioRepository.save(servicio);
        servicioId = servicio.getId();

        session = login("empleado");
    }

    @Test
    void cicloCompletoDeUnaOrden() throws Exception {
        Cookie xsrf = obtenerCsrfCookie();
        MvcResult creado = mockMvc.perform(post("/api/ordenes")
                        .session(session)
                        .cookie(xsrf)
                        .header("X-XSRF-TOKEN", xsrf.getValue())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new NuevoIngresoRequest(
                                "AB123CD", TipoVehiculo.AUTO, "Juan", "Pérez", "11-2233-4455", null,
                                List.of(servicioId)))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("EN_ESPERA"))
                .andExpect(jsonPath("$.patente").value("AB123CD"))
                .andExpect(jsonPath("$.total").value(1000))
                .andReturn();
        Long ordenId = objectMapper.readTree(creado.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(get("/api/ordenes/tablero").session(session))
                .andExpect(jsonPath("$.length()").value(1));
        mockMvc.perform(get("/api/ordenes/contadores").session(session))
                .andExpect(jsonPath("$.autosIngresadosHoy").value(1))
                .andExpect(jsonPath("$.serviciosRealizadosHoy").value(0));

        postAccion(session, "/api/ordenes/" + ordenId + "/iniciar", null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("LAVANDO"));

        postAccion(session, "/api/ordenes/" + ordenId + "/finalizar", null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("LISTO"));

        postAccion(session, "/api/ordenes/" + ordenId + "/cobrar", new CobrarRequest(MedioPago.EFECTIVO))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("COBRADO_RETIRADO"));

        mockMvc.perform(get("/api/ordenes/tablero").session(session))
                .andExpect(jsonPath("$.length()").value(0));
        mockMvc.perform(get("/api/ordenes/contadores").session(session))
                .andExpect(jsonPath("$.serviciosRealizadosHoy").value(1));
    }

    @Test
    void ingresoSinServiciosDevuelve422() throws Exception {
        Cookie xsrf = obtenerCsrfCookie();
        mockMvc.perform(post("/api/ordenes")
                        .session(session)
                        .cookie(xsrf)
                        .header("X-XSRF-TOKEN", xsrf.getValue())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new NuevoIngresoRequest(
                                "AB123CD", TipoVehiculo.AUTO, "Juan", "Pérez", "11-2233-4455", null, List.of()))))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void transicionInvalidaDevuelve409() throws Exception {
        Cookie xsrf = obtenerCsrfCookie();
        MvcResult creado = mockMvc.perform(post("/api/ordenes")
                        .session(session)
                        .cookie(xsrf)
                        .header("X-XSRF-TOKEN", xsrf.getValue())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new NuevoIngresoRequest(
                                "AB123CD", TipoVehiculo.AUTO, "Juan", "Pérez", "11-2233-4455", null,
                                List.of(servicioId)))))
                .andExpect(status().isOk())
                .andReturn();
        Long ordenId = objectMapper.readTree(creado.getResponse().getContentAsString()).get("id").asLong();

        postAccion(session, "/api/ordenes/" + ordenId + "/finalizar", null)
                .andExpect(status().isConflict());
    }

    @Test
    void cobrarSinMedioDePagoDevuelve422() throws Exception {
        Cookie xsrf = obtenerCsrfCookie();
        MvcResult creado = mockMvc.perform(post("/api/ordenes")
                        .session(session)
                        .cookie(xsrf)
                        .header("X-XSRF-TOKEN", xsrf.getValue())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new NuevoIngresoRequest(
                                "AB123CD", TipoVehiculo.AUTO, "Juan", "Pérez", "11-2233-4455", null,
                                List.of(servicioId)))))
                .andExpect(status().isOk())
                .andReturn();
        Long ordenId = objectMapper.readTree(creado.getResponse().getContentAsString()).get("id").asLong();

        postAccion(session, "/api/ordenes/" + ordenId + "/iniciar", null).andExpect(status().isOk());
        postAccion(session, "/api/ordenes/" + ordenId + "/finalizar", null).andExpect(status().isOk());
        postAccion(session, "/api/ordenes/" + ordenId + "/cobrar", new CobrarRequest(null))
                .andExpect(status().isUnprocessableEntity());
    }

    private org.springframework.test.web.servlet.ResultActions postAccion(MockHttpSession session, String url, Object body) throws Exception {
        Cookie xsrf = obtenerCsrfCookie();
        var request = post(url)
                .session(session)
                .cookie(xsrf)
                .header("X-XSRF-TOKEN", xsrf.getValue())
                .contentType(MediaType.APPLICATION_JSON);
        return mockMvc.perform(body == null ? request.content("{}") : request.content(objectMapper.writeValueAsString(body)));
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
