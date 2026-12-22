package com.lavadero.web.reportes;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Registro de un reporte automático ya generado (y si se pudo mandar por mail). */
@Entity
@Table(name = "reportes_enviados")
@Getter
@Setter
@NoArgsConstructor
public class ReporteEnviado {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "lavadero_id", nullable = false)
    private Long lavaderoId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private TipoReporte tipo;

    @Column(name = "fecha_desde", nullable = false)
    private LocalDate fechaDesde;

    @Column(name = "fecha_hasta", nullable = false)
    private LocalDate fechaHasta;

    @Column(name = "fecha_generado", nullable = false)
    private LocalDateTime fechaGenerado;

    @Column(nullable = false)
    private boolean enviado;

    @Column(name = "ultimo_error", length = 1000)
    private String ultimoError;
}
