package com.lavadero.web.ordenes;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Un servicio elegido dentro de una orden, con el precio que tenía al momento de aplicarlo. */
@Entity
@Table(name = "orden_lavado_servicios")
@Getter
@Setter
@NoArgsConstructor
public class OrdenLavadoServicio {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "orden_id")
    private OrdenLavado orden;

    @Column(name = "servicio_id", nullable = false)
    private Long servicioId;

    @Column(name = "precio_aplicado", nullable = false, precision = 10, scale = 2)
    private BigDecimal precioAplicado;
}
