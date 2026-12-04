package org.rest.apirest_barbershop.dto.agendamento;

import io.swagger.v3.oas.annotations.media.Schema;
import org.rest.apirest_barbershop.model.Agendamento;

import java.time.LocalDateTime;
import java.util.UUID;

@Schema(description = "Agendamento de um servico")
public record AgendamentoResponseDTO(
        @Schema(description = "Mantido por compatibilidade; use uuidAgendamento nas chamadas",
                deprecated = true)
        Long idAgendamento,
        @Schema(description = "Identificador público, usado em /api/agendamentos/{uuid}")
        UUID uuidAgendamento,
        String nomeCliente,
        String nomeServico,
        String nomeProfissional,
        LocalDateTime horario,
        @Schema(example = "Confirmado", allowableValues = {"Confirmado", "Concluido", "Cancelado"})
        String status,
        LocalDateTime dataCriacao
) {
    public static AgendamentoResponseDTO fromEntity(Agendamento a) {
        return new AgendamentoResponseDTO(
                a.getIdAgendamento(),
                a.getUuid(),
                a.getCliente().getNome(),
                a.getServico().getNome(),
                a.getProfissional().getNome(),
                a.getHorario(),
                a.getStatus().getRotulo(),
                a.getDataCriacao()
        );
    }
}
