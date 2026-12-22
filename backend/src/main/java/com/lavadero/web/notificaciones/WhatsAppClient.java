package com.lavadero.web.notificaciones;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.lavadero.web.common.Moneda;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Integración con WhatsApp Cloud API (Meta): avisa "tu vehículo está listo para retirar" y el
 * monto a abonar, con una plantilla aprobada en Meta ({{1}} = nombre del cliente, {{2}} = monto).
 *
 * <p>A diferencia del escritorio, las credenciales no salen del {@code application.yml} sino de la
 * config del lavadero: cada uno tiene su propia cuenta de Meta. Si el lavadero no la cargó, el
 * envío se simula en el log y la app funciona igual.
 */
@Component
@Slf4j
public class WhatsAppClient {

    private final HttpClient httpClient = HttpClient.newHttpClient();
    private final ObjectMapper objectMapper;
    private final String apiUrl;
    private final Duration timeout;

    public WhatsAppClient(ObjectMapper objectMapper,
                          @Value("${whatsapp.api-url:https://graph.facebook.com/v21.0}") String apiUrl,
                          @Value("${whatsapp.timeout-ms:5000}") long timeoutMs) {
        this.objectMapper = objectMapper;
        this.apiUrl = apiUrl;
        this.timeout = Duration.ofMillis(timeoutMs);
    }

    public void enviar(ConfigWhatsapp config, Notificacion notificacion) {
        String nombre = Objects.requireNonNullElse(notificacion.getNombreCliente(), "cliente");
        String monto = Moneda.formatear(notificacion.getMonto());
        List<Map<String, String>> parametros = List.of(texto(nombre), texto(monto));

        if (config == null || !config.estaConfigurado()) {
            log.info("[WhatsApp simulado] lavadero={} telefono={} parametros={}",
                    notificacion.getLavaderoId(), notificacion.getTelefono(), parametros);
            return;
        }

        Map<String, Object> cuerpo = Map.of(
                "messaging_product", "whatsapp",
                "to", notificacion.getTelefono().replaceAll("[^0-9]", ""),
                "type", "template",
                "template", Map.of(
                        "name", config.getPlantilla(),
                        "language", Map.of("code", config.getIdioma()),
                        "components", List.of(Map.of("type", "body", "parameters", parametros))));

        try {
            String json = objectMapper.writeValueAsString(cuerpo);
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(apiUrl + "/" + config.getPhoneNumberId() + "/messages"))
                    .timeout(timeout)
                    .header("Content-Type", "application/json")
                    .header("Authorization", "Bearer " + config.getToken())
                    .POST(HttpRequest.BodyPublishers.ofString(json))
                    .build();
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() >= 300) {
                throw new NotificacionEnvioException(
                        "WhatsApp respondió " + response.statusCode() + ": " + response.body());
            }
        } catch (IOException e) {
            throw new NotificacionEnvioException("Error enviando WhatsApp: " + e.getMessage(), e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new NotificacionEnvioException("Envío de WhatsApp interrumpido", e);
        }
    }

    private Map<String, String> texto(String valor) {
        return Map.of("type", "text", "text", valor);
    }
}
