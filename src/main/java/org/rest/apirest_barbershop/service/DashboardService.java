package org.rest.apirest_barbershop.service;

import lombok.RequiredArgsConstructor;
import org.rest.apirest_barbershop.dto.dashboard.DashboardResponseDTO;
import org.rest.apirest_barbershop.dto.dashboard.DesempenhoProfissionalDTO;
import org.rest.apirest_barbershop.dto.dashboard.MixServicoDTO;
import org.rest.apirest_barbershop.model.StatusAgendamento;
import org.rest.apirest_barbershop.repository.AgendamentoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

@Service
@RequiredArgsConstructor
public class DashboardService {

    private final AgendamentoRepository agendamentoRepository;

    /** So agendamentos CONCLUIDOS contam como servico prestado e faturamento. */
    @Transactional(readOnly = true)
    public DashboardResponseDTO gerarDashboard() {
        BigDecimal faturamentoTotal = agendamentoRepository.somarFaturamento(StatusAgendamento.CONCLUIDO);
        long totalServicos = agendamentoRepository.contarPorStatus(StatusAgendamento.CONCLUIDO);
        List<DesempenhoProfissionalDTO> desempenho =
                agendamentoRepository.desempenhoPorProfissional(StatusAgendamento.CONCLUIDO);
        List<MixServicoDTO> mix = agendamentoRepository.mixDeServicos(StatusAgendamento.CONCLUIDO);

        return new DashboardResponseDTO(
                faturamentoTotal,
                totalServicos,
                calcularTicketMedio(faturamentoTotal, totalServicos),
                calcularFaturamentoMaximo(desempenho),
                desempenho,
                mix
        );
    }

    private BigDecimal calcularTicketMedio(BigDecimal faturamento, long totalServicos) {
        if (totalServicos == 0) {
            return BigDecimal.ZERO;
        }
        return faturamento.divide(BigDecimal.valueOf(totalServicos), 2, RoundingMode.HALF_UP);
    }

    // Minimo de 1 para o front poder dividir por este valor ao desenhar barras proporcionais.
    private BigDecimal calcularFaturamentoMaximo(List<DesempenhoProfissionalDTO> desempenho) {
        return desempenho.stream()
                .map(DesempenhoProfissionalDTO::faturamento)
                .max(BigDecimal::compareTo)
                .filter(maximo -> maximo.compareTo(BigDecimal.ONE) > 0)
                .orElse(BigDecimal.ONE);
    }
}
