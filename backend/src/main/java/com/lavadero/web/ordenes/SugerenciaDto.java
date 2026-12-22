package com.lavadero.web.ordenes;

import java.time.LocalDateTime;

public record SugerenciaDto(
        Long id,
        Long ordenId,
        String patente,
        TipoSugerencia tipo,
        String accion,
        String motivo,
        String usuario,
        LocalDateTime fecha) {

    public static SugerenciaDto de(SugerenciaOrden sugerencia, String patente) {
        return new SugerenciaDto(
                sugerencia.getId(),
                sugerencia.getOrden().getId(),
                patente,
                sugerencia.getTipo(),
                sugerencia.getTipo().accion(),
                sugerencia.getMotivo(),
                sugerencia.getUsuario(),
                sugerencia.getFecha());
    }
}
