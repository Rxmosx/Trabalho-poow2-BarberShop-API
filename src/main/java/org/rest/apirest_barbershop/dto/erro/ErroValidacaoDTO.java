package org.rest.apirest_barbershop.dto.erro;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;
import java.util.Map;

@Schema(description = "Erro 400 de validação, com a mensagem de cada campo inválido")
public record ErroValidacaoDTO(
        @Schema(example = "400") int status,
        @Schema(example = "Erro de validacao") String erro,
        @Schema(example = "{\"valor\": \"O valor deve ser maior que zero\"}") Map<String, String> campos,
        String path,
        LocalDateTime timestamp
) {
}
