package com.lavadero.web.servicios;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ServicioRepository extends JpaRepository<Servicio, Long> {
    List<Servicio> findByLavaderoIdOrderByIdAsc(Long lavaderoId);

    List<Servicio> findByLavaderoIdAndActivoTrueOrderByIdAsc(Long lavaderoId);

    boolean existsByLavaderoIdAndNombre(Long lavaderoId, String nombre);

    boolean existsByLavaderoIdAndNombreAndIdNot(Long lavaderoId, String nombre, Long id);
}
