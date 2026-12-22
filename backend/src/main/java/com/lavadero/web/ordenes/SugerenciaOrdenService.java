package com.lavadero.web.ordenes;

import com.lavadero.web.auth.RolUsuario;
import com.lavadero.web.common.ServiceException;
import com.lavadero.web.common.TenantContext;
import com.lavadero.web.vehiculos.VehiculoService;
import java.time.LocalDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * El empleado no puede modificar ni eliminar órdenes de trabajo: desde el tablero deja una
 * sugerencia con el motivo, y el dueño o encargado la aplica o la descarta.
 */
@Service
@RequiredArgsConstructor
public class SugerenciaOrdenService {

    private static final int MOTIVO_MAXIMO = 500;

    private final SugerenciaOrdenRepository repository;
    private final OrdenLavadoService ordenLavadoService;
    private final VehiculoService vehiculoService;
    private final TenantContext tenantContext;

    @Transactional
    public SugerenciaDto sugerir(Long ordenId, TipoSugerencia tipo, String motivo) {
        if (tipo == null) {
            throw ServiceException.reglaNegocio("SUGERENCIA_SIN_TIPO", "Falta indicar qué se sugiere");
        }
        String texto = motivo == null ? "" : motivo.trim();
        if (texto.isEmpty()) {
            throw ServiceException.reglaNegocio("SUGERENCIA_SIN_MOTIVO", "Contá qué hay que cambiar o por qué eliminarla");
        }
        if (texto.length() > MOTIVO_MAXIMO) {
            throw ServiceException.reglaNegocio("SUGERENCIA_MUY_LARGA",
                    "El motivo puede tener hasta " + MOTIVO_MAXIMO + " caracteres");
        }
        OrdenLavado orden = ordenLavadoService.obtenerEntidad(ordenId);
        if (orden.getEstado() == EstadoOrdenLavado.COBRADO_RETIRADO) {
            throw ServiceException.conflicto("ORDEN_CERRADA", "La orden ya está cobrada");
        }
        if (repository.existsByOrdenIdAndTipoAndEstado(ordenId, tipo, EstadoSugerencia.PENDIENTE)) {
            throw ServiceException.conflicto("SUGERENCIA_REPETIDA",
                    "Ya hay una sugerencia para " + tipo.accion().toLowerCase() + " esta orden esperando resolución");
        }
        SugerenciaOrden sugerencia = new SugerenciaOrden();
        sugerencia.setOrden(orden);
        sugerencia.setTipo(tipo);
        sugerencia.setMotivo(texto);
        sugerencia.setUsuario(tenantContext.username());
        sugerencia.setFecha(LocalDateTime.now());
        sugerencia.setEstado(EstadoSugerencia.PENDIENTE);
        repository.save(sugerencia);
        return aDto(sugerencia);
    }

    public List<SugerenciaDto> pendientes() {
        tenantContext.requerirRol(RolUsuario.DUENO, RolUsuario.ENCARGADO);
        return repository.findByOrdenLavaderoIdAndEstadoOrderByFechaAsc(tenantContext.lavaderoId(), EstadoSugerencia.PENDIENTE)
                .stream()
                .map(this::aDto)
                .toList();
    }

    @Transactional
    public void descartar(Long sugerenciaId) {
        tenantContext.requerirRol(RolUsuario.DUENO, RolUsuario.ENCARGADO);
        SugerenciaOrden sugerencia = obtener(sugerenciaId);
        if (!sugerencia.estaPendiente()) {
            throw ServiceException.conflicto("SUGERENCIA_RESUELTA", "La sugerencia ya fue resuelta");
        }
        sugerencia.setEstado(EstadoSugerencia.DESCARTADA);
        sugerencia.setResueltoPor(tenantContext.username());
        sugerencia.setFechaResolucion(LocalDateTime.now());
    }

    private SugerenciaOrden obtener(Long id) {
        SugerenciaOrden sugerencia = repository.findById(id)
                .orElseThrow(() -> ServiceException.noEncontrado("SUGERENCIA_NO_ENCONTRADA", "No existe la sugerencia " + id));
        if (!sugerencia.getOrden().getLavaderoId().equals(tenantContext.lavaderoId())) {
            throw ServiceException.noEncontrado("SUGERENCIA_NO_ENCONTRADA", "No existe la sugerencia " + id);
        }
        return sugerencia;
    }

    private SugerenciaDto aDto(SugerenciaOrden sugerencia) {
        String patente = vehiculoService.obtener(sugerencia.getOrden().getVehiculoId()).getPatente();
        return SugerenciaDto.de(sugerencia, patente);
    }
}
