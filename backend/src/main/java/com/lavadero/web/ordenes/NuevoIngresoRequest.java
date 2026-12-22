package com.lavadero.web.ordenes;

import com.lavadero.web.vehiculos.TipoVehiculo;
import jakarta.validation.constraints.NotBlank;
import java.util.List;

/**
 * Datos de "llegó un auto". Si la patente ya está registrada para este lavadero solo importan
 * {@code patente} y {@code servicioIds}; el resto se usa para dar de alta al cliente y al
 * vehículo la primera vez.
 */
public record NuevoIngresoRequest(
        @NotBlank String patente,
        TipoVehiculo tipo,
        String nombre,
        String apellido,
        String telefono,
        String email,
        List<Long> servicioIds) {

    public NuevoIngresoRequest {
        servicioIds = servicioIds == null ? List.of() : List.copyOf(servicioIds);
    }
}
