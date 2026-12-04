package com.techlab.service;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.techlab.dto.AuthResponse;
import com.techlab.dto.LoginRequest;
import com.techlab.dto.RegistroRequest;
import com.techlab.exception.CredencialesInvalidasException;
import com.techlab.exception.EmailYaRegistradoException;
import com.techlab.model.Rol;
import com.techlab.model.Usuario;
import com.techlab.repository.UsuarioRepository;
import com.techlab.security.JwtService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AuthService {

    private static final String TIPO_TOKEN = "Bearer";

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    /** Crea una cuenta con rol USER y devuelve su token, así queda con la sesión iniciada. */
    @Transactional
    public AuthResponse registrar(RegistroRequest datos) {
        if (usuarioRepository.existsByEmail(datos.email())) {
            throw new EmailYaRegistradoException(datos.email());
        }
        Usuario usuario = new Usuario(datos.email(), passwordEncoder.encode(datos.password()), Rol.USER);
        return respuesta(usuarioRepository.save(usuario));
    }

    public AuthResponse login(LoginRequest datos) {
        Usuario usuario = usuarioRepository.findByEmail(datos.email())
                .filter(u -> passwordEncoder.matches(datos.password(), u.getPassword()))
                .orElseThrow(CredencialesInvalidasException::new);
        return respuesta(usuario);
    }

    private AuthResponse respuesta(Usuario usuario) {
        JwtService.TokenGenerado token = jwtService.generar(usuario.getEmail(), usuario.getRol());
        return new AuthResponse(token.token(), TIPO_TOKEN, token.vence(), usuario.getEmail(), usuario.getRol());
    }
}
