package com.lavadero.web.ordenes;

import java.math.BigDecimal;

/** Resumen del día que ve el dueño apenas abre la app. */
public record ContadoresDto(long autosIngresadosHoy, long serviciosRealizadosHoy,
                            BigDecimal efectivoHoy, BigDecimal transferenciaHoy, BigDecimal facturadoHoy) {
}
