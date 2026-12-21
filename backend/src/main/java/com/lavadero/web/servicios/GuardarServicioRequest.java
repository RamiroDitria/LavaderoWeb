package com.lavadero.web.servicios;

import com.lavadero.web.vehiculos.TipoVehiculo;
import jakarta.validation.constraints.NotBlank;
import java.math.BigDecimal;
import java.util.Map;

public record GuardarServicioRequest(@NotBlank String nombre, Map<TipoVehiculo, BigDecimal> precios) {
}
