package org.rest.apirest_barbershop.dto.profissional;

import io.swagger.v3.oas.annotations.media.Schema;
import org.rest.apirest_barbershop.model.Profissional;

@Schema(description = "Profissional da barbearia")
public record ProfissionalResponseDTO(
        Long idProfissional,
        String nome,
        String descricao,
        boolean ativo,
        @Schema(description = "Total de agendamentos já feitos com o profissional") Long numServicos
) {

    public static ProfissionalResponseDTO fromEntity(Profissional p, long numServicos) {
        return new ProfissionalResponseDTO(
                p.getIdProfissional(), p.getNome(), p.getDescricao(), p.isAtivo(), numServicos);
    }
}
