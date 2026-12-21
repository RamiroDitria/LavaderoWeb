package com.lavadero.web.servicios;

import com.lavadero.web.common.ServiceException;
import com.lavadero.web.vehiculos.TipoVehiculo;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.MapKeyColumn;
import jakarta.persistence.MapKeyEnumerated;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.EnumMap;
import java.util.Map;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "servicios")
@Getter
@Setter
@NoArgsConstructor
public class Servicio {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "lavadero_id", nullable = false)
    private Long lavaderoId;

    @Column(nullable = false, length = 40)
    private String nombre;

    @Column(nullable = false)
    private boolean activo = true;

    /**
     * Precio de este servicio según el tipo de vehículo (auto/camioneta/moto). EAGER porque la
     * UI lo lee fuera de una transacción (open-in-view está apagado).
     */
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "servicio_precios", joinColumns = @JoinColumn(name = "servicio_id"))
    @MapKeyEnumerated(EnumType.STRING)
    @MapKeyColumn(name = "tipo_vehiculo", length = 20)
    @Column(name = "precio", nullable = false, precision = 10, scale = 2)
    private Map<TipoVehiculo, BigDecimal> precios = new EnumMap<>(TipoVehiculo.class);

    public BigDecimal precioPara(TipoVehiculo tipo) {
        BigDecimal precio = precios.get(tipo);
        if (precio == null) {
            throw ServiceException.reglaNegocio("PRECIO_NO_DEFINIDO",
                    "El servicio " + nombre + " no tiene precio definido para " + tipo);
        }
        return precio;
    }
}
