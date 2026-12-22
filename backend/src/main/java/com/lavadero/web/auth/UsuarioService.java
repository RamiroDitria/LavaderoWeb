package com.lavadero.web.auth;

import com.lavadero.web.common.ServiceException;
import com.lavadero.web.common.TenantContext;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** ABM de usuarios (alta, roles, baja). Solo Dueño/Encargado. */
@Service
@RequiredArgsConstructor
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final TenantContext tenantContext;

    public List<Usuario> listar() {
        tenantContext.requerirRol(RolUsuario.DUENO, RolUsuario.ENCARGADO);
        return usuarioRepository.findByLavaderoId(tenantContext.lavaderoId());
    }

    @Transactional
    public Usuario crear(String username, String password, String nombre, RolUsuario rol) {
        tenantContext.requerirRol(RolUsuario.DUENO, RolUsuario.ENCARGADO);
        if (rol == null) {
            throw ServiceException.reglaNegocio("USUARIO_SIN_ROL", "Falta el rol");
        }
        String usernameLimpio = username == null ? null : username.trim();
        if (usernameLimpio == null || usernameLimpio.isBlank()) {
            throw ServiceException.reglaNegocio("USUARIO_SIN_USERNAME", "Falta el usuario");
        }
        if (usuarioRepository.findByUsername(usernameLimpio).isPresent()) {
            throw ServiceException.conflicto("USUARIO_DUPLICADO", "Ya existe el usuario " + usernameLimpio);
        }
        Usuario usuario = new Usuario();
        usuario.setLavaderoId(tenantContext.lavaderoId());
        usuario.setUsername(usernameLimpio);
        usuario.setPasswordHash(passwordEncoder.encode(password));
        usuario.setNombre(nombre);
        usuario.setRol(rol);
        usuario.setActivo(true);
        return usuarioRepository.save(usuario);
    }

    @Transactional
    public Usuario cambiarRol(Long id, RolUsuario rol) {
        tenantContext.requerirRol(RolUsuario.DUENO, RolUsuario.ENCARGADO);
        if (rol == null) {
            throw ServiceException.reglaNegocio("USUARIO_SIN_ROL", "Falta el rol");
        }
        Usuario usuario = obtener(id);
        if (usuario.getRol() == RolUsuario.DUENO && rol != RolUsuario.DUENO && esUltimoDuenoActivo(usuario)) {
            throw ServiceException.reglaNegocio("ULTIMO_DUENO", "Tiene que quedar al menos un dueño activo");
        }
        usuario.setRol(rol);
        return usuario;
    }

    @Transactional
    public void desactivar(Long id) {
        tenantContext.requerirRol(RolUsuario.DUENO, RolUsuario.ENCARGADO);
        Usuario usuario = obtener(id);
        if (usuario.getId().equals(tenantContext.usuarioId())) {
            throw ServiceException.reglaNegocio("AUTODESACTIVAR", "No podés desactivar tu propio usuario");
        }
        if (usuario.getRol() == RolUsuario.DUENO && esUltimoDuenoActivo(usuario)) {
            throw ServiceException.reglaNegocio("ULTIMO_DUENO", "Tiene que quedar al menos un dueño activo");
        }
        usuario.setActivo(false);
    }

    private boolean esUltimoDuenoActivo(Usuario usuario) {
        return usuario.isActivo() && usuarioRepository.findByLavaderoId(tenantContext.lavaderoId()).stream()
                .filter(u -> u.getRol() == RolUsuario.DUENO && u.isActivo())
                .count() <= 1;
    }

    private Usuario obtener(Long id) {
        Usuario usuario = usuarioRepository.findById(id)
                .orElseThrow(() -> ServiceException.noEncontrado("USUARIO_NO_ENCONTRADO", "No existe el usuario " + id));
        if (!usuario.getLavaderoId().equals(tenantContext.lavaderoId())) {
            throw ServiceException.noEncontrado("USUARIO_NO_ENCONTRADO", "No existe el usuario " + id);
        }
        return usuario;
    }
}
