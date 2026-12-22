package com.lavadero.web.reportes;

public enum TipoReporte {
    /** Detalle de la jornada; se genera a la hora de cierre del lavadero. */
    DIARIO,
    /** Lunes a sábado; se genera y se manda en PDF al mail del dueño. */
    SEMANAL
}
