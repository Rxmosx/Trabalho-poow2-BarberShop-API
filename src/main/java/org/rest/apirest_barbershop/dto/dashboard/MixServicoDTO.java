package org.rest.apirest_barbershop.dto.dashboard;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Quantidade de atendimentos concluidos por servico")
public record MixServicoDTO(String servico, Long quantidade) {
}
