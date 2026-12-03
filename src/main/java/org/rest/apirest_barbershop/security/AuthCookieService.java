package org.rest.apirest_barbershop.security;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

/** Monta o cookie HttpOnly que carrega o JWT. Fica fora do TokenService: cookie e detalhe de HTTP. */
@Component
@RequiredArgsConstructor
public class AuthCookieService {

    private final SecurityProperties properties;

    public ResponseCookie criar(String token) {
        return base(token)
                .maxAge(properties.token().expiration())
                .build();
    }

    public ResponseCookie expirar() {
        return base("")
                .maxAge(0)
                .build();
    }

    public String nome() {
        return properties.cookie().name();
    }

    private ResponseCookie.ResponseCookieBuilder base(String valor) {
        SecurityProperties.Cookie cookie = properties.cookie();
        return ResponseCookie.from(cookie.name(), valor)
                .httpOnly(true)
                .secure(cookie.secure())
                .sameSite(cookie.sameSite())
                .path("/");
    }
}
