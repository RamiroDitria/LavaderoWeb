package com.lavadero.web.reportes;

import com.lavadero.web.auth.RolUsuario;
import com.lavadero.web.common.ServiceException;
import com.lavadero.web.common.TenantContext;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ConfigReporteService {

    private final ConfigReporteRepository repository;
    private final TenantContext tenantContext;

    public ConfigReporte obtener() {
        tenantContext.requerirRol(RolUsuario.DUENO, RolUsuario.ENCARGADO);
        return obtenerOCrear(tenantContext.lavaderoId());
    }

    @Transactional
    public ConfigReporte guardar(GuardarConfigRequest body) {
        tenantContext.requerirRol(RolUsuario.DUENO, RolUsuario.ENCARGADO);
        if (body.horaCierre() != null && (body.horaCierre() < 0 || body.horaCierre() > 23)) {
            throw ServiceException.reglaNegocio("HORA_INVALIDA", "La hora de cierre tiene que estar entre 0 y 23");
        }
        ConfigReporte config = obtenerOCrear(tenantContext.lavaderoId());
        if (body.mailDestino() != null) {
            config.setMailDestino(body.mailDestino().isBlank() ? null : body.mailDestino().trim());
        }
        if (body.horaCierre() != null) {
            config.setHoraCierre(body.horaCierre());
        }
        if (body.diarioHabilitado() != null) {
            config.setDiarioHabilitado(body.diarioHabilitado());
        }
        if (body.semanalHabilitado() != null) {
            config.setSemanalHabilitado(body.semanalHabilitado());
        }
        return repository.save(config);
    }

    private ConfigReporte obtenerOCrear(Long lavaderoId) {
        return repository.findById(lavaderoId).orElseGet(() -> {
            ConfigReporte config = new ConfigReporte();
            config.setLavaderoId(lavaderoId);
            return config;
        });
    }
}
