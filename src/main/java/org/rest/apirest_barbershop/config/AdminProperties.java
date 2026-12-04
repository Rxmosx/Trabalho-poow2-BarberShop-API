package org.rest.apirest_barbershop.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/** Credenciais do primeiro ADMIN (ADMIN_NOME, ADMIN_EMAIL, ADMIN_PASSWORD). Vazias = nao criar. */
@ConfigurationProperties(prefix = "app.admin")
public record AdminProperties(
        @DefaultValue("Administrador") String nome,
        @DefaultValue("") String email,
        @DefaultValue("") String password
) {
    public boolean configurado() {
        return !email.isBlank() && !password.isBlank();
    }
}
