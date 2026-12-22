package com.lavadero.web.reportes;

import java.time.LocalDate;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReporteEnviadoRepository extends JpaRepository<ReporteEnviado, Long> {
    Optional<ReporteEnviado> findByLavaderoIdAndTipoAndFechaDesde(Long lavaderoId, TipoReporte tipo, LocalDate fechaDesde);
}
