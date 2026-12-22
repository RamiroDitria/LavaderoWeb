package com.lavadero.web.ordenes;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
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
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK)
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class SugerenciaOrdenControllerTest {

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
    private MockHttpSession sessionEmpleado;
    private MockHttpSession sessionEncargado;

    @BeforeEach
    void setUp() throws Exception {
        Lavadero lavadero = new Lavadero();
        lavadero.setNombre("Lavadero Test");
        lavadero = lavaderoRepository.save(lavadero);

        crearUsuario(lavadero.getId(), "empleado", RolUsuario.EMPLEADO);
        crearUsuario(lavadero.getId(), "encargado", RolUsuario.ENCARGADO);

        Servicio servicio = new Servicio();
        servicio.setLavaderoId(lavadero.getId());
        servicio.setNombre("Lavado express");
        servicio.getPrecios().put(TipoVehiculo.AUTO, new BigDecimal("1000"));
        servicio = servicioRepository.save(servicio);
        servicioId = servicio.getId();

        sessionEmpleado = login("empleado");
        sessionEncargado = login("encargado");
    }

    private Long crearOrden(MockHttpSession session, String patente) throws Exception {
        MvcResult creado = postJson(session, "/api/ordenes", new NuevoIngresoRequest(
                        patente, TipoVehiculo.AUTO, "Juan", "Pérez", "11-2233-4455", null, List.of(servicioId)))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(creado.getResponse().getContentAsString()).get("id").asLong();
    }

    @Test
    void empleadoSugiereYEncargadoAplicaModificacion() throws Exception {
        Long ordenId = crearOrden(sessionEncargado, "AB123CD");

        postJson(sessionEmpleado, "/api/ordenes/" + ordenId + "/sugerencias",
                new SugerirRequest(TipoSugerencia.MODIFICACION, "Agregar encerado"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accion").value("Modificar"));

        mockMvc.perform(get("/api/ordenes/sugerencias/pendientes").session(sessionEncargado))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        putJson(sessionEncargado, "/api/ordenes/" + ordenId + "/servicios", new ServiciosRequest(List.of(servicioId)))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/ordenes/sugerencias/pendientes").session(sessionEncargado))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void encargadoDescartaSugerencia() throws Exception {
        Long ordenId = crearOrden(sessionEncargado, "AB123CD");
        MvcResult creada = postJson(sessionEmpleado, "/api/ordenes/" + ordenId + "/sugerencias",
                        new SugerirRequest(TipoSugerencia.ELIMINACION, "Cliente se arrepintió"))
                .andExpect(status().isOk())
                .andReturn();
        Long sugerenciaId = objectMapper.readTree(creada.getResponse().getContentAsString()).get("id").asLong();

        postAccion(sessionEncargado, "/api/ordenes/sugerencias/" + sugerenciaId + "/descartar")
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/ordenes/sugerencias/pendientes").session(sessionEncargado))
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void sugerenciaRepetidaDevuelve409() throws Exception {
        Long ordenId = crearOrden(sessionEncargado, "AB123CD");
        postJson(sessionEmpleado, "/api/ordenes/" + ordenId + "/sugerencias",
                new SugerirRequest(TipoSugerencia.MODIFICACION, "Agregar encerado"))
                .andExpect(status().isOk());

        postJson(sessionEmpleado, "/api/ordenes/" + ordenId + "/sugerencias",
                new SugerirRequest(TipoSugerencia.MODIFICACION, "Otra más"))
                .andExpect(status().isConflict());
    }

    @Test
    void empleadoNoPuedeModificarNiEliminarDirecto() throws Exception {
        Long ordenId = crearOrden(sessionEncargado, "AB123CD");

        putJson(sessionEmpleado, "/api/ordenes/" + ordenId + "/servicios", new ServiciosRequest(List.of(servicioId)))
                .andExpect(status().isForbidden());

        Cookie xsrf = obtenerCsrfCookie();
        mockMvc.perform(delete("/api/ordenes/" + ordenId)
                        .session(sessionEmpleado)
                        .cookie(xsrf)
                        .header("X-XSRF-TOKEN", xsrf.getValue()))
                .andExpect(status().isForbidden());
    }

    @Test
    void encargadoEliminaOrden() throws Exception {
        Long ordenId = crearOrden(sessionEncargado, "AB123CD");

        Cookie xsrf = obtenerCsrfCookie();
        mockMvc.perform(delete("/api/ordenes/" + ordenId)
                        .session(sessionEncargado)
                        .cookie(xsrf)
                        .header("X-XSRF-TOKEN", xsrf.getValue()))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/ordenes/tablero").session(sessionEncargado))
                .andExpect(jsonPath("$.length()").value(0));
    }

    private void crearUsuario(Long lavaderoId, String username, RolUsuario rol) {
        Usuario usuario = new Usuario();
        usuario.setLavaderoId(lavaderoId);
        usuario.setUsername(username);
        usuario.setPasswordHash(passwordEncoder.encode("secreta123"));
        usuario.setNombre(username);
        usuario.setRol(rol);
        usuario.setActivo(true);
        usuarioRepository.save(usuario);
    }

    private ResultActions postJson(MockHttpSession session, String url, Object body) throws Exception {
        Cookie xsrf = obtenerCsrfCookie();
        return mockMvc.perform(post(url)
                .session(session)
                .cookie(xsrf)
                .header("X-XSRF-TOKEN", xsrf.getValue())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body)));
    }

    private ResultActions putJson(MockHttpSession session, String url, Object body) throws Exception {
        Cookie xsrf = obtenerCsrfCookie();
        return mockMvc.perform(put(url)
                .session(session)
                .cookie(xsrf)
                .header("X-XSRF-TOKEN", xsrf.getValue())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body)));
    }

    private ResultActions postAccion(MockHttpSession session, String url) throws Exception {
        Cookie xsrf = obtenerCsrfCookie();
        return mockMvc.perform(post(url)
                .session(session)
                .cookie(xsrf)
                .header("X-XSRF-TOKEN", xsrf.getValue())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}"));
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
