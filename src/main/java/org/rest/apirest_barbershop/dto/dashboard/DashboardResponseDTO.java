package org.rest.apirest_barbershop.dto.dashboard;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.util.List;

@Schema(description = "Indicadores do painel administrativo (considera apenas agendamentos concluidos)")
public record DashboardResponseDTO(
        BigDecimal faturamentoTotal,
        Long totalServicos,
        BigDecimal ticketMedio,
        @Schema(description = "Maior faturamento entre os profissionais (minimo 1), base para escalar graficos")
        BigDecimal faturamentoMaximo,
        List<DesempenhoProfissionalDTO> desempenhoProfissionais,
        List<MixServicoDTO> mixServicos
) {
}
