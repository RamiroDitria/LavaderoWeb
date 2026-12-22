package com.lavadero.web.reportes;

import static org.assertj.core.api.Assertions.assertThat;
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
import com.lavadero.web.ordenes.CobrarRequest;
import com.lavadero.web.ordenes.MedioPago;
import com.lavadero.web.ordenes.NuevoIngresoRequest;
import com.lavadero.web.servicios.Servicio;
import com.lavadero.web.servicios.ServicioRepository;
import com.lavadero.web.vehiculos.TipoVehiculo;
import jakarta.servlet.http.Cookie;
import java.math.BigDecimal;
import java.time.LocalDate;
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
class ReporteControllerTest {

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
    private MockHttpSession sessionDueno;
    private MockHttpSession sessionEmpleado;
    private String hoy;

    @BeforeEach
    void setUp() throws Exception {
        Lavadero lavadero = new Lavadero();
        lavadero.setNombre("Lavadero Test");
        lavadero = lavaderoRepository.save(lavadero);

        crearUsuario(lavadero.getId(), "dueno", RolUsuario.DUENO);
        crearUsuario(lavadero.getId(), "empleado", RolUsuario.EMPLEADO);

        Servicio servicio = new Servicio();
        servicio.setLavaderoId(lavadero.getId());
        servicio.setNombre("Lavado express");
        servicio.getPrecios().put(TipoVehiculo.AUTO, new BigDecimal("1000"));
        servicioId = servicioRepository.save(servicio).getId();

        sessionDueno = login("dueno");
        sessionEmpleado = login("empleado");
        hoy = LocalDate.now().toString();
    }

    @Test
    void resumenCuentaIngresadosRealizadosYCobrados() throws Exception {
        Long cobrada = crearOrden("AA111AA");
        accion(sessionDueno, "/api/ordenes/" + cobrada + "/iniciar", null);
        accion(sessionDueno, "/api/ordenes/" + cobrada + "/finalizar", null);
        accion(sessionDueno, "/api/ordenes/" + cobrada + "/cobrar", new CobrarRequest(MedioPago.EFECTIVO));

        crearOrden("BB222BB"); // queda en espera: cuenta como ingresada, no como realizada

        mockMvc.perform(get("/api/reportes/resumen").session(sessionDueno).param("desde", hoy).param("hasta", hoy))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.vehiculosIngresados").value(2))
                .andExpect(jsonPath("$.serviciosRealizados").value(1))
                .andExpect(jsonPath("$.ordenesCobradas").value(1))
                .andExpect(jsonPath("$.totalEfectivo").value(1000))
                .andExpect(jsonPath("$.totalTransferencia").value(0))
                .andExpect(jsonPath("$.total").value(1000))
                .andExpect(jsonPath("$.porServicio[0].servicio").value("Lavado express"))
                .andExpect(jsonPath("$.porServicio[0].cantidad").value(1));
    }

    @Test
    void serviciosSinUsoAparecenEnCero() throws Exception {
        mockMvc.perform(get("/api/reportes/resumen").session(sessionDueno).param("desde", hoy).param("hasta", hoy))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.porServicio.length()").value(1))
                .andExpect(jsonPath("$.porServicio[0].cantidad").value(0));
    }

    @Test
    void descargaElPdf() throws Exception {
        MvcResult resultado = mockMvc.perform(get("/api/reportes/pdf").session(sessionDueno)
                        .param("desde", hoy).param("hasta", hoy))
                .andExpect(status().isOk())
                .andExpect(result -> assertThat(result.getResponse().getContentType()).isEqualTo("application/pdf"))
                .andReturn();
        byte[] pdf = resultado.getResponse().getContentAsByteArray();
        assertThat(new String(pdf, 0, 4)).isEqualTo("%PDF");
    }

    @Test
    void empleadoNoVeReportes() throws Exception {
        mockMvc.perform(get("/api/reportes/resumen").session(sessionEmpleado).param("desde", hoy).param("hasta", hoy))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/reportes/pdf").session(sessionEmpleado).param("desde", hoy).param("hasta", hoy))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/reportes/config").session(sessionEmpleado))
                .andExpect(status().isForbidden());
    }

    @Test
    void guardaYLeeLaConfig() throws Exception {
        Cookie xsrf = obtenerCsrfCookie();
        mockMvc.perform(put("/api/reportes/config")
                        .session(sessionDueno)
                        .cookie(xsrf)
                        .header("X-XSRF-TOKEN", xsrf.getValue())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new GuardarConfigRequest("dueno@lavadero.com", 21, true, false))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mailDestino").value("dueno@lavadero.com"))
                .andExpect(jsonPath("$.horaCierre").value(21))
                .andExpect(jsonPath("$.semanalHabilitado").value(false));

        mockMvc.perform(get("/api/reportes/config").session(sessionDueno))
                .andExpect(jsonPath("$.mailDestino").value("dueno@lavadero.com"))
                .andExpect(jsonPath("$.horaCierre").value(21));
    }

    @Test
    void horaDeCierreInvalidaDevuelve422() throws Exception {
        Cookie xsrf = obtenerCsrfCookie();
        mockMvc.perform(put("/api/reportes/config")
                        .session(sessionDueno)
                        .cookie(xsrf)
                        .header("X-XSRF-TOKEN", xsrf.getValue())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new GuardarConfigRequest(null, 30, null, null))))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void enviarSinMailConfiguradoAvisaClaro() throws Exception {
        accion(sessionDueno, "/api/reportes/enviar?desde=" + hoy + "&hasta=" + hoy, null)
                .andExpect(status().isUnprocessableEntity());
    }

    private Long crearOrden(String patente) throws Exception {
        MvcResult creado = accion(sessionDueno, "/api/ordenes", new NuevoIngresoRequest(
                        patente, TipoVehiculo.AUTO, "Juan", "Pérez", "11-2233-" + patente.substring(0, 4), null,
                        List.of(servicioId)))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(creado.getResponse().getContentAsString()).get("id").asLong();
    }

    private ResultActions accion(MockHttpSession session, String url, Object body) throws Exception {
        Cookie xsrf = obtenerCsrfCookie();
        return mockMvc.perform(post(url)
                .session(session)
                .cookie(xsrf)
                .header("X-XSRF-TOKEN", xsrf.getValue())
                .contentType(MediaType.APPLICATION_JSON)
                .content(body == null ? "{}" : objectMapper.writeValueAsString(body)));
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
