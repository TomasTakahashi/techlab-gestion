package com.techlab.security;

import org.springframework.security.core.userdetails.UserDetails;

/**
 * El usuario que hace la petición: su email y si es ADMIN. Los controllers lo arman a partir
 * del usuario autenticado y se lo pasan al servicio, que no depende de Spring Security.
 */
public record UsuarioActual(String email, boolean admin) {

    private static final String AUTORIDAD_ADMIN = "ROLE_ADMIN";

    public static UsuarioActual desde(UserDetails usuario) {
        boolean admin = usuario.getAuthorities().stream()
                .anyMatch(autoridad -> AUTORIDAD_ADMIN.equals(autoridad.getAuthority()));
        return new UsuarioActual(usuario.getUsername(), admin);
    }
}
