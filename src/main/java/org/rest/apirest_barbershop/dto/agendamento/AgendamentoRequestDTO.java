package org.rest.apirest_barbershop.dto.agendamento;

import com.fasterxml.jackson.annotation.JsonAlias;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;

/**
 * O cliente nunca vem no corpo: e sempre o usuario autenticado. Se o front antigo
 * ainda enviar {@code uuid}, o campo e ignorado. Os componentes usam snake_case de proposito:
 * assim as mensagens de validacao apontam para o nome do campo que o cliente enviou.
 */
@Schema(description = "Dados para agendar um servico")
public record AgendamentoRequestDTO(

        @NotNull(message = "O serviço é obrigatório")
        Long id_servico,

        // "id_profissioanl" (com erro de digitação) foi o nome historico do campo; segue aceito.
        @JsonAlias("id_profissioanl")
        @NotNull(message = "O profissional é obrigatório")
        Long id_profissional,

        @Schema(example = "2030-01-15T14:30:00")
        @NotNull(message = "O horário é obrigatório")
        LocalDateTime horario
) {
}
