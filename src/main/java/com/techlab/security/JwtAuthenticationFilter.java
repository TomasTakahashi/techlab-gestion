package com.techlab.security;

import java.io.IOException;

import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.web.filter.OncePerRequestFilter;

import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;

/**
 * Lee el header "Authorization: Bearer <token>" de cada petición. Si el token es válido,
 * deja al usuario autenticado para esa petición. Si no hay token o no es válido, la petición
 * sigue como anónima: los endpoints públicos responden igual y los protegidos devuelven 401
 * (con el motivo que se guarda en un atributo de la petición).
 *
 * <p>No es un @Component a propósito: Spring Boot registraría cualquier Filter que sea un bean
 * como filtro general de la aplicación, y se ejecutaría además fuera de Spring Security.
 */
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    static final String ATRIBUTO_ERROR = JwtAuthenticationFilter.class.getName() + ".error";

    private static final String PREFIJO = "Bearer ";

    private final JwtService jwtService;
    private final UserDetailsService userDetailsService;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String encabezado = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (encabezado != null && encabezado.startsWith(PREFIJO)) {
            autenticar(encabezado.substring(PREFIJO.length()).strip(), request);
        }
        chain.doFilter(request, response);
    }

    private void autenticar(String token, HttpServletRequest request) {
        try {
            String email = jwtService.validarYObtenerEmail(token);
            // Se busca el usuario en la base para que un usuario borrado o con otro rol
            // no siga entrando con un token viejo.
            UserDetails usuario = userDetailsService.loadUserByUsername(email);
            UsernamePasswordAuthenticationToken autenticacion = UsernamePasswordAuthenticationToken
                    .authenticated(usuario, null, usuario.getAuthorities());
            autenticacion.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
            SecurityContext contexto = SecurityContextHolder.createEmptyContext();
            contexto.setAuthentication(autenticacion);
            SecurityContextHolder.setContext(contexto);
        } catch (ExpiredJwtException e) {
            request.setAttribute(ATRIBUTO_ERROR, "El token venció. Iniciá sesión de nuevo.");
        } catch (JwtException | IllegalArgumentException e) {
            request.setAttribute(ATRIBUTO_ERROR, "El token no es válido.");
        } catch (UsernameNotFoundException e) {
            request.setAttribute(ATRIBUTO_ERROR, "El usuario del token ya no existe.");
        }
    }
}
