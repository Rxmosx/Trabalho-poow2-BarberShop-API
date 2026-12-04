package org.rest.apirest_barbershop.dto.configuracao;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

@Schema(description = "Configuracoes gerais da barbearia")
public record ConfiguracaoRequestDTO(

        @NotBlank(message = "O nome do estúdio é obrigatório")
        @Size(max = 255)
        String nomeEstudio,

        @Schema(example = "#1A1A1A")
        @NotBlank(message = "A cor principal é obrigatória")
        @Pattern(regexp = "^#([0-9a-fA-F]{3}|[0-9a-fA-F]{6}|[0-9a-fA-F]{8})$",
                message = "A cor deve estar no formato hexadecimal, ex.: #1A1A1A")
        String corPrincipal,

        @NotBlank(message = "A tipografia é obrigatória")
        @Size(max = 255)
        String tipografia,

        @NotBlank(message = "O e-mail público é obrigatório")
        @Email(message = "E-mail público inválido")
        @Size(max = 255)
        String emailPublico,

        @NotBlank(message = "O telefone é obrigatório")
        @Size(max = 255)
        String telefone,

        @NotNull(message = "O endereço é obrigatório")
        String endereco,

        @NotNull(message = "O instagram é obrigatório")
        @Size(max = 255)
        String instagram
) {
}
