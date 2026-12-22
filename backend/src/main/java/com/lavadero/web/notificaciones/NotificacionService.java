package com.lavadero.web.notificaciones;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Avisa "vehículo listo + monto a pagar" por WhatsApp. Si falla, queda PENDIENTE y se reintenta —
 * nunca frena la orden: que no ande WhatsApp no puede impedir terminar un lavado.
 */
@Service
@Slf4j
public class NotificacionService {

    private final NotificacionRepository notificacionRepository;
    private final ConfigWhatsappRepository configRepository;
    private final WhatsAppClient whatsAppClient;
    private final int maxIntentos;

    public NotificacionService(NotificacionRepository notificacionRepository,
                               ConfigWhatsappRepository configRepository,
                               WhatsAppClient whatsAppClient,
                               @Value("${notificaciones.max-intentos:5}") int maxIntentos) {
        this.notificacionRepository = notificacionRepository;
        this.configRepository = configRepository;
        this.whatsAppClient = whatsAppClient;
        this.maxIntentos = maxIntentos;
    }

    @Transactional
    public Notificacion crear(Long lavaderoId, Long ordenId, String telefono, String nombreCliente, BigDecimal monto) {
        Notificacion notificacion = new Notificacion();
        notificacion.setLavaderoId(lavaderoId);
        notificacion.setOrdenId(ordenId);
        notificacion.setTelefono(telefono);
        notificacion.setNombreCliente(nombreCliente);
        notificacion.setMonto(monto);
        notificacion.setEstado(EstadoNotificacion.PENDIENTE);
        notificacion.setFechaCreacion(LocalDateTime.now());
        notificacionRepository.save(notificacion);
        intentarEnvio(notificacion);
        return notificacion;
    }

    public List<Notificacion> listarPorLavadero(Long lavaderoId) {
        return notificacionRepository.findByLavaderoIdOrderByFechaCreacionDesc(lavaderoId);
    }

    /** Al eliminar una orden se borran sus avisos (así no se reintenta uno de una orden que ya no existe). */
    @Transactional
    public void eliminarDeOrden(Long ordenId) {
        notificacionRepository.deleteAll(notificacionRepository.findByOrdenIdOrderByFechaCreacionDesc(ordenId));
    }

    @Transactional
    public void reintentarPendientes() {
        notificacionRepository.findByEstado(EstadoNotificacion.PENDIENTE).forEach(this::intentarEnvio);
    }

    private void intentarEnvio(Notificacion notificacion) {
        notificacion.setIntentos(notificacion.getIntentos() + 1);
        try {
            ConfigWhatsapp config = configRepository.findById(notificacion.getLavaderoId()).orElse(null);
            whatsAppClient.enviar(config, notificacion);
            notificacion.setEstado(EstadoNotificacion.ENVIADA);
            notificacion.setFechaEnvio(LocalDateTime.now());
            notificacion.setUltimoError(null);
        } catch (NotificacionEnvioException e) {
            String error = e.getMessage() == null ? "Error desconocido" : e.getMessage();
            notificacion.setUltimoError(error.length() > 500 ? error.substring(0, 500) : error);
            notificacion.setEstado(notificacion.getIntentos() >= maxIntentos
                    ? EstadoNotificacion.FALLIDA
                    : EstadoNotificacion.PENDIENTE);
            log.warn("Falló el envío de la notificación {} (intento {}): {}",
                    notificacion.getId(), notificacion.getIntentos(), error);
        }
    }
}
