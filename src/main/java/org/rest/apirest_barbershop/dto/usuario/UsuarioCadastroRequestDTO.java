package org.rest.apirest_barbershop.dto.usuario;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "Dados para cadastro de cliente")
public record UsuarioCadastroRequestDTO(

        @Schema(example = "Maria Souza")
        @NotBlank(message = "Nome é obrigatório")
        @Size(max = 30, message = "O nome deve ter no máximo 30 caracteres")
        String nome,

        @Schema(example = "maria@email.com")
        @NotBlank(message = "O e-mail é obrigatório")
        @Email(message = "Email inválido")
        @Size(max = 40, message = "O e-mail deve ter no máximo 40 caracteres")
        String email,

        // 72 bytes e o limite do BCrypt: acima disso a senha seria silenciosamente truncada.
        @Schema(example = "senhaSegura123", minLength = 8, maxLength = 72)
        @NotBlank(message = "A senha é obrigatória")
        @Size(min = 8, max = 72, message = "A senha deve ter entre 8 e 72 caracteres")
        String senha
) {
}
