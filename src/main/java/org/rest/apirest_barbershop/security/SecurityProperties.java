package org.rest.apirest_barbershop.security;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;
import java.util.List;

@Validated
@ConfigurationProperties(prefix = "api.security")
public record SecurityProperties(
        @Valid Token token,
        @DefaultValue Cookie cookie,
        @DefaultValue Cors cors
) {

    public record Token(
            @NotBlank(message = "api.security.token.secret (JWT_SECRET) é obrigatório") String secret,
            @DefaultValue("8h") Duration expiration,
            @DefaultValue("API Barbershop") String issuer
    ) {
    }

    public record Cookie(
            @DefaultValue("token") String name,
            @DefaultValue("false") boolean secure,
            @DefaultValue("Strict") String sameSite
    ) {
    }

    public record Cors(@DefaultValue List<String> allowedOrigins) {
    }
}
