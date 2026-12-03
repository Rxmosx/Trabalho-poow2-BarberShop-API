package org.rest.apirest_barbershop.dto.funcionario;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "Dados para criar ou substituir um profissional")
public record FuncionarioRequestDTO(

        @Schema(example = "Carlos Silva")
        @NotBlank(message = "O nome é obrigatório")
        @Size(max = 30, message = "O nome deve ter no máximo 30 caracteres")
        String nome,

        @Schema(example = "Especialista em barba e cortes clássicos")
        @Size(max = 2000, message = "A descrição deve ter no máximo 2000 caracteres")
        String descricao
) {
}
