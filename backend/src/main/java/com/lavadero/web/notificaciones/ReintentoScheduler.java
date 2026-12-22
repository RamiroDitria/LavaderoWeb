package com.lavadero.web.notificaciones;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Profile;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Reintenta los avisos que quedaron pendientes (WhatsApp caído, token vencido, etc.). */
@Component
@Profile("!test")
@RequiredArgsConstructor
@Slf4j
public class ReintentoScheduler {

    private final NotificacionService notificacionService;

    @Scheduled(fixedDelayString = "${notificaciones.reintento-ms:300000}", initialDelayString = "${notificaciones.reintento-ms:300000}")
    public void reintentar() {
        try {
            notificacionService.reintentarPendientes();
        } catch (RuntimeException e) {
            log.warn("Falló el reintento de notificaciones: {}", e.getMessage(), e);
        }
    }
}
