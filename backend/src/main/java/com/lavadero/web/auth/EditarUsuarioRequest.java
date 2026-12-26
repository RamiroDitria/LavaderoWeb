package com.lavadero.web.auth;

/** Campos opcionales: lo que venga en null no se modifica. */
public record EditarUsuarioRequest(String nombre, RolUsuario rol, Boolean activo) {
}
