package org.rest.apirest_barbershop.dto.funcionario;

import io.swagger.v3.oas.annotations.media.Schema;
import org.rest.apirest_barbershop.model.Funcionario;

@Schema(description = "Profissional da barbearia")
public record FuncionarioResponseDTO(
        Long idFuncionario,
        String nome,
        String descricao,
        boolean ativo,
        @Schema(description = "Total de agendamentos já feitos com o profissional") Long numServicos
) {

    public static FuncionarioResponseDTO fromEntity(Funcionario f, long numServicos) {
        return new FuncionarioResponseDTO(
                f.getIdFuncionario(), f.getNome(), f.getDescricao(), f.isAtivo(), numServicos);
    }
}
