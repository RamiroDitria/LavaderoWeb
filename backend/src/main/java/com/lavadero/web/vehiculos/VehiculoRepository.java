package com.lavadero.web.vehiculos;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface VehiculoRepository extends JpaRepository<Vehiculo, Long> {
    Optional<Vehiculo> findByLavaderoIdAndPatente(Long lavaderoId, String patente);
}
