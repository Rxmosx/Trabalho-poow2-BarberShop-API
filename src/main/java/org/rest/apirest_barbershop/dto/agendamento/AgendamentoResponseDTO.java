package org.rest.apirest_barbershop.dto.agendamento;

import io.swagger.v3.oas.annotations.media.Schema;
import org.rest.apirest_barbershop.model.Agendamento;

import java.time.LocalDateTime;
import java.util.UUID;

@Schema(description = "Agendamento de um servico")
public record AgendamentoResponseDTO(
        @Schema(description = "Mantido por compatibilidade; use uuid_agendamento nas chamadas",
                deprecated = true)
        Long id_agendamento,
        @Schema(description = "Identificador público, usado em /api/agendamentos/{uuid}")
        UUID uuid_agendamento,
        String nome_cliente,
        String nome_servico,
        String nome_profissional,
        LocalDateTime horario,
        @Schema(example = "Confirmado", allowableValues = {"Confirmado", "Concluido", "Cancelado"})
        String status,
        LocalDateTime data_criacao
) {

    public static AgendamentoResponseDTO fromEntity(Agendamento a) {
        return new AgendamentoResponseDTO(
                a.getIdAgenda(),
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
