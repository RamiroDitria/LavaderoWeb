package com.lavadero.web.publico;

import com.lavadero.web.vehiculos.TipoVehiculo;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.List;

/** Lo que carga el cliente en el formulario del QR. */
public record IngresoPublicoRequest(
        @NotBlank String patente,
        @NotNull TipoVehiculo tipo,
        @NotBlank String nombre,
        @NotBlank String apellido,
        @NotBlank String telefono,
        String email,
        @NotEmpty List<Long> servicioIds) {
}
