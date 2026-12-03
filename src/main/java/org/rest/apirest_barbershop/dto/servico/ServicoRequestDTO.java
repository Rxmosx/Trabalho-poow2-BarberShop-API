package org.rest.apirest_barbershop.dto.servico;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;

@Schema(description = "Dados para criar ou substituir um servico")
public record ServicoRequestDTO(

        @Schema(example = "Corte degradê")
        @NotBlank(message = "O nome é obrigatório")
        @Size(max = 30, message = "O nome deve ter no máximo 30 caracteres")
        String nome,

        @Schema(example = "Corte na máquina com acabamento na navalha")
        @Size(max = 1000, message = "A descrição deve ter no máximo 1000 caracteres")
        String descricao,

        @Schema(example = "45.00")
        @NotNull(message = "O valor é obrigatório")
        @Positive(message = "O valor deve ser maior que zero")
        @Digits(integer = 8, fraction = 2, message = "O valor aceita no máximo 2 casas decimais")
        BigDecimal valor,

        @Schema(description = "Duração em minutos", example = "30")
        @NotNull(message = "A duração é obrigatória")
        @Min(value = 5, message = "A duração mínima é de 5 minutos")
        @Max(value = 480, message = "A duração máxima é de 480 minutos")
        Integer duracao
) {
}
