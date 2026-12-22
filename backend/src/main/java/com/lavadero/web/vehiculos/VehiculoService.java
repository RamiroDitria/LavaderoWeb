package com.lavadero.web.vehiculos;

import com.lavadero.web.common.ServiceException;
import com.lavadero.web.common.TenantContext;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class VehiculoService {

    private final VehiculoRepository vehiculoRepository;
    private final TenantContext tenantContext;

    @Transactional
    public Vehiculo crear(String patente, TipoVehiculo tipo, Long clienteId) {
        return crear(tenantContext.lavaderoId(), patente, tipo, clienteId);
    }

    /** Con el lavadero explícito: lo usa el formulario público del QR, que no tiene sesión. */
    @Transactional
    public Vehiculo crear(Long lavaderoId, String patente, TipoVehiculo tipo, Long clienteId) {
        String patenteLimpia = normalizar(patente);
        if (patenteLimpia == null || patenteLimpia.isBlank()) {
            throw ServiceException.reglaNegocio("VEHICULO_SIN_PATENTE", "Falta la patente");
        }
        Vehiculo vehiculo = new Vehiculo();
        vehiculo.setLavaderoId(lavaderoId);
        vehiculo.setPatente(patenteLimpia);
        vehiculo.setTipo(tipo);
        vehiculo.setClienteId(clienteId);
        return vehiculoRepository.save(vehiculo);
    }

    public Optional<Vehiculo> buscarPorPatente(String patente) {
        return buscarPorPatente(tenantContext.lavaderoId(), patente);
    }

    public Optional<Vehiculo> buscarPorPatente(Long lavaderoId, String patente) {
        if (patente == null || patente.isBlank()) {
            return Optional.empty();
        }
        return vehiculoRepository.findByLavaderoIdAndPatente(lavaderoId, normalizar(patente));
    }

    public Vehiculo obtener(Long id) {
        return obtener(tenantContext.lavaderoId(), id);
    }

    public Vehiculo obtener(Long lavaderoId, Long id) {
        Vehiculo vehiculo = vehiculoRepository.findById(id)
                .orElseThrow(() -> ServiceException.noEncontrado("VEHICULO_NO_ENCONTRADO", "No existe el vehículo " + id));
        if (!vehiculo.getLavaderoId().equals(lavaderoId)) {
            throw ServiceException.noEncontrado("VEHICULO_NO_ENCONTRADO", "No existe el vehículo " + id);
        }
        return vehiculo;
    }

    /** Las patentes se guardan sin espacios ni guiones y en mayúsculas, para que no se dupliquen. */
    private String normalizar(String patente) {
        return patente == null ? null : patente.trim().toUpperCase().replaceAll("[\\s-]", "");
    }
}
