package com.lavadero.web.auth;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.lavadero.web.lavaderos.Lavadero;
import com.lavadero.web.lavaderos.LavaderoRepository;
import jakarta.servlet.http.Cookie;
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
class UsuarioControllerTest {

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
    private Long duenoId;
    private MockHttpSession sessionDueno;
    private MockHttpSession sessionEmpleado;

    @BeforeEach
    void setUp() throws Exception {
        Lavadero lavadero = new Lavadero();
        lavadero.setNombre("Lavadero Test");
        lavadero = lavaderoRepository.save(lavadero);
        lavaderoId = lavadero.getId();

        duenoId = crearUsuario("dueno", RolUsuario.DUENO);
        crearUsuario("empleado", RolUsuario.EMPLEADO);

        sessionDueno = login("dueno");
        sessionEmpleado = login("empleado");
    }

    @Test
    void altaCambioDeRolYBaja() throws Exception {
        MvcResult creado = postJson(sessionDueno, "/api/usuarios",
                        new CrearUsuarioRequest("nuevo", "secreta123", "Nuevo Usuario", RolUsuario.EMPLEADO))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("nuevo"))
                .andExpect(jsonPath("$.rol").value("EMPLEADO"))
                .andReturn();
        Long nuevoId = objectMapper.readTree(creado.getResponse().getContentAsString()).get("id").asLong();

        putJson(sessionDueno, "/api/usuarios/" + nuevoId + "/rol", new CambiarRolRequest(RolUsuario.ENCARGADO))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rol").value("ENCARGADO"));

        deleteAccion(sessionDueno, "/api/usuarios/" + nuevoId).andExpect(status().isOk());

        mockMvc.perform(get("/api/usuarios").session(sessionDueno))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.username=='nuevo')].activo").value(false));
    }

    @Test
    void noPuedeAutodesactivarse() throws Exception {
        deleteAccion(sessionDueno, "/api/usuarios/" + duenoId)
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void noPuedeDesactivarAlUltimoDuenoActivo() throws Exception {
        postJson(sessionDueno, "/api/usuarios",
                        new CrearUsuarioRequest("encargado2", "secreta123", "Encargado Dos", RolUsuario.ENCARGADO))
                .andExpect(status().isOk());
        MockHttpSession sessionEncargado2 = login("encargado2");

        deleteAccion(sessionEncargado2, "/api/usuarios/" + duenoId)
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void empleadoNoPuedeGestionarUsuarios() throws Exception {
        mockMvc.perform(get("/api/usuarios").session(sessionEmpleado))
                .andExpect(status().isForbidden());

        postJson(sessionEmpleado, "/api/usuarios",
                new CrearUsuarioRequest("otro", "secreta123", "Otro", RolUsuario.EMPLEADO))
                .andExpect(status().isForbidden());
    }

    private Long crearUsuario(String username, RolUsuario rol) {
        Usuario usuario = new Usuario();
        usuario.setLavaderoId(lavaderoId);
        usuario.setUsername(username);
        usuario.setPasswordHash(passwordEncoder.encode("secreta123"));
        usuario.setNombre(username);
        usuario.setRol(rol);
        usuario.setActivo(true);
        return usuarioRepository.save(usuario).getId();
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

    private ResultActions deleteAccion(MockHttpSession session, String url) throws Exception {
        Cookie xsrf = obtenerCsrfCookie();
        return mockMvc.perform(delete(url)
                .session(session)
                .cookie(xsrf)
                .header("X-XSRF-TOKEN", xsrf.getValue()));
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
