package com.lavadero.web.reportes;

import com.lavadero.web.auth.RolUsuario;
import com.lavadero.web.common.TenantContext;
import com.lavadero.web.ordenes.EstadoOrdenLavado;
import com.lavadero.web.ordenes.MedioPago;
import com.lavadero.web.ordenes.OrdenLavado;
import com.lavadero.web.ordenes.OrdenLavadoRepository;
import com.lavadero.web.ordenes.OrdenLavadoServicio;
import com.lavadero.web.servicios.Servicio;
import com.lavadero.web.servicios.ServicioRepository;
import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Reportes del negocio. {@code desde}/{@code hasta} son inclusive por día.
 * <ul>
 *   <li>Servicios realizados: órdenes cuyo trabajo se terminó (pasaron a LISTO) en el período.</li>
 *   <li>Recaudación: órdenes cobradas en el período, separadas por medio de pago.</li>
 *   <li>Vehículos ingresados: órdenes abiertas en el período.</li>
 * </ul>
 */
@Service
@RequiredArgsConstructor
public class ReporteService {

    private final OrdenLavadoRepository ordenRepository;
    private final ServicioRepository servicioRepository;
    private final TenantContext tenantContext;

    /** Para la pantalla de reportes: dueño o encargado del lavadero de la sesión. */
    public ResumenReporte resumen(LocalDate desde, LocalDate hasta) {
        tenantContext.requerirRol(RolUsuario.DUENO, RolUsuario.ENCARGADO);
        return calcular(tenantContext.lavaderoId(), desde, hasta);
    }

    /**
     * Sin control de rol ni {@code TenantContext}: lo usa el scheduler de reportes automáticos,
     * que corre fuera de una request (el bean de tenant es de alcance request).
     */
    @Transactional(readOnly = true)
    public ResumenReporte calcular(Long lavaderoId, LocalDate desde, LocalDate hasta) {
        LocalDateTime inicio = desde.atStartOfDay();
        LocalDateTime fin = hasta.plusDays(1).atStartOfDay();

        long ingresados = ordenRepository.countByLavaderoIdAndFechaIngresoGreaterThanEqualAndFechaIngresoLessThan(
                lavaderoId, inicio, fin);
        List<OrdenLavado> realizadas = ordenRepository.findByLavaderoIdAndFechaListoGreaterThanEqualAndFechaListoLessThan(
                lavaderoId, inicio, fin);
        List<OrdenLavado> cobradas = ordenRepository.findByLavaderoIdAndEstadoAndFechaCobroGreaterThanEqualAndFechaCobroLessThan(
                lavaderoId, EstadoOrdenLavado.COBRADO_RETIRADO, inicio, fin);

        return new ResumenReporte(desde, hasta, ingresados, porServicio(lavaderoId, realizadas), cobradas.size(),
                sumarPorMedioPago(cobradas, MedioPago.EFECTIVO),
                sumarPorMedioPago(cobradas, MedioPago.TRANSFERENCIA));
    }

    /** Semana laboral (lunes a sábado) que contiene a {@code dia}. */
    public static LocalDate[] semanaLaboral(LocalDate dia) {
        LocalDate lunes = dia.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        return new LocalDate[]{lunes, lunes.plusDays(5)};
    }

    /** Todos los servicios activos del lavadero aparecen (aunque sea con 0), en orden de alta. */
    private List<ReporteServicio> porServicio(Long lavaderoId, List<OrdenLavado> realizadas) {
        Map<Long, String> nombres = new LinkedHashMap<>();
        Map<Long, List<OrdenLavadoServicio>> agrupados = new LinkedHashMap<>();
        for (Servicio servicio : servicioRepository.findByLavaderoIdAndActivoTrueOrderByIdAsc(lavaderoId)) {
            nombres.put(servicio.getId(), servicio.getNombre());
            agrupados.put(servicio.getId(), new ArrayList<>());
        }
        realizadas.stream()
                .flatMap(orden -> orden.getServicios().stream())
                .forEach(item -> agrupados.computeIfAbsent(item.getServicioId(), id -> new ArrayList<>()).add(item));

        return agrupados.entrySet().stream()
                .map(entry -> new ReporteServicio(
                        nombres.computeIfAbsent(entry.getKey(), this::nombreServicio),
                        entry.getValue().size(),
                        sumarPrecios(entry.getValue())))
                .toList();
    }

    /** Un servicio dado de baja después de aplicarse sigue teniendo que mostrar su nombre. */
    private String nombreServicio(Long servicioId) {
        return servicioRepository.findById(servicioId).map(Servicio::getNombre).orElse("Servicio");
    }

    private BigDecimal sumarPorMedioPago(List<OrdenLavado> ordenes, MedioPago medioPago) {
        return ordenes.stream()
                .filter(orden -> orden.getMedioPago() == medioPago)
                .map(OrdenLavado::total)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private BigDecimal sumarPrecios(List<OrdenLavadoServicio> items) {
        return items.stream().map(OrdenLavadoServicio::getPrecioAplicado).reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
