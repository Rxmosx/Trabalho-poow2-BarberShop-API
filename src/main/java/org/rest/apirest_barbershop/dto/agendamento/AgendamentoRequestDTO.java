package org.rest.apirest_barbershop.dto.agendamento;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;

/** O cliente nunca vem no corpo: e sempre o usuario autenticado. */
@Schema(description = "Dados para agendar um servico")
public record AgendamentoRequestDTO(
        @NotNull(message = "O serviço é obrigatório")
        Long idServico,
        @NotNull(message = "O profissional é obrigatório")
        Long idProfissional,
        @Schema(example = "2030-01-15T14:30:00")
        @NotNull(message = "O horário é obrigatório")
        LocalDateTime horario
) {
}
