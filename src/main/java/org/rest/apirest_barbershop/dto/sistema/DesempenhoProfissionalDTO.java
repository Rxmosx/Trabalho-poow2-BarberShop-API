package org.rest.apirest_barbershop.dto.sistema;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;

@Schema(description = "Atendimentos concluidos e faturamento de um profissional")
public record DesempenhoProfissionalDTO(
        Long idFuncionario,
        String nome,
        Long totalAtendimentos,
        BigDecimal faturamento
) {
}
