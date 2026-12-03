package org.rest.apirest_barbershop.dto.home;

import org.rest.apirest_barbershop.dto.agendamento.AgendamentoResponseDTO;
import org.rest.apirest_barbershop.dto.funcionario.FuncionarioResponseDTO;
import org.rest.apirest_barbershop.dto.servico.ServicoResponseDTO;
import org.rest.apirest_barbershop.dto.sistema.SistemaResponseDTO;

import java.util.List;

public record HomeResponseDTO(
        SistemaResponseDTO sistema,
        List<AgendamentoResponseDTO> meusAgendamentos,
        List<ServicoResponseDTO> servicos,
        List<FuncionarioResponseDTO> funcionarios
) {
}
