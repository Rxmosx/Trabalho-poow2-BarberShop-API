package org.rest.apirest_barbershop.dto.servico;

import io.swagger.v3.oas.annotations.media.Schema;
import org.rest.apirest_barbershop.model.Servico;

import java.math.BigDecimal;

@Schema(description = "Servico oferecido pela barbearia")
public record ServicoResponseDTO(
        Long idServico,
        String nome,
        String descricao,
        BigDecimal valor,
        @Schema(description = "Duração em minutos") int duracao,
        boolean ativo
) {

    public static ServicoResponseDTO fromEntity(Servico s) {
        return new ServicoResponseDTO(
                s.getIdServico(), s.getNome(), s.getDescricao(), s.getValor(), s.getDuracao(), s.isAtivo());
    }
}
