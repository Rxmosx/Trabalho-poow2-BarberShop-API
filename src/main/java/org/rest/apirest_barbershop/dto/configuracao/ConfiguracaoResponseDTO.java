package org.rest.apirest_barbershop.dto.configuracao;


import org.rest.apirest_barbershop.model.Configuracao;

public record ConfiguracaoResponseDTO(
        String nomeEstudio,
        String corPrincipal,
        String tipografia,
        String emailPublico,
        String telefone,
        String endereco,
        String instagram
) {

    public static ConfiguracaoResponseDTO fromEntity(Configuracao s) {
        return new ConfiguracaoResponseDTO(
                s.getNomeEstudio(),
                s.getCorPrincipal(),
                s.getTipografia(),
                s.getEmailPublico(),
                s.getTelefone(),
                s.getEndereco(),
                s.getInstagram()
        );
    }

}
