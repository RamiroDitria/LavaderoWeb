package com.lavadero.web.reportes;

import com.lavadero.web.common.Moneda;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Lo que el dueño quiere ver de un período (un día o la semana de lunes a sábado):
 * <ul>
 *   <li>cuántos vehículos entraron al lavadero (control de que no se pase ninguno);</li>
 *   <li>cantidad de servicios realizados, en total y por tipo de servicio;</li>
 *   <li>monto recaudado en efectivo, por transferencia y total.</li>
 * </ul>
 */
public record ResumenReporte(LocalDate desde, LocalDate hasta, long vehiculosIngresados,
                             List<ReporteServicio> porServicio, long ordenesCobradas,
                             BigDecimal totalEfectivo, BigDecimal totalTransferencia) {

    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    public long serviciosRealizados() {
        return porServicio.stream().mapToLong(ReporteServicio::cantidad).sum();
    }

    public BigDecimal total() {
        return totalEfectivo.add(totalTransferencia);
    }

    public boolean sinMovimiento() {
        return vehiculosIngresados == 0 && serviciosRealizados() == 0 && ordenesCobradas == 0;
    }

    public String periodo() {
        return desde.equals(hasta) ? FECHA.format(desde) : FECHA.format(desde) + " al " + FECHA.format(hasta);
    }

    /** Texto plano; sirve de cuerpo del mail. */
    public String comoTexto() {
        StringBuilder texto = new StringBuilder();
        texto.append("Período: ").append(periodo()).append('\n');
        texto.append("Vehículos ingresados: ").append(vehiculosIngresados).append('\n');
        texto.append("Cantidad de servicios realizados: ").append(serviciosRealizados()).append('\n');
        for (ReporteServicio servicio : porServicio) {
            texto.append("Cantidad de ").append(servicio.servicio()).append(": ").append(servicio.cantidad()).append('\n');
        }
        texto.append("Monto recaudado en efectivo: ").append(Moneda.formatear(totalEfectivo)).append('\n');
        texto.append("Monto recaudado por transferencia: ").append(Moneda.formatear(totalTransferencia)).append('\n');
        texto.append("Monto total recaudado: ").append(Moneda.formatear(total())).append('\n');
        return texto.toString();
    }
}
