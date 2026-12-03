package org.rest.apirest_barbershop.model;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "funcionario")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Funcionario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_func")
    private Long idFuncionario;

    @Column(name = "nome_func", nullable = false, length = 30)
    private String nome;

    @Column(name = "descricao_func", columnDefinition = "TEXT")
    private String descricao;

    @Column(name = "ativo", nullable = false)
    private boolean ativo = true;

    public Funcionario(String nome, String descricao) {
        atualizar(nome, descricao);
    }

    public void atualizar(String nome, String descricao) {
        this.nome = nome;
        this.descricao = descricao;
    }

    public void ativar() {
        this.ativo = true;
    }

    public void desativar() {
        this.ativo = false;
    }
}
