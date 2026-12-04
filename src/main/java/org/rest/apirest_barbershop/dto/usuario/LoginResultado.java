package org.rest.apirest_barbershop.dto.usuario;

/** Resultado interno do login: o token vai para o cookie e so o usuario sai no corpo da resposta. */
public record LoginResultado(String token, UsuarioResponseDTO usuario) {
}
