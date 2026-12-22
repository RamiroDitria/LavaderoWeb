package com.lavadero.web.reportes;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Profile;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Corre cada hora en punto y genera los reportes de los lavaderos cuya hora de cierre es la hora
 * actual. De esa forma cada lavadero tiene su propio horario sin necesitar un cron por lavadero.
 */
@Component
@Profile("!test")
@RequiredArgsConstructor
@Slf4j
public class ReporteScheduler {

    private final ConfigReporteRepository configRepository;
    private final ReporteAutomaticoService reporteAutomatico;

    @Scheduled(cron = "0 0 * * * *")
    public void cierreDeJornada() {
        LocalDateTime ahora = LocalDateTime.now();
        LocalDate hoy = ahora.toLocalDate();

        for (ConfigReporte config : configRepository.findByHoraCierre(ahora.getHour())) {
            try {
                if (config.isDiarioHabilitado()) {
                    reporteAutomatico.generarYEnviar(config.getLavaderoId(), TipoReporte.DIARIO, hoy, hoy);
                }
                if (config.isSemanalHabilitado() && hoy.getDayOfWeek() == DayOfWeek.SATURDAY) {
                    LocalDate[] semana = ReporteService.semanaLaboral(hoy);
                    reporteAutomatico.generarYEnviar(config.getLavaderoId(), TipoReporte.SEMANAL, semana[0], semana[1]);
                }
            } catch (RuntimeException e) {
                log.warn("Falló el reporte automático del lavadero {}: {}", config.getLavaderoId(), e.getMessage(), e);
            }
        }
    }
}
