package org.rest.apirest_barbershop.model;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Entity
@Table(name = "servico")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Servico {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_servico")
    private Long idServico;

    @Column(name = "nome_servico", nullable = false, length = 30)
    private String nome;

    @Column(name = "descricao_servico", columnDefinition = "TEXT")
    private String descricao;

    @Column(name = "valor", nullable = false, precision = 10, scale = 2)
    private BigDecimal valor;

    /** Duracao em minutos. */
    @Column(name = "duracao", nullable = false)
    private int duracao;

    @Column(name = "ativo", nullable = false)
    private boolean ativo = true;

    public Servico(String nome, String descricao, BigDecimal valor, int duracao) {
        atualizar(nome, descricao, valor, duracao);
    }

    public void atualizar(String nome, String descricao, BigDecimal valor, int duracao) {
        this.nome = nome;
        this.descricao = descricao;
        this.valor = valor;
        this.duracao = duracao;
    }

    public void ativar() {
        this.ativo = true;
    }

    public void desativar() {
        this.ativo = false;
    }
}
