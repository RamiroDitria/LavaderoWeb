package com.lavadero.web.notificaciones;

import com.lavadero.web.auth.RolUsuario;
import com.lavadero.web.common.TenantContext;
import java.time.LocalDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/notificaciones")
@RequiredArgsConstructor
public class NotificacionController {

    private final ConfigWhatsappRepository configRepository;
    private final NotificacionService notificacionService;
    private final TenantContext tenantContext;

    @GetMapping
    public List<NotificacionDto> listar() {
        tenantContext.requerirRol(RolUsuario.DUENO, RolUsuario.ENCARGADO);
        return notificacionService.listarPorLavadero(tenantContext.lavaderoId()).stream()
                .limit(50)
                .map(NotificacionDto::de)
                .toList();
    }

    @GetMapping("/config")
    public ConfigWhatsappDto config() {
        tenantContext.requerirRol(RolUsuario.DUENO, RolUsuario.ENCARGADO);
        return ConfigWhatsappDto.de(obtenerOCrear());
    }

    @PutMapping("/config")
    @Transactional
    public ConfigWhatsappDto guardarConfig(@RequestBody GuardarConfigWhatsappRequest body) {
        tenantContext.requerirRol(RolUsuario.DUENO, RolUsuario.ENCARGADO);
        ConfigWhatsapp config = obtenerOCrear();
        if (body.habilitado() != null) {
            config.setHabilitado(body.habilitado());
        }
        // El token no se devuelve nunca al frontend, así que solo se pisa si mandan uno nuevo.
        if (body.token() != null && !body.token().isBlank()) {
            config.setToken(body.token().trim());
        }
        if (body.phoneNumberId() != null) {
            config.setPhoneNumberId(body.phoneNumberId().isBlank() ? null : body.phoneNumberId().trim());
        }
        if (body.plantilla() != null && !body.plantilla().isBlank()) {
            config.setPlantilla(body.plantilla().trim());
        }
        if (body.idioma() != null && !body.idioma().isBlank()) {
            config.setIdioma(body.idioma().trim());
        }
        return ConfigWhatsappDto.de(configRepository.save(config));
    }

    private ConfigWhatsapp obtenerOCrear() {
        return configRepository.findById(tenantContext.lavaderoId()).orElseGet(() -> {
            ConfigWhatsapp config = new ConfigWhatsapp();
            config.setLavaderoId(tenantContext.lavaderoId());
            return config;
        });
    }

    /** El token nunca sale del backend: solo se informa si ya hay uno cargado. */
    public record ConfigWhatsappDto(boolean habilitado, boolean tokenCargado, String phoneNumberId, String plantilla,
                                    String idioma, boolean listoParaEnviar) {

        static ConfigWhatsappDto de(ConfigWhatsapp config) {
            return new ConfigWhatsappDto(config.isHabilitado(),
                    config.getToken() != null && !config.getToken().isBlank(),
                    config.getPhoneNumberId(), config.getPlantilla(), config.getIdioma(), config.estaConfigurado());
        }
    }

    public record GuardarConfigWhatsappRequest(Boolean habilitado, String token, String phoneNumberId, String plantilla,
                                               String idioma) {
    }

    public record NotificacionDto(Long id, Long ordenId, String telefono, String nombreCliente,
                                  EstadoNotificacion estado, int intentos, String ultimoError,
                                  LocalDateTime fechaCreacion, LocalDateTime fechaEnvio) {

        static NotificacionDto de(Notificacion n) {
            return new NotificacionDto(n.getId(), n.getOrdenId(), n.getTelefono(), n.getNombreCliente(), n.getEstado(),
                    n.getIntentos(), n.getUltimoError(), n.getFechaCreacion(), n.getFechaEnvio());
        }
    }
}
