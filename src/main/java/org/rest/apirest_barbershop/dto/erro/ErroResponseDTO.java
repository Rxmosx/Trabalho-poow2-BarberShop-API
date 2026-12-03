package org.rest.apirest_barbershop.dto.erro;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

@Schema(description = "Formato padrão de erro da API")
public record ErroResponseDTO(
        @Schema(example = "404") int status,
        @Schema(example = "Not Found") String erro,
        @Schema(example = "Serviço não encontrado com ID: 99") String message,
        @Schema(example = "/api/servicos/99") String path,
        LocalDateTime timestamp
) {
}
