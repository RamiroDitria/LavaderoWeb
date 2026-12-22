package com.lavadero.web.auth;

public record UsuarioAdminDto(Long id, String username, String nombre, RolUsuario rol, boolean activo) {

    public static UsuarioAdminDto de(Usuario usuario) {
        return new UsuarioAdminDto(usuario.getId(), usuario.getUsername(), usuario.getNombre(), usuario.getRol(),
                usuario.isActivo());
    }
}
