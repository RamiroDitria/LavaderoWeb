package com.lavadero.web.reportes;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record ResumenDto(
        LocalDate desde,
        LocalDate hasta,
        String periodo,
        long vehiculosIngresados,
        long serviciosRealizados,
        long ordenesCobradas,
        BigDecimal totalEfectivo,
        BigDecimal totalTransferencia,
        BigDecimal total,
        List<ReporteServicio> porServicio) {

    public static ResumenDto de(ResumenReporte resumen) {
        return new ResumenDto(resumen.desde(), resumen.hasta(), resumen.periodo(), resumen.vehiculosIngresados(),
                resumen.serviciosRealizados(), resumen.ordenesCobradas(), resumen.totalEfectivo(),
                resumen.totalTransferencia(), resumen.total(), resumen.porServicio());
    }
}
