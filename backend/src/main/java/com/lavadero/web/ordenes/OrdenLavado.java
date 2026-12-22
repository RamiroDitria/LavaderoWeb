package com.lavadero.web.ordenes;

import com.lavadero.web.common.ServiceException;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "ordenes_lavado")
@Getter
@Setter
@NoArgsConstructor
public class OrdenLavado {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "lavadero_id", nullable = false)
    private Long lavaderoId;

    @Column(name = "vehiculo_id", nullable = false)
    private Long vehiculoId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EstadoOrdenLavado estado;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private OrigenOrden origen = OrigenOrden.MANUAL;

    @Column(name = "fecha_ingreso", nullable = false)
    private LocalDateTime fechaIngreso;

    @Column(name = "fecha_inicio")
    private LocalDateTime fechaInicio;

    @Column(name = "fecha_listo")
    private LocalDateTime fechaListo;

    @Column(name = "fecha_cobro")
    private LocalDateTime fechaCobro;

    @Enumerated(EnumType.STRING)
    @Column(name = "medio_pago", length = 20)
    private MedioPago medioPago;

    @Column(name = "operador_registro", length = 50)
    private String operadorRegistro;

    @Column(name = "encargado_cobro", length = 50)
    private String encargadoCobro;

    // EAGER: el tablero y el cobro leen total() fuera de una transacción (open-in-view apagado).
    @OneToMany(mappedBy = "orden", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @OrderBy("id")
    private List<OrdenLavadoServicio> servicios = new ArrayList<>();

    /** Cambia de estado solo si la transición está permitida. */
    public void cambiarEstado(EstadoOrdenLavado destino) {
        if (!estado.puedePasarA(destino)) {
            throw ServiceException.conflicto("TRANSICION_INVALIDA",
                    "La orden no puede pasar de " + estado + " a " + destino);
        }
        this.estado = destino;
    }

    public void agregarServicio(OrdenLavadoServicio servicio) {
        servicio.setOrden(this);
        servicios.add(servicio);
    }

    public BigDecimal total() {
        return servicios.stream()
                .map(OrdenLavadoServicio::getPrecioAplicado)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
