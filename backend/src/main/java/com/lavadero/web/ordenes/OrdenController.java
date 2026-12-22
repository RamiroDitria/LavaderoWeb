package com.lavadero.web.ordenes;

import com.lavadero.web.common.TenantContext;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@RestController
@RequestMapping("/api/ordenes")
@RequiredArgsConstructor
public class OrdenController {

    private final OrdenLavadoService ordenService;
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

    @GetMapping(value = "/eventos", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter eventos() {
        return broadcaster.suscribir(tenantContext.lavaderoId());
    }
}
