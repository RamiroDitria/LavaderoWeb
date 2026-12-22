package com.lavadero.web.ordenes;

import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OrdenLavadoRepository extends JpaRepository<OrdenLavado, Long> {
    List<OrdenLavado> findByLavaderoIdAndEstadoInOrderByFechaIngresoAsc(Long lavaderoId, List<EstadoOrdenLavado> estados);

    boolean existsByVehiculoIdAndEstadoNot(Long vehiculoId, EstadoOrdenLavado estado);

    long countByLavaderoIdAndFechaIngresoGreaterThanEqual(Long lavaderoId, LocalDateTime desde);

    long countByLavaderoIdAndFechaCobroGreaterThanEqual(Long lavaderoId, LocalDateTime desde);

    List<OrdenLavado> findByLavaderoIdAndFechaIngresoGreaterThanEqualAndFechaIngresoLessThanOrderByFechaIngresoDesc(
            Long lavaderoId, LocalDateTime desde, LocalDateTime hasta);

    List<OrdenLavado> findByLavaderoIdAndVehiculoIdAndFechaIngresoGreaterThanEqualAndFechaIngresoLessThanOrderByFechaIngresoDesc(
            Long lavaderoId, Long vehiculoId, LocalDateTime desde, LocalDateTime hasta);

    long countByLavaderoIdAndFechaIngresoGreaterThanEqualAndFechaIngresoLessThan(
            Long lavaderoId, LocalDateTime desde, LocalDateTime hasta);

    List<OrdenLavado> findByLavaderoIdAndFechaListoGreaterThanEqualAndFechaListoLessThan(
            Long lavaderoId, LocalDateTime desde, LocalDateTime hasta);

    List<OrdenLavado> findByLavaderoIdAndEstadoAndFechaCobroGreaterThanEqualAndFechaCobroLessThan(
            Long lavaderoId, EstadoOrdenLavado estado, LocalDateTime desde, LocalDateTime hasta);
}
