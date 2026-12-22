package com.lavadero.web.reportes;

import java.math.BigDecimal;

/** Cuántas veces se realizó un tipo de servicio en el período y cuánto suman sus precios. */
public record ReporteServicio(String servicio, long cantidad, BigDecimal total) {
}
