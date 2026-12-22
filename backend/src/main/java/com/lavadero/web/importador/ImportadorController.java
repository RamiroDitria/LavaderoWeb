package com.lavadero.web.importador;

import com.lavadero.web.auth.RolUsuario;
import com.lavadero.web.common.TenantContext;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Importación única de los datos de la app de escritorio. Solo el dueño: trae historial completo
 * de facturación, así que no es una acción para delegar.
 */
@RestController
@RequestMapping("/api/importador")
@RequiredArgsConstructor
public class ImportadorController {

    private final ImportadorService importadorService;
    private final TenantContext tenantContext;

    @PostMapping
    public ResultadoImportacion importar(@RequestBody ImportarRequest body) {
        tenantContext.requerirRol(RolUsuario.DUENO);
        return importadorService.importar(tenantContext.lavaderoId(), body.rutaBase(),
                body.simulacion() == null || body.simulacion());
    }

    /** {@code simulacion} por defecto en true: importar de verdad hay que pedirlo explícitamente. */
    public record ImportarRequest(String rutaBase, Boolean simulacion) {
    }
}
