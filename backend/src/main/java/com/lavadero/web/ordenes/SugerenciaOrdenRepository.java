package com.lavadero.web.ordenes;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SugerenciaOrdenRepository extends JpaRepository<SugerenciaOrden, Long> {
    List<SugerenciaOrden> findByOrdenLavaderoIdAndEstadoOrderByFechaAsc(Long lavaderoId, EstadoSugerencia estado);

    List<SugerenciaOrden> findByOrdenIdAndEstado(Long ordenId, EstadoSugerencia estado);

    boolean existsByOrdenIdAndTipoAndEstado(Long ordenId, TipoSugerencia tipo, EstadoSugerencia estado);

    List<SugerenciaOrden> findByOrdenId(Long ordenId);
}
