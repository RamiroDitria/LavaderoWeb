package com.lavadero.web.auth;

import jakarta.validation.constraints.NotBlank;

public record CrearUsuarioRequest(@NotBlank String username, @NotBlank String password, @NotBlank String nombre, RolUsuario rol) {
}
