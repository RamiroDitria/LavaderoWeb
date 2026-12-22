package com.lavadero.web.reportes;

import com.lavadero.web.common.ServiceException;
import com.lavadero.web.common.TenantContext;
import com.lavadero.web.lavaderos.Lavadero;
import com.lavadero.web.lavaderos.LavaderoRepository;
import java.time.LocalDate;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/reportes")
@RequiredArgsConstructor
public class ReporteController {

    private final ReporteService reporteService;
    private final ConfigReporteService configService;
    private final ReporteMailer mailer;
    private final LavaderoRepository lavaderoRepository;
    private final TenantContext tenantContext;

    @GetMapping("/resumen")
    public ResumenDto resumen(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta) {
        return ResumenDto.de(reporteService.resumen(desde, hasta));
    }

    @GetMapping("/pdf")
    public ResponseEntity<byte[]> pdf(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta) {
        ResumenReporte resumen = reporteService.resumen(desde, hasta);
        byte[] pdf = ReportePdf.generar("Reporte", nombreLavadero(), resumen);
        String nombreArchivo = nombreArchivo(desde, hasta);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + nombreArchivo + "\"")
                .body(pdf);
    }

    @PostMapping("/enviar")
    public void enviar(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta) {
        ResumenReporte resumen = reporteService.resumen(desde, hasta);
        ConfigReporte config = configService.obtener();
        if (!mailer.estaConfigurado()) {
            throw ServiceException.reglaNegocio("MAIL_PLATAFORMA_SIN_CONFIGURAR",
                    "Todavía no está configurado el servidor de mail de la plataforma");
        }
        if (!config.tieneMail()) {
            throw ServiceException.reglaNegocio("SIN_MAIL_DESTINO",
                    "Cargá el mail al que querés que lleguen los reportes");
        }
        byte[] pdf = ReportePdf.generar("Reporte", nombreLavadero(), resumen);
        try {
            mailer.enviar(config.getMailDestino(), "Reporte — " + resumen.periodo(), resumen.comoTexto(), pdf,
                    nombreArchivo(desde, hasta));
        } catch (Exception e) {
            throw ServiceException.reglaNegocio("MAIL_NO_ENVIADO", "No se pudo mandar el mail: " + e.getMessage());
        }
    }

    @GetMapping("/config")
    public ConfigReporteDto config() {
        return ConfigReporteDto.de(configService.obtener(), mailer.estaConfigurado());
    }

    @PutMapping("/config")
    public ConfigReporteDto guardarConfig(@RequestBody GuardarConfigRequest body) {
        return ConfigReporteDto.de(configService.guardar(body), mailer.estaConfigurado());
    }

    private String nombreLavadero() {
        return lavaderoRepository.findById(tenantContext.lavaderoId()).map(Lavadero::getNombre).orElse("");
    }

    private String nombreArchivo(LocalDate desde, LocalDate hasta) {
        return desde.equals(hasta) ? "reporte-" + desde + ".pdf" : "reporte-" + desde + "_" + hasta + ".pdf";
    }
}
