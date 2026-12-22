package com.lavadero.web.ordenes;

import java.math.BigDecimal;

public record ServicioAplicadoDto(Long servicioId, String nombre, BigDecimal precio) {
}
