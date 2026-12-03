package org.rest.apirest_barbershop.dto.usuario;

public record LoginResponseDTO(
        String token,
        String tipo,
        UsuarioResponseDTO usuario
) {
    public LoginResponseDTO(String token, UsuarioResponseDTO usuario) {
        this(token, "Bearer", usuario);
    }
}
