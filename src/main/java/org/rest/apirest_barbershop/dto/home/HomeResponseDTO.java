package org.rest.apirest_barbershop.dto.home;

import org.rest.apirest_barbershop.dto.agendamento.AgendamentoResponseDTO;
import org.rest.apirest_barbershop.dto.profissional.ProfissionalResponseDTO;
import org.rest.apirest_barbershop.dto.servico.ServicoResponseDTO;
import org.rest.apirest_barbershop.dto.configuracao.ConfiguracaoResponseDTO;

import java.util.List;

public record HomeResponseDTO(
        ConfiguracaoResponseDTO configuracao,
        List<AgendamentoResponseDTO> meusAgendamentos,
        List<ServicoResponseDTO> servicos,
        List<ProfissionalResponseDTO> profissionais
) {
}
