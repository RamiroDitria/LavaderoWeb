package com.lavadero.web.reportes;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ConfigReporteRepository extends JpaRepository<ConfigReporte, Long> {
    List<ConfigReporte> findByHoraCierre(int horaCierre);
}
