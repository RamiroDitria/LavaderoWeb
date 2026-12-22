package com.lavadero.web.notificaciones;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Credenciales de WhatsApp Cloud API de un lavadero. En el escritorio esto vivía en el
 * {@code application.yml}; acá cada lavadero tiene las suyas y las carga desde Configuración.
 */
@Entity
@Table(name = "config_whatsapp")
@Getter
@Setter
@NoArgsConstructor
public class ConfigWhatsapp {

    @Id
    @Column(name = "lavadero_id")
    private Long lavaderoId;

    @Column(nullable = false)
    private boolean habilitado = false;

    @Column(length = 500)
    private String token;

    @Column(name = "phone_number_id", length = 50)
    private String phoneNumberId;

    @Column(nullable = false, length = 100)
    private String plantilla = "vehiculo_listo";

    @Column(nullable = false, length = 10)
    private String idioma = "es_AR";

    /** Está listo para mandar mensajes de verdad (si no, el envío se simula en el log). */
    public boolean estaConfigurado() {
        return habilitado
                && token != null && !token.isBlank()
                && phoneNumberId != null && !phoneNumberId.isBlank();
    }
}
