package com.lavadero.web.common;

import com.lavadero.web.auth.RolUsuario;
import com.lavadero.web.auth.UsuarioPrincipal;
import java.util.Set;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.context.annotation.RequestScope;

/**
 * Resuelve el lavadero y el usuario de la request actual a partir de la sesión autenticada.
 * Todo repositorio/consulta de un paquete de negocio tiene que filtrar por
 * {@link #lavaderoId()} — nunca se expone un método que devuelva datos de todos los lavaderos
 * salvo que sea explícitamente para un admin de la plataforma (Etapa 2).
 */
@Component
@RequestScope
public class TenantContext {

    private UsuarioPrincipal principalActual() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof UsuarioPrincipal principal)) {
            throw ServiceException.prohibido("SIN_SESION", "No hay ningún usuario logueado");
        }
        return principal;
    }

    public Long lavaderoId() {
        return principalActual().getLavaderoId();
    }

    public Long usuarioId() {
        return principalActual().getUsuarioId();
    }

    public String username() {
        return principalActual().getUsername();
    }

    public RolUsuario rol() {
        return principalActual().getRol();
    }

    public void requerirRol(RolUsuario... roles) {
        RolUsuario actual = rol();
        if (Set.of(roles).stream().noneMatch(rol -> rol == actual)) {
            throw ServiceException.prohibido("ROL_INSUFICIENTE",
                    "Esta acción requiere uno de los roles: " + Set.of(roles));
        }
    }
}
