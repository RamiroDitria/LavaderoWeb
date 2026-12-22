package com.lavadero.web.ordenes;

import com.lavadero.web.common.TenantContext;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@RestController
@RequestMapping("/api/ordenes")
@RequiredArgsConstructor
public class OrdenController {

    private final OrdenLavadoService ordenService;
    private final SugerenciaOrdenService sugerenciaService;
    private final OrdenEventBroadcaster broadcaster;
    private final TenantContext tenantContext;

    @GetMapping("/tablero")
    public List<OrdenDto> tablero() {
        return ordenService.tablero();
    }

    @GetMapping("/contadores")
    public ContadoresDto contadores() {
        return ordenService.contadores();
    }

    @GetMapping("/historial")
    public List<OrdenDto> historial(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
            @RequestParam(required = false) String patente) {
        return ordenService.historial(desde, hasta, patente);
    }

    @PostMapping
    public OrdenDto registrarIngreso(@Valid @RequestBody NuevoIngresoRequest body) {
        return ordenService.registrarIngreso(body);
    }

    @PostMapping("/{id}/iniciar")
    public OrdenDto iniciar(@PathVariable Long id) {
        return ordenService.iniciarLavado(id);
    }

    @PostMapping("/{id}/finalizar")
    public OrdenDto finalizar(@PathVariable Long id) {
        return ordenService.finalizarLavado(id);
    }

    @PostMapping("/{id}/cobrar")
    public OrdenDto cobrar(@PathVariable Long id, @RequestBody CobrarRequest body) {
        return ordenService.cobrar(id, body.medioPago());
    }

    @PutMapping("/{id}/servicios")
    public OrdenDto modificarServicios(@PathVariable Long id, @RequestBody ServiciosRequest body) {
        return ordenService.modificarServicios(id, body.servicioIds());
    }

    @DeleteMapping("/{id}")
    public void eliminar(@PathVariable Long id) {
        ordenService.eliminar(id);
    }

    @PostMapping("/{id}/sugerencias")
    public SugerenciaDto sugerir(@PathVariable Long id, @RequestBody SugerirRequest body) {
        return sugerenciaService.sugerir(id, body.tipo(), body.motivo());
    }

    @GetMapping("/sugerencias/pendientes")
    public List<SugerenciaDto> sugerenciasPendientes() {
        return sugerenciaService.pendientes();
    }

    @PostMapping("/sugerencias/{id}/descartar")
    public void descartarSugerencia(@PathVariable Long id) {
        sugerenciaService.descartar(id);
    }

    @GetMapping(value = "/eventos", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter eventos() {
        return broadcaster.suscribir(tenantContext.lavaderoId());
    }
}
