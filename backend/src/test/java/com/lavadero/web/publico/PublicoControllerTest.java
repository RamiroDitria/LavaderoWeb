package com.lavadero.web.publico;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.lavadero.web.lavaderos.Lavadero;
import com.lavadero.web.lavaderos.LavaderoRepository;
import com.lavadero.web.ordenes.EstadoOrdenLavado;
import com.lavadero.web.ordenes.OrdenLavado;
import com.lavadero.web.ordenes.OrdenLavadoRepository;
import com.lavadero.web.ordenes.OrigenOrden;
import com.lavadero.web.servicios.Servicio;
import com.lavadero.web.servicios.ServicioRepository;
import com.lavadero.web.vehiculos.TipoVehiculo;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

/** El formulario del QR es público: funciona sin sesión y sin token CSRF. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK)
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class PublicoControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private LavaderoRepository lavaderoRepository;

    @Autowired
    private ServicioRepository servicioRepository;

    @Autowired
    private OrdenLavadoRepository ordenRepository;

    @Autowired
    private ObjectMapper objectMapper;

    private Lavadero lavadero;
    private Long servicioId;

    @BeforeEach
    void setUp() {
        lavadero = new Lavadero();
        lavadero.setNombre("Lavadero Público");
        lavadero.setSlug("lavadero-publico-test");
        lavadero = lavaderoRepository.save(lavadero);

        Servicio servicio = new Servicio();
        servicio.setLavaderoId(lavadero.getId());
        servicio.setNombre("Lavado completo");
        servicio.getPrecios().put(TipoVehiculo.AUTO, new BigDecimal("5000"));
        servicioId = servicioRepository.save(servicio).getId();
    }

    @Test
    void muestraElLavaderoYSusServiciosSinLogin() throws Exception {
        mockMvc.perform(get("/api/publico/lavaderos/lavadero-publico-test"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value("Lavadero Público"))
                .andExpect(jsonPath("$.servicios.length()").value(1))
                .andExpect(jsonPath("$.servicios[0].precioAuto").value(5000));
    }

    @Test
    void registraUnIngresoQueCaeEnElTableroComoQR() throws Exception {
        mockMvc.perform(post("/api/publico/lavaderos/lavadero-publico-test/ingresos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new IngresoPublicoRequest(
                                "QR111AA", TipoVehiculo.AUTO, "Ana", "Gómez", "1155556666", null,
                                List.of(servicioId)))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mensaje").isNotEmpty());

        List<OrdenLavado> ordenes = ordenRepository.findByLavaderoIdAndEstadoInOrderByFechaIngresoAsc(
                lavadero.getId(), List.of(EstadoOrdenLavado.EN_ESPERA));
        assertThat(ordenes).hasSize(1);
        assertThat(ordenes.get(0).getOrigen()).isEqualTo(OrigenOrden.QR);
        assertThat(ordenes.get(0).total()).isEqualByComparingTo("5000");
    }

    @Test
    void slugInexistenteDevuelve404() throws Exception {
        mockMvc.perform(get("/api/publico/lavaderos/no-existe"))
                .andExpect(status().isNotFound());
    }

    @Test
    void siElQrEstaDeshabilitadoNoSePuedeUsar() throws Exception {
        lavadero.setQrHabilitado(false);
        lavaderoRepository.save(lavadero);

        mockMvc.perform(get("/api/publico/lavaderos/lavadero-publico-test"))
                .andExpect(status().isNotFound());
    }

    @Test
    void sinServiciosDevuelve400() throws Exception {
        mockMvc.perform(post("/api/publico/lavaderos/lavadero-publico-test/ingresos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new IngresoPublicoRequest(
                                "QR222BB", TipoVehiculo.AUTO, "Ana", "Gómez", "1155556666", null, List.of()))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void noSePuedeUsarUnServicioDeOtroLavadero() throws Exception {
        Lavadero otro = new Lavadero();
        otro.setNombre("Otro lavadero");
        otro.setSlug("otro-lavadero-test");
        otro = lavaderoRepository.save(otro);

        Servicio ajeno = new Servicio();
        ajeno.setLavaderoId(otro.getId());
        ajeno.setNombre("Servicio ajeno");
        ajeno.getPrecios().put(TipoVehiculo.AUTO, new BigDecimal("1"));
        Long ajenoId = servicioRepository.save(ajeno).getId();

        mockMvc.perform(post("/api/publico/lavaderos/lavadero-publico-test/ingresos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new IngresoPublicoRequest(
                                "QR333CC", TipoVehiculo.AUTO, "Ana", "Gómez", "1155556666", null,
                                List.of(ajenoId)))))
                .andExpect(status().isNotFound());
    }
}
