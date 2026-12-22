package com.lavadero.web.ordenes;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Pedido de un empleado para que el dueño/encargado modifique o elimine una orden de trabajo. */
@Entity
@Table(name = "sugerencias_orden")
@Getter
@Setter
@NoArgsConstructor
public class SugerenciaOrden {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "orden_id")
    private OrdenLavado orden;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 15)
    private TipoSugerencia tipo;

    @Column(nullable = false, length = 500)
    private String motivo;

    /** Usuario que hizo la sugerencia. */
    @Column(nullable = false, length = 50)
    private String usuario;

    @Column(nullable = false)
    private LocalDateTime fecha;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 15)
    private EstadoSugerencia estado;

    @Column(name = "resuelto_por", length = 50)
    private String resueltoPor;

    @Column(name = "fecha_resolucion")
    private LocalDateTime fechaResolucion;

    public boolean estaPendiente() {
        return estado == EstadoSugerencia.PENDIENTE;
    }
}
