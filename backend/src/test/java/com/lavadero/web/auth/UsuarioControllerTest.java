package com.lavadero.web.auth;

import static org.assertj.core.api.Assertions.assertThat;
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
    private Long empleadoId;
    private MockHttpSession sessionDueno;
    private MockHttpSession sessionEncargado;
    private MockHttpSession sessionEmpleado;

    @BeforeEach
    void setUp() throws Exception {
        Lavadero lavadero = new Lavadero();
        lavadero.setNombre("Lavadero Test");
        lavadero = lavaderoRepository.save(lavadero);
        lavaderoId = lavadero.getId();

        duenoId = crearUsuario("dueno", RolUsuario.DUENO);
        crearUsuario("encargado", RolUsuario.ENCARGADO);
        empleadoId = crearUsuario("empleado", RolUsuario.EMPLEADO);

        sessionDueno = login("dueno");
        sessionEncargado = login("encargado");
        sessionEmpleado = login("empleado");
    }

    // ---------- Alta ----------

    @Test
    void duenoCreaUsuarios() throws Exception {
        postJson(sessionDueno, "/api/usuarios",
                        new CrearUsuarioRequest("nuevo", "secreta123", "Nuevo Usuario", RolUsuario.EMPLEADO))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("nuevo"))
                .andExpect(jsonPath("$.rol").value("EMPLEADO"))
                .andExpect(jsonPath("$.activo").value(true));
    }

    @Test
    void soloElDuenoPuedeCrearUsuarios() throws Exception {
        for (MockHttpSession sesion : new MockHttpSession[]{sessionEncargado, sessionEmpleado}) {
            postJson(sesion, "/api/usuarios",
                            new CrearUsuarioRequest("otro", "secreta123", "Otro", RolUsuario.EMPLEADO))
                    .andExpect(status().isForbidden());
        }
    }

    @Test
    void usernameDuplicadoDevuelve409() throws Exception {
        postJson(sessionDueno, "/api/usuarios",
                        new CrearUsuarioRequest("empleado", "secreta123", "Repetido", RolUsuario.EMPLEADO))
                .andExpect(status().isConflict());
    }

    @Test
    void passwordCortaAlCrearDevuelve422() throws Exception {
        postJson(sessionDueno, "/api/usuarios",
                        new CrearUsuarioRequest("corto", "1234", "Corto", RolUsuario.EMPLEADO))
                .andExpect(status().isUnprocessableEntity());
    }

    // ---------- Edición ----------

    @Test
    void duenoEditaNombreYRol() throws Exception {
        putJson(sessionDueno, "/api/usuarios/" + empleadoId,
                        new EditarUsuarioRequest("Nombre Nuevo", RolUsuario.ENCARGADO, null))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value("Nombre Nuevo"))
                .andExpect(jsonPath("$.rol").value("ENCARGADO"));
    }

    @Test
    void editarPuedeReactivarUnUsuarioDadoDeBaja() throws Exception {
        deleteAccion(sessionDueno, "/api/usuarios/" + empleadoId).andExpect(status().isOk());

        putJson(sessionDueno, "/api/usuarios/" + empleadoId, new EditarUsuarioRequest(null, null, true))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.activo").value(true));
    }

    @Test
    void elDuenoNoPuedeCambiarseElRolASiMismo() throws Exception {
        putJson(sessionDueno, "/api/usuarios/" + duenoId, new EditarUsuarioRequest(null, RolUsuario.EMPLEADO, null))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void soloElDuenoPuedeEditar() throws Exception {
        putJson(sessionEncargado, "/api/usuarios/" + empleadoId, new EditarUsuarioRequest("Hackeado", null, null))
                .andExpect(status().isForbidden());
    }

    // ---------- Contraseña ----------

    @Test
    void duenoCambiaLaPasswordYElUsuarioEntraConLaNueva() throws Exception {
        putJson(sessionDueno, "/api/usuarios/" + empleadoId + "/password", new CambiarPasswordRequest("nuevaClave1"))
                .andExpect(status().isOk());

        // La vieja ya no sirve...
        Cookie xsrf = obtenerCsrfCookie();
        mockMvc.perform(post("/api/auth/login")
                        .cookie(xsrf).header("X-XSRF-TOKEN", xsrf.getValue())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest("empleado", "secreta123"))))
                .andExpect(status().isUnauthorized());

        // ...y la nueva sí
        Cookie xsrf2 = obtenerCsrfCookie();
        mockMvc.perform(post("/api/auth/login")
                        .cookie(xsrf2).header("X-XSRF-TOKEN", xsrf2.getValue())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest("empleado", "nuevaClave1"))))
                .andExpect(status().isOk());
    }

    @Test
    void laPasswordNuevaSeGuardaHasheada() throws Exception {
        putJson(sessionDueno, "/api/usuarios/" + empleadoId + "/password", new CambiarPasswordRequest("nuevaClave1"))
                .andExpect(status().isOk());

        String hash = usuarioRepository.findById(empleadoId).orElseThrow().getPasswordHash();
        assertThat(hash).doesNotContain("nuevaClave1").startsWith("$2");
        assertThat(passwordEncoder.matches("nuevaClave1", hash)).isTrue();
    }

    @Test
    void passwordCortaDevuelve422() throws Exception {
        putJson(sessionDueno, "/api/usuarios/" + empleadoId + "/password", new CambiarPasswordRequest("corta"))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void soloElDuenoPuedeCambiarPasswords() throws Exception {
        putJson(sessionEncargado, "/api/usuarios/" + empleadoId + "/password", new CambiarPasswordRequest("nuevaClave1"))
                .andExpect(status().isForbidden());
    }

    // ---------- Baja ----------

    @Test
    void duenoDaDeBaja() throws Exception {
        deleteAccion(sessionDueno, "/api/usuarios/" + empleadoId).andExpect(status().isOk());

        mockMvc.perform(get("/api/usuarios").session(sessionDueno))
                .andExpect(jsonPath("$[?(@.username=='empleado')].activo").value(false));
    }

    @Test
    void unUsuarioDadoDeBajaNoPuedeEntrar() throws Exception {
        deleteAccion(sessionDueno, "/api/usuarios/" + empleadoId).andExpect(status().isOk());

        Cookie xsrf = obtenerCsrfCookie();
        mockMvc.perform(post("/api/auth/login")
                        .cookie(xsrf).header("X-XSRF-TOKEN", xsrf.getValue())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest("empleado", "secreta123"))))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void noPuedeAutodesactivarse() throws Exception {
        deleteAccion(sessionDueno, "/api/usuarios/" + duenoId).andExpect(status().isUnprocessableEntity());
    }

    @Test
    void soloElDuenoPuedeDarDeBaja() throws Exception {
        deleteAccion(sessionEncargado, "/api/usuarios/" + empleadoId).andExpect(status().isForbidden());
    }

    // ---------- Listado ----------

    @Test
    void soloElDuenoVeLaListaDeUsuarios() throws Exception {
        mockMvc.perform(get("/api/usuarios").session(sessionDueno)).andExpect(status().isOk());
        mockMvc.perform(get("/api/usuarios").session(sessionEncargado)).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/usuarios").session(sessionEmpleado)).andExpect(status().isForbidden());
    }

    // ---------- Helpers ----------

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
