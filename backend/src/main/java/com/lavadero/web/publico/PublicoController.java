package com.lavadero.web.publico;

import com.lavadero.web.common.ServiceException;
import com.lavadero.web.lavaderos.Lavadero;
import com.lavadero.web.lavaderos.LavaderoRepository;
import com.lavadero.web.ordenes.NuevoIngresoRequest;
import com.lavadero.web.ordenes.OrdenLavadoService;
import com.lavadero.web.ordenes.OrigenOrden;
import com.lavadero.web.servicios.Servicio;
import com.lavadero.web.servicios.ServicioRepository;
import com.lavadero.web.vehiculos.TipoVehiculo;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Formulario público del QR: el cliente escanea el código del lavadero, carga su auto y los
 * servicios que quiere, y la orden cae directo en el tablero de ese lavadero. No hay sesión, así
 * que el lavadero se resuelve por el slug de la URL y nunca por {@code TenantContext}.
 *
 * <p>Reemplaza el flujo de Google Sheets + Apps Script que usaba la app de escritorio.
 */
@RestController
@RequestMapping("/api/publico")
@RequiredArgsConstructor
public class PublicoController {

    private final LavaderoRepository lavaderoRepository;
    private final ServicioRepository servicioRepository;
    private final OrdenLavadoService ordenService;

    @GetMapping("/lavaderos/{slug}")
    public LavaderoPublicoDto lavadero(@PathVariable String slug) {
        Lavadero lavadero = buscar(slug);
        List<LavaderoPublicoDto.ServicioPublicoDto> servicios =
                servicioRepository.findByLavaderoIdAndActivoTrueOrderByIdAsc(lavadero.getId()).stream()
                        .map(this::aDto)
                        .toList();
        return new LavaderoPublicoDto(lavadero.getNombre(), lavadero.getSlug(), servicios);
    }

    @PostMapping("/lavaderos/{slug}/ingresos")
    public RespuestaIngreso registrarIngreso(@PathVariable String slug, @Valid @RequestBody IngresoPublicoRequest body) {
        Lavadero lavadero = buscar(slug);
        ordenService.registrarIngreso(
                lavadero.getId(),
                null,
                OrigenOrden.QR,
                new NuevoIngresoRequest(body.patente(), body.tipo(), body.nombre(), body.apellido(), body.telefono(),
                        body.email(), body.servicioIds()));
        return new RespuestaIngreso("Listo, tu auto quedó registrado. Te avisamos cuando esté terminado.");
    }

    public record RespuestaIngreso(String mensaje) {
    }

    private Lavadero buscar(String slug) {
        Lavadero lavadero = lavaderoRepository.findBySlug(slug)
                .orElseThrow(() -> ServiceException.noEncontrado("LAVADERO_NO_ENCONTRADO", "No encontramos ese lavadero"));
        if (!lavadero.isQrHabilitado()) {
            throw ServiceException.noEncontrado("QR_DESHABILITADO",
                    "Este lavadero no está recibiendo autos por el formulario web");
        }
        return lavadero;
    }

    private LavaderoPublicoDto.ServicioPublicoDto aDto(Servicio servicio) {
        return new LavaderoPublicoDto.ServicioPublicoDto(servicio.getId(), servicio.getNombre(),
                servicio.getPrecios().get(TipoVehiculo.AUTO),
                servicio.getPrecios().get(TipoVehiculo.CAMIONETA),
                servicio.getPrecios().get(TipoVehiculo.MOTO));
    }
}
