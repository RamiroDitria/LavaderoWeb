package com.lavadero.web.servicios;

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
import com.lavadero.web.vehiculos.TipoVehiculo;
import jakarta.servlet.http.Cookie;
import java.math.BigDecimal;
import java.util.Map;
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
class ServicioControllerTest {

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

    private Long lavaderoId;

    @BeforeEach
    void crearLavadero() {
        Lavadero lavadero = new Lavadero();
        lavadero.setNombre("Lavadero Test");
        lavadero = lavaderoRepository.save(lavadero);
        lavaderoId = lavadero.getId();

        crearUsuario("dueno", RolUsuario.DUENO);
        crearUsuario("empleado", RolUsuario.EMPLEADO);
    }

    @Test
    void empleadoPuedeListarPeroNoEscribir() throws Exception {
        MockHttpSession session = login("empleado");

        mockMvc.perform(get("/api/servicios").session(session))
                .andExpect(status().isOk());

        Cookie xsrf = obtenerCsrfCookie();
        mockMvc.perform(post("/api/servicios")
                        .session(session)
                        .cookie(xsrf)
                        .header("X-XSRF-TOKEN", xsrf.getValue())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new GuardarServicioRequest("Lavado express", Map.of(TipoVehiculo.AUTO, new BigDecimal("1000"))))))
                .andExpect(status().isForbidden());
    }

    @Test
    void duenoPuedeCrearEditarYDarDeBaja() throws Exception {
        MockHttpSession session = login("dueno");

        Cookie xsrf = obtenerCsrfCookie();
        MvcResult creado = mockMvc.perform(post("/api/servicios")
                        .session(session)
                        .cookie(xsrf)
                        .header("X-XSRF-TOKEN", xsrf.getValue())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new GuardarServicioRequest("Lavado express", Map.of(TipoVehiculo.AUTO, new BigDecimal("1000"))))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value("Lavado express"))
                .andReturn();
        Long servicioId = objectMapper.readTree(creado.getResponse().getContentAsString()).get("id").asLong();

        Cookie xsrf2 = obtenerCsrfCookie();
        mockMvc.perform(put("/api/servicios/" + servicioId)
                        .session(session)
                        .cookie(xsrf2)
                        .header("X-XSRF-TOKEN", xsrf2.getValue())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new GuardarServicioRequest("Lavado premium", Map.of(TipoVehiculo.AUTO, new BigDecimal("1500"))))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value("Lavado premium"));

        Cookie xsrf3 = obtenerCsrfCookie();
        mockMvc.perform(delete("/api/servicios/" + servicioId)
                        .session(session)
                        .cookie(xsrf3)
                        .header("X-XSRF-TOKEN", xsrf3.getValue()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.activo").value(false));
    }

    @Test
    void nombreDuplicadoDevuelve409() throws Exception {
        MockHttpSession session = login("dueno");
        crearServicioComoDueno(session, "Lavado express");

        Cookie xsrf = obtenerCsrfCookie();
        mockMvc.perform(post("/api/servicios")
                        .session(session)
                        .cookie(xsrf)
                        .header("X-XSRF-TOKEN", xsrf.getValue())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new GuardarServicioRequest("Lavado express", Map.of(TipoVehiculo.AUTO, new BigDecimal("1000"))))))
                .andExpect(status().isConflict());
    }

    @Test
    void precioNegativoDevuelve422() throws Exception {
        MockHttpSession session = login("dueno");

        Cookie xsrf = obtenerCsrfCookie();
        mockMvc.perform(post("/api/servicios")
                        .session(session)
                        .cookie(xsrf)
                        .header("X-XSRF-TOKEN", xsrf.getValue())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new GuardarServicioRequest("Lavado express", Map.of(TipoVehiculo.AUTO, new BigDecimal("-1"))))))
                .andExpect(status().isUnprocessableEntity());
    }

    private void crearServicioComoDueno(MockHttpSession session, String nombre) throws Exception {
        Cookie xsrf = obtenerCsrfCookie();
        mockMvc.perform(post("/api/servicios")
                        .session(session)
                        .cookie(xsrf)
                        .header("X-XSRF-TOKEN", xsrf.getValue())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new GuardarServicioRequest(nombre, Map.of(TipoVehiculo.AUTO, new BigDecimal("1000"))))))
                .andExpect(status().isOk());
    }

    private void crearUsuario(String username, RolUsuario rol) {
        Usuario usuario = new Usuario();
        usuario.setLavaderoId(lavaderoId);
        usuario.setUsername(username);
        usuario.setPasswordHash(passwordEncoder.encode("secreta123"));
        usuario.setNombre(username);
        usuario.setRol(rol);
        usuario.setActivo(true);
        usuarioRepository.save(usuario);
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
