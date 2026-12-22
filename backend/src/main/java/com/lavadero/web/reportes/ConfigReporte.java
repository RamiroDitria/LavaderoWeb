package com.lavadero.web.reportes;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Config de reportes automáticos de un lavadero (a qué mail y a qué hora). */
@Entity
@Table(name = "config_reportes")
@Getter
@Setter
@NoArgsConstructor
public class ConfigReporte {

    @Id
    @Column(name = "lavadero_id")
    private Long lavaderoId;

    @Column(name = "mail_destino", length = 200)
    private String mailDestino;

    /** Hora del día (0-23) en la que cierra la jornada y se genera el reporte diario. */
    @Column(name = "hora_cierre", nullable = false)
    private int horaCierre = 20;

    @Column(name = "diario_habilitado", nullable = false)
    private boolean diarioHabilitado = true;

    @Column(name = "semanal_habilitado", nullable = false)
    private boolean semanalHabilitado = true;

    public boolean tieneMail() {
        return mailDestino != null && !mailDestino.isBlank();
    }
}
