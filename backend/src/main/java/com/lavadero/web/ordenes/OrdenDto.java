package com.lavadero.web.ordenes;

import com.lavadero.web.vehiculos.TipoVehiculo;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record OrdenDto(
        Long id,
        String patente,
        TipoVehiculo tipoVehiculo,
        String clienteNombre,
        EstadoOrdenLavado estado,
        LocalDateTime fechaIngreso,
        LocalDateTime fechaCobro,
        MedioPago medioPago,
        List<ServicioAplicadoDto> servicios,
        BigDecimal total) {
}
