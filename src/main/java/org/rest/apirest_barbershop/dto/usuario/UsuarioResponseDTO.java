package org.rest.apirest_barbershop.dto.usuario;

import io.swagger.v3.oas.annotations.media.Schema;
import org.rest.apirest_barbershop.model.Usuario;

import java.util.UUID;

@Schema(description = "Usuario do sistema")
public record UsuarioResponseDTO(
        UUID uuid,
        String nome,
        String email,
        boolean ativo,
        @Schema(description = "Atendimentos concluidos; preenchido apenas na listagem de clientes do admin")
        long totalServicos
) {

    public static UsuarioResponseDTO fromEntity(Usuario u) {
        return new UsuarioResponseDTO(u.getUuid(), u.getNome(), u.getEmail(), u.isAtivo(), 0);
    }
}
