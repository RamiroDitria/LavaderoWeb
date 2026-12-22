package com.lavadero.web.servicios;

import com.lavadero.web.auth.RolUsuario;
import com.lavadero.web.common.ServiceException;
import com.lavadero.web.common.TenantContext;
import com.lavadero.web.vehiculos.TipoVehiculo;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * ABM de servicios y precios. Solo el dueño puede dar de alta, modificar o dar de baja.
 *
 * <p>Cambiar un precio no toca las órdenes ya cargadas: cada orden guarda el precio que tenía el
 * servicio cuando se le asignó (Paso 4).
 */
@Service
@RequiredArgsConstructor
public class ServicioService {

    private final ServicioRepository servicioRepository;
    private final TenantContext tenantContext;

    @Transactional
    public Servicio crear(String nombre, Map<TipoVehiculo, BigDecimal> precios) {
        tenantContext.requerirRol(RolUsuario.DUENO);
        return guardar(null, nombre, precios);
    }

    @Transactional
    public Servicio editar(Long servicioId, String nombre, Map<TipoVehiculo, BigDecimal> precios) {
        tenantContext.requerirRol(RolUsuario.DUENO);
        return guardar(servicioId, nombre, precios);
    }

    private Servicio guardar(Long servicioId, String nombre, Map<TipoVehiculo, BigDecimal> precios) {
        Long lavaderoId = tenantContext.lavaderoId();
        if (nombre == null || nombre.isBlank()) {
            throw ServiceException.reglaNegocio("SERVICIO_SIN_NOMBRE", "El servicio necesita un nombre");
        }
        String nombreLimpio = nombre.trim();
        boolean duplicado = servicioId == null
                ? servicioRepository.existsByLavaderoIdAndNombre(lavaderoId, nombreLimpio)
                : servicioRepository.existsByLavaderoIdAndNombreAndIdNot(lavaderoId, nombreLimpio, servicioId);
        if (duplicado) {
            throw ServiceException.conflicto("SERVICIO_DUPLICADO", "Ya existe el servicio " + nombreLimpio);
        }

        Servicio servicio = servicioId == null ? new Servicio() : obtener(servicioId);
        servicio.setNombre(nombreLimpio);
        if (servicioId == null) {
            servicio.setLavaderoId(lavaderoId);
            servicio.setActivo(true);
        }
        if (precios != null) {
            for (TipoVehiculo tipo : TipoVehiculo.values()) {
                BigDecimal precio = precios.get(tipo);
                if (precio == null) {
                    servicio.getPrecios().remove(tipo);
                } else {
                    validarPrecio(precio);
                    servicio.getPrecios().put(tipo, precio);
                }
            }
        }
        return servicioRepository.save(servicio);
    }

    @Transactional
    public Servicio desactivar(Long servicioId) {
        tenantContext.requerirRol(RolUsuario.DUENO);
        Servicio servicio = obtener(servicioId);
        servicio.setActivo(false);
        return servicio;
    }

    public Servicio obtener(Long id) {
        return obtener(tenantContext.lavaderoId(), id);
    }

    /** Con el lavadero explícito: lo usa el formulario público del QR, que no tiene sesión. */
    public Servicio obtener(Long lavaderoId, Long id) {
        Servicio servicio = servicioRepository.findById(id)
                .orElseThrow(() -> ServiceException.noEncontrado("SERVICIO_NO_ENCONTRADO", "No existe el servicio " + id));
        if (!servicio.getLavaderoId().equals(lavaderoId)) {
            throw ServiceException.noEncontrado("SERVICIO_NO_ENCONTRADO", "No existe el servicio " + id);
        }
        return servicio;
    }

    public List<Servicio> listar() {
        return servicioRepository.findByLavaderoIdOrderByIdAsc(tenantContext.lavaderoId());
    }

    private void validarPrecio(BigDecimal precio) {
        if (precio == null || precio.signum() < 0) {
            throw ServiceException.reglaNegocio("PRECIO_INVALIDO", "El precio no puede ser negativo");
        }
    }
}
