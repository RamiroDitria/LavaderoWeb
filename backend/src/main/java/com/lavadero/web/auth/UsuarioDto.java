package com.lavadero.web.auth;

public record UsuarioDto(String username, String nombre, RolUsuario rol, String lavaderoNombre) {
}
