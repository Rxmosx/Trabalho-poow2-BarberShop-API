package org.rest.apirest_barbershop.dto.dashboard;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;

@Schema(description = "Atendimentos concluidos e faturamento de um profissional")
public record DesempenhoProfissionalDTO(
        Long idProfissional,
        String nome,
        Long totalAtendimentos,
        BigDecimal faturamento
) {
}
