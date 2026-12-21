package com.lavadero.web.servicios;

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
@RequestMapping("/api/servicios")
@RequiredArgsConstructor
public class ServicioController {

    private final ServicioService servicioService;

    @GetMapping
    public List<ServicioDto> listar() {
        return servicioService.listar().stream().map(ServicioDto::de).toList();
    }

    @PostMapping
    public ServicioDto crear(@Valid @RequestBody GuardarServicioRequest body) {
        return ServicioDto.de(servicioService.crear(body.nombre(), body.precios()));
    }

    @PutMapping("/{id}")
    public ServicioDto editar(@PathVariable Long id, @Valid @RequestBody GuardarServicioRequest body) {
        return ServicioDto.de(servicioService.editar(id, body.nombre(), body.precios()));
    }

    @DeleteMapping("/{id}")
    public ServicioDto desactivar(@PathVariable Long id) {
        return ServicioDto.de(servicioService.desactivar(id));
    }
}
