package org.rest.apirest_barbershop.service;

import com.auth0.jwt.JWT;
import com.auth0.jwt.JWTVerifier;
import com.auth0.jwt.algorithms.Algorithm;
import com.auth0.jwt.exceptions.JWTCreationException;
import com.auth0.jwt.exceptions.JWTVerificationException;
import org.rest.apirest_barbershop.model.Usuario;
import org.rest.apirest_barbershop.security.SecurityProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Optional;


@Service
public class TokenService {

    private static final Logger log = LoggerFactory.getLogger(TokenService.class);
    private static final int TAMANHO_MINIMO_SEGREDO = 32;

    private final SecurityProperties.Token config;
    private final Algorithm algoritmo;
    private final JWTVerifier verificador;

    public TokenService(SecurityProperties properties) {
        this.config = properties.token();
        if (config.secret().length() < TAMANHO_MINIMO_SEGREDO) {
            log.warn("JWT_SECRET tem menos de {} caracteres",
                    TAMANHO_MINIMO_SEGREDO);
        }

        this.algoritmo = Algorithm.HMAC256(config.secret());
        this.verificador = JWT.require(algoritmo).withIssuer(config.issuer()).build();
    }

    public String gerarToken(Usuario usuario) {
        try {
            return JWT.create()
                    .withIssuer(config.issuer())
                    .withSubject(usuario.getEmail())
                    .withClaim("uuid", usuario.getUuid().toString())
                    .withExpiresAt(Instant.now().plus(config.expiration()))
                    .sign(algoritmo);

        } catch (JWTCreationException exception) {
            throw new IllegalStateException("Erro ao gerar token JWT", exception);
        }
    }

    
    public Optional<String> validarToken(String tokenJWT) {
        try {
            return Optional.ofNullable(verificador.verify(tokenJWT).getSubject());
        } catch (JWTVerificationException exception) {
            return Optional.empty();
        }
    }
}
