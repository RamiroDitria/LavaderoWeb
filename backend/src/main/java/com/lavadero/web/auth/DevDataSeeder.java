package com.lavadero.web.auth;

import com.lavadero.web.lavaderos.Lavadero;
import com.lavadero.web.lavaderos.LavaderoRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Crea el lavadero y el usuario dueño la primera vez que arranca, para poder entrar. Solo corre si
 * la base está vacía: no pisa nada. Las credenciales salen de {@code seed.*} (variables de
 * entorno), así que en producción se pasa una contraseña propia.
 */
@Component
@Profile("!test")
@Slf4j
public class DevDataSeeder implements CommandLineRunner {

    private static final String PASSWORD_POR_DEFECTO = "admin123";

    private final UsuarioRepository usuarioRepository;
    private final LavaderoRepository lavaderoRepository;
    private final PasswordEncoder passwordEncoder;
    private final String usuarioAdmin;
    private final String passwordAdmin;
    private final String nombreLavadero;

    public DevDataSeeder(UsuarioRepository usuarioRepository, LavaderoRepository lavaderoRepository,
                         PasswordEncoder passwordEncoder,
                         @Value("${seed.admin-usuario:admin}") String usuarioAdmin,
                         @Value("${seed.admin-password:admin123}") String passwordAdmin,
                         @Value("${seed.lavadero:Lavadero Demo}") String nombreLavadero) {
        this.usuarioRepository = usuarioRepository;
        this.lavaderoRepository = lavaderoRepository;
        this.passwordEncoder = passwordEncoder;
        this.usuarioAdmin = usuarioAdmin;
        this.passwordAdmin = passwordAdmin;
        this.nombreLavadero = nombreLavadero;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (usuarioRepository.count() > 0) {
            return;
        }

        Lavadero lavadero = new Lavadero();
        lavadero.setNombre(nombreLavadero);
        lavadero = lavaderoRepository.save(lavadero);

        Usuario usuario = new Usuario();
        usuario.setLavaderoId(lavadero.getId());
        usuario.setUsername(usuarioAdmin);
        usuario.setPasswordHash(passwordEncoder.encode(passwordAdmin));
        usuario.setNombre("Administrador");
        usuario.setRol(RolUsuario.DUENO);
        usuario.setActivo(true);
        usuarioRepository.save(usuario);

        if (PASSWORD_POR_DEFECTO.equals(passwordAdmin)) {
            log.warn("""
                    ====================================================================
                    Usuario inicial creado con la contraseña POR DEFECTO ("{}" / "{}").
                    Sirve para desarrollo. Si esto es producción, cambiala YA desde
                    Usuarios, o arrancá con la variable de entorno ADMIN_PASSWORD.
                    ====================================================================""",
                    usuarioAdmin, PASSWORD_POR_DEFECTO);
        } else {
            log.info("Usuario inicial creado: {}", usuarioAdmin);
        }
    }
}
