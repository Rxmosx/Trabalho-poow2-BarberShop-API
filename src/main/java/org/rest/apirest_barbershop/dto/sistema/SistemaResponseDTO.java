package org.rest.apirest_barbershop.dto.sistema;


import org.rest.apirest_barbershop.model.Sistema;

public record SistemaResponseDTO(
        String nomeEstudio,
        String corPrincipal,
        String tipografia,
        String emailPublico,
        String telefone,
        String endereco,
        String instagram
) {

    public static SistemaResponseDTO fromEntity(Sistema s) {
        return new SistemaResponseDTO(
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
