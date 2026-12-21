package com.lavadero.web.auth;

import com.lavadero.web.lavaderos.Lavadero;
import com.lavadero.web.lavaderos.LavaderoRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Crea un lavadero y un usuario de prueba la primera vez que se arranca en desarrollo, para poder
 * loguearse sin tener que armar el alta de lavaderos (eso es Etapa 2 del PLAN.md).
 */
@Component
@Profile("!test")
@RequiredArgsConstructor
@Slf4j
public class DevDataSeeder implements CommandLineRunner {

    private final UsuarioRepository usuarioRepository;
    private final LavaderoRepository lavaderoRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public void run(String... args) {
        if (usuarioRepository.count() > 0) {
            return;
        }

        Lavadero lavadero = new Lavadero();
        lavadero.setNombre("Lavadero Demo");
        lavadero = lavaderoRepository.save(lavadero);

        Usuario usuario = new Usuario();
        usuario.setLavaderoId(lavadero.getId());
        usuario.setUsername("admin");
        usuario.setPasswordHash(passwordEncoder.encode("admin123"));
        usuario.setNombre("Administrador");
        usuario.setRol(RolUsuario.DUENO);
        usuario.setActivo(true);
        usuarioRepository.save(usuario);

        log.info("Usuario de prueba creado -> usuario: admin, contraseña: admin123");
    }
}
