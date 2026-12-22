package com.lavadero.web.auth;

import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/usuarios")
@RequiredArgsConstructor
public class UsuarioController {

    private final UsuarioService usuarioService;

    @GetMapping
    public List<UsuarioAdminDto> listar() {
        return usuarioService.listar().stream().map(UsuarioAdminDto::de).toList();
    }

    @PostMapping
    public UsuarioAdminDto crear(@Valid @RequestBody CrearUsuarioRequest body) {
        return UsuarioAdminDto.de(usuarioService.crear(body.username(), body.password(), body.nombre(), body.rol()));
    }

    @PutMapping("/{id}/rol")
    public UsuarioAdminDto cambiarRol(@PathVariable Long id, @RequestBody CambiarRolRequest body) {
        return UsuarioAdminDto.de(usuarioService.cambiarRol(id, body.rol()));
    }

    @DeleteMapping("/{id}")
    public void desactivar(@PathVariable Long id) {
        usuarioService.desactivar(id);
    }
}
