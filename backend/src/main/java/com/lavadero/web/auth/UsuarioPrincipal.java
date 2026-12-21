package com.lavadero.web.auth;

import java.util.Collection;
import java.util.List;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

public class UsuarioPrincipal implements UserDetails {

    private final Long usuarioId;
    private final Long lavaderoId;
    private final String username;
    private final String passwordHash;
    private final String nombre;
    private final RolUsuario rol;
    private final boolean activo;

    public UsuarioPrincipal(Usuario usuario) {
        this.usuarioId = usuario.getId();
        this.lavaderoId = usuario.getLavaderoId();
        this.username = usuario.getUsername();
        this.passwordHash = usuario.getPasswordHash();
        this.nombre = usuario.getNombre();
        this.rol = usuario.getRol();
        this.activo = usuario.isActivo();
    }

    public Long getUsuarioId() {
        return usuarioId;
    }

    public Long getLavaderoId() {
        return lavaderoId;
    }

    public String getNombre() {
        return nombre;
    }

    public RolUsuario getRol() {
        return rol;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + rol.name()));
    }

    @Override
    public String getPassword() {
        return passwordHash;
    }

    @Override
    public String getUsername() {
        return username;
    }

    @Override
    public boolean isEnabled() {
        return activo;
    }
}
