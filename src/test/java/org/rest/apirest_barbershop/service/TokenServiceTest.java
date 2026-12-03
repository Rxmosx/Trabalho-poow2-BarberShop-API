package org.rest.apirest_barbershop.service;

import com.auth0.jwt.JWT;
import com.auth0.jwt.algorithms.Algorithm;
import org.junit.jupiter.api.Test;
import org.rest.apirest_barbershop.model.Role;
import org.rest.apirest_barbershop.model.Usuario;
import org.rest.apirest_barbershop.security.SecurityProperties;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class TokenServiceTest {

    private static final String SEGREDO = "um-segredo-de-teste-com-mais-de-32-caracteres";

    private static TokenService servico(String segredo, Duration expiracao) {
        var token = new SecurityProperties.Token(segredo, expiracao, "API Barbershop");
        return new TokenService(new SecurityProperties(token, null, null));
    }

    private static Usuario usuario() {
        Usuario usuario = new Usuario("Maria", "maria@email.com", "hash", Role.CLIENTE);
        ReflectionTestUtils.setField(usuario, "uuid", UUID.randomUUID());
        return usuario;
    }

    @Test
    void tokenGeradoEValidadoEDevolveOEmailComoSubject() {
        TokenService tokenService = servico(SEGREDO, Duration.ofHours(1));

        String token = tokenService.gerarToken(usuario());

        assertThat(tokenService.validarToken(token)).contains("maria@email.com");
    }

    @Test
    void tokenExpiradoEInvalido() {
        TokenService tokenService = servico(SEGREDO, Duration.ofSeconds(-30));

        String token = tokenService.gerarToken(usuario());

        assertThat(tokenService.validarToken(token)).isEmpty();
    }

    @Test
    void tokenAssinadoComOutroSegredoEInvalido() {
        String token = servico("outro-segredo-completamente-diferente-123456", Duration.ofHours(1))
                .gerarToken(usuario());

        assertThat(servico(SEGREDO, Duration.ofHours(1)).validarToken(token)).isEmpty();
    }

    @Test
    void tokenDeOutroEmissorEInvalido() {
        String token = JWT.create()
                .withIssuer("outro-sistema")
                .withSubject("maria@email.com")
                .withExpiresAt(Instant.now().plusSeconds(3600))
                .sign(Algorithm.HMAC256(SEGREDO));

        assertThat(servico(SEGREDO, Duration.ofHours(1)).validarToken(token)).isEmpty();
    }

    @Test
    void lixoNaoEUmTokenValido() {
        assertThat(servico(SEGREDO, Duration.ofHours(1)).validarToken("isto.nao.e-um-jwt")).isEmpty();
    }
}
