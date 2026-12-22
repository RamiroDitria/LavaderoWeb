package com.lavadero.web.publico;

import java.math.BigDecimal;
import java.util.List;

/** Lo que ve un cliente en el formulario del QR, sin estar logueado. */
public record LavaderoPublicoDto(String nombre, String slug, List<ServicioPublicoDto> servicios) {

    public record ServicioPublicoDto(Long id, String nombre, BigDecimal precioAuto, BigDecimal precioCamioneta,
                                     BigDecimal precioMoto) {
    }
}
