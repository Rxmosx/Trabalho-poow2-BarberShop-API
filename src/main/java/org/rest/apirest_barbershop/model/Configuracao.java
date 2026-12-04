package org.rest.apirest_barbershop.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** Configuracoes gerais da barbearia. Existe sempre uma unica linha, com id {@value #ID_UNICO}. */
@Entity
@Table(name = "configuracao")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Configuracao {

    public static final int ID_UNICO = 1;

    @Id
    private Integer id = ID_UNICO;

    private String nomeEstudio;
    private String corPrincipal;
    private String tipografia;
    private String emailPublico;
    private String telefone;

    @Column(columnDefinition = "TEXT")
    private String endereco;

    private String instagram;

    public void atualizar(String nomeEstudio, String corPrincipal, String tipografia, String emailPublico,
                          String telefone, String endereco, String instagram) {
        this.nomeEstudio = nomeEstudio;
        this.corPrincipal = corPrincipal;
        this.tipografia = tipografia;
        this.emailPublico = emailPublico;
        this.telefone = telefone;
        this.endereco = endereco;
        this.instagram = instagram;
    }
}
