package org.rest.apirest_barbershop.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.rest.apirest_barbershop.model.Usuario;
import org.rest.apirest_barbershop.repository.UsuarioRepository;
import org.rest.apirest_barbershop.service.TokenService;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Optional;

/**
 * Le o JWT (cookie HttpOnly ou header Authorization: Bearer) e, se for valido e o usuario
 * estiver ativo, autentica a requisicao. Sem token valido a requisicao segue anonima e o
 * SecurityFilterChain decide se o recurso exige autenticacao.
 */
@RequiredArgsConstructor
public class SecurityFilter extends OncePerRequestFilter {

    private static final String PREFIXO_BEARER = "Bearer ";

    private final TokenService tokenService;
    private final UsuarioRepository usuarioRepository;
    private final AuthCookieService cookieService;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {

        recuperarToken(request)
                .flatMap(tokenService::validarToken)
                .flatMap(usuarioRepository::findByEmail)
                .filter(Usuario::isEnabled)
                .ifPresent(usuario -> SecurityContextHolder.getContext().setAuthentication(
                        new UsernamePasswordAuthenticationToken(usuario, null, usuario.getAuthorities())));

        filterChain.doFilter(request, response);
    }

    private Optional<String> recuperarToken(HttpServletRequest request) {
        String authorization = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (authorization != null && authorization.startsWith(PREFIXO_BEARER)) {
            return Optional.of(authorization.substring(PREFIXO_BEARER.length()));
        }
        if (request.getCookies() == null) {
            return Optional.empty();
        }
        for (Cookie cookie : request.getCookies()) {
            if (cookieService.nome().equals(cookie.getName())) {
                return Optional.of(cookie.getValue());
            }
        }
        return Optional.empty();
    }
}
