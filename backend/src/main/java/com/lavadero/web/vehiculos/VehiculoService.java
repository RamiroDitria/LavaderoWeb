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
        String patenteLimpia = patente == null ? null : patente.trim().toUpperCase();
        if (patenteLimpia == null || patenteLimpia.isBlank()) {
            throw ServiceException.reglaNegocio("VEHICULO_SIN_PATENTE", "Falta la patente");
        }
        Vehiculo vehiculo = new Vehiculo();
        vehiculo.setLavaderoId(tenantContext.lavaderoId());
        vehiculo.setPatente(patenteLimpia);
        vehiculo.setTipo(tipo);
        vehiculo.setClienteId(clienteId);
        return vehiculoRepository.save(vehiculo);
    }

    public Optional<Vehiculo> buscarPorPatente(String patente) {
        if (patente == null || patente.isBlank()) {
            return Optional.empty();
        }
        return vehiculoRepository.findByLavaderoIdAndPatente(tenantContext.lavaderoId(), patente.trim().toUpperCase());
    }

    public Vehiculo obtener(Long id) {
        Vehiculo vehiculo = vehiculoRepository.findById(id)
                .orElseThrow(() -> ServiceException.noEncontrado("VEHICULO_NO_ENCONTRADO", "No existe el vehículo " + id));
        if (!vehiculo.getLavaderoId().equals(tenantContext.lavaderoId())) {
            throw ServiceException.noEncontrado("VEHICULO_NO_ENCONTRADO", "No existe el vehículo " + id);
        }
        return vehiculo;
    }
}
