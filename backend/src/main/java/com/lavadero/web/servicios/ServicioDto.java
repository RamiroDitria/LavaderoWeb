package com.lavadero.web.servicios;

import com.lavadero.web.vehiculos.TipoVehiculo;
import java.math.BigDecimal;
import java.util.Map;

public record ServicioDto(Long id, String nombre, boolean activo, Map<TipoVehiculo, BigDecimal> precios) {

    public static ServicioDto de(Servicio servicio) {
        return new ServicioDto(servicio.getId(), servicio.getNombre(), servicio.isActivo(), servicio.getPrecios());
    }
}
