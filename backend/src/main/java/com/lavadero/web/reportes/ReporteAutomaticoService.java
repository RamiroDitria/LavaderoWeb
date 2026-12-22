package com.lavadero.web.reportes;

import com.lavadero.web.lavaderos.Lavadero;
import com.lavadero.web.lavaderos.LavaderoRepository;
import java.time.LocalDate;
import java.time.LocalDateTime;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Genera un reporte automático de un lavadero y lo manda por mail, dejando registro de si salió.
 * Nunca tira la excepción hacia arriba: un lavadero con mail mal configurado no puede romper la
 * corrida de los demás.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class ReporteAutomaticoService {

    private final ReporteService reporteService;
    private final ReporteEnviadoRepository repository;
    private final ConfigReporteRepository configRepository;
    private final LavaderoRepository lavaderoRepository;
    private final ReporteMailer mailer;

    @Transactional
    public void generarYEnviar(Long lavaderoId, TipoReporte tipo, LocalDate desde, LocalDate hasta) {
        ResumenReporte resumen = reporteService.calcular(lavaderoId, desde, hasta);
        if (resumen.sinMovimiento()) {
            log.info("Reporte {} de lavadero {} para {}: sin movimiento, no se manda", tipo, lavaderoId, resumen.periodo());
            return;
        }

        String titulo = tipo == TipoReporte.DIARIO ? "Reporte diario" : "Reporte semanal";
        String nombreLavadero = lavaderoRepository.findById(lavaderoId).map(Lavadero::getNombre).orElse("");
        byte[] pdf = ReportePdf.generar(titulo, nombreLavadero, resumen);
        String nombreArchivo = tipo.name().toLowerCase() + "-" + desde + ".pdf";

        ReporteEnviado registro = repository.findByLavaderoIdAndTipoAndFechaDesde(lavaderoId, tipo, desde)
                .orElseGet(ReporteEnviado::new);
        registro.setLavaderoId(lavaderoId);
        registro.setTipo(tipo);
        registro.setFechaDesde(desde);
        registro.setFechaHasta(hasta);
        registro.setFechaGenerado(LocalDateTime.now());

        String destino = configRepository.findById(lavaderoId).map(ConfigReporte::getMailDestino).orElse(null);
        try {
            mailer.enviar(destino, titulo + " — " + resumen.periodo(), resumen.comoTexto(), pdf, nombreArchivo);
            registro.setEnviado(true);
            registro.setUltimoError(null);
            log.info("{} de lavadero {} enviado a {}", titulo, lavaderoId, destino);
        } catch (Exception e) {
            String error = "No se pudo mandar el mail: " + e.getMessage();
            registro.setEnviado(false);
            registro.setUltimoError(error.length() > 1000 ? error.substring(0, 1000) : error);
            log.warn("{} de lavadero {} ({}): {}", titulo, lavaderoId, resumen.periodo(), error);
        }
        repository.save(registro);
    }
}
