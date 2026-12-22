package com.lavadero.web.notificaciones;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NotificacionRepository extends JpaRepository<Notificacion, Long> {
    List<Notificacion> findByOrdenIdOrderByFechaCreacionDesc(Long ordenId);

    List<Notificacion> findByEstado(EstadoNotificacion estado);

    List<Notificacion> findByLavaderoIdOrderByFechaCreacionDesc(Long lavaderoId);
}
