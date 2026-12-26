package com.lavadero.web.auth;

import com.lavadero.web.common.ServiceException;
import com.lavadero.web.common.TenantContext;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * ABM de usuarios: alta, edición, cambio de contraseña y baja.
 *
 * <p><b>Solo el Dueño.</b> Quien gestiona usuarios puede darse a sí mismo cualquier permiso del
 * sistema, así que es una atribución del dueño del negocio y no se delega: un Encargado que
 * pudiera crear usuarios podría crearse un segundo Dueño y quedarse con el lavadero.
 */
@Service
@RequiredArgsConstructor
public class UsuarioService {

    private static final int LARGO_MINIMO_PASSWORD = 8;

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final TenantContext tenantContext;

    public List<Usuario> listar() {
        tenantContext.requerirRol(RolUsuario.DUENO);
        return usuarioRepository.findByLavaderoId(tenantContext.lavaderoId());
    }

    @Transactional
    public Usuario crear(String username, String password, String nombre, RolUsuario rol) {
        tenantContext.requerirRol(RolUsuario.DUENO);
        if (rol == null) {
            throw ServiceException.reglaNegocio("USUARIO_SIN_ROL", "Falta el rol");
        }
        String usernameLimpio = username == null ? null : username.trim();
        if (usernameLimpio == null || usernameLimpio.isBlank()) {
            throw ServiceException.reglaNegocio("USUARIO_SIN_USERNAME", "Falta el usuario");
        }
        validarPassword(password);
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

    /**
     * Edita nombre, rol y estado. Los parámetros en null no se tocan, así que sirve tanto para
     * cambiar una sola cosa como para varias de una.
     *
     * <p>El username no se puede cambiar: es con lo que la gente entra y queda registrado como
     * autor en las órdenes del historial (`operador_registro`, `encargado_cobro`), que guardan el
     * texto y no una clave foránea. Cambiarlo haría que el historial atribuyera trabajo a alguien
     * que ya no existe con ese nombre.
     */
    @Transactional
    public Usuario editar(Long id, String nombre, RolUsuario rol, Boolean activo) {
        tenantContext.requerirRol(RolUsuario.DUENO);
        Usuario usuario = obtener(id);
        boolean propio = usuario.getId().equals(tenantContext.usuarioId());

        if (nombre != null && !nombre.isBlank()) {
            usuario.setNombre(nombre.trim());
        }

        if (rol != null && rol != usuario.getRol()) {
            if (propio) {
                throw ServiceException.reglaNegocio("AUTOCAMBIO_ROL",
                        "No podés cambiarte el rol a vos mismo");
            }
            if (usuario.getRol() == RolUsuario.DUENO && esUltimoDuenoActivo(usuario)) {
                throw ServiceException.reglaNegocio("ULTIMO_DUENO", "Tiene que quedar al menos un dueño activo");
            }
            usuario.setRol(rol);
        }

        if (activo != null && activo != usuario.isActivo()) {
            if (!activo) {
                validarQueSePuedeDesactivar(usuario, propio);
            }
            usuario.setActivo(activo);
        }

        return usuario;
    }

    /**
     * El dueño le pone una contraseña nueva a cualquier usuario, incluido él mismo. No se pide la
     * anterior: el caso real es "un empleado se la olvidó" y el dueño obviamente no la sabe.
     */
    @Transactional
    public void cambiarPassword(Long id, String password) {
        tenantContext.requerirRol(RolUsuario.DUENO);
        validarPassword(password);
        Usuario usuario = obtener(id);
        usuario.setPasswordHash(passwordEncoder.encode(password));
    }

    @Transactional
    public void desactivar(Long id) {
        tenantContext.requerirRol(RolUsuario.DUENO);
        Usuario usuario = obtener(id);
        validarQueSePuedeDesactivar(usuario, usuario.getId().equals(tenantContext.usuarioId()));
        usuario.setActivo(false);
    }

    private void validarQueSePuedeDesactivar(Usuario usuario, boolean propio) {
        if (propio) {
            throw ServiceException.reglaNegocio("AUTODESACTIVAR", "No podés desactivar tu propio usuario");
        }
        if (usuario.getRol() == RolUsuario.DUENO && esUltimoDuenoActivo(usuario)) {
            throw ServiceException.reglaNegocio("ULTIMO_DUENO", "Tiene que quedar al menos un dueño activo");
        }
    }

    private void validarPassword(String password) {
        if (password == null || password.length() < LARGO_MINIMO_PASSWORD) {
            throw ServiceException.reglaNegocio("PASSWORD_CORTA",
                    "La contraseña tiene que tener al menos " + LARGO_MINIMO_PASSWORD + " caracteres");
        }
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
