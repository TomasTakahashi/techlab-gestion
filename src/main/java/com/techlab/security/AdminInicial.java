package com.techlab.security;

import java.util.Locale;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.techlab.model.Rol;
import com.techlab.model.Usuario;
import com.techlab.repository.UsuarioRepository;

import lombok.extern.slf4j.Slf4j;

/**
 * Crea el usuario administrador al iniciar la aplicación, si todavía no existe. Así hay un
 * ADMIN desde el primer arranque sin tocar la base a mano. El email y la contraseña se
 * configuran con las variables ADMIN_EMAIL y ADMIN_PASSWORD. Si el usuario ya existe, no se
 * modifica (tampoco su contraseña).
 */
@Slf4j
@Component
public class AdminInicial implements ApplicationRunner {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final String email;
    private final String password;

    public AdminInicial(UsuarioRepository usuarioRepository, PasswordEncoder passwordEncoder,
            @Value("${app.admin.email}") String email, @Value("${app.admin.password}") String password) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
        this.email = email.strip().toLowerCase(Locale.ROOT);
        this.password = password;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (usuarioRepository.existsByEmail(email)) {
            return;
        }
        usuarioRepository.save(new Usuario(email, passwordEncoder.encode(password), Rol.ADMIN));
        log.info("Se creó el usuario administrador {}", email);
    }
}
