package org.rest.apirest_barbershop.model;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UuidGenerator;
import org.rest.apirest_barbershop.exception.RegraNegocioException;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "agendamento")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Agendamento {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_agendamento")
    private Long idAgendamento;

    @UuidGenerator
    @Column(nullable = false, updatable = false, unique = true)
    private UUID uuid;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_cliente", nullable = false)
    private Usuario cliente;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_servico", nullable = false)
    private Servico servico;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_profissional", nullable = false)
    private Profissional profissional;

    @Column(name = "horario", nullable = false)
    private LocalDateTime horario;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private StatusAgendamento status = StatusAgendamento.CONFIRMADO;

    @CreationTimestamp
    @Column(name = "data_criacao", updatable = false)
    private LocalDateTime dataCriacao;

    public Agendamento(Usuario cliente, Servico servico, Profissional profissional, LocalDateTime horario) {
        this.cliente = cliente;
        this.servico = servico;
        this.profissional = profissional;
        this.horario = horario;
    }

    public LocalDateTime getTermino() {
        return horario.plusMinutes(servico.getDuracao());
    }

    public boolean pertenceA(Usuario usuario) {
        return cliente.getIdUsuario().equals(usuario.getIdUsuario());
    }

    /** Janelas [inicio, fim] que se tocam ocupam o mesmo profissional ao mesmo tempo. */
    public boolean conflitaCom(LocalDateTime inicio, LocalDateTime fim) {
        return horario.isBefore(fim) && getTermino().isAfter(inicio);
    }

    public void cancelar() {
        if (status != StatusAgendamento.CONFIRMADO) {
            throw new RegraNegocioException(
                    "Apenas agendamentos confirmados podem ser cancelados (status atual: " + status.getRotulo() + ").");
        }
        status = StatusAgendamento.CANCELADO;
    }

    /** Concluir libera o horario, por isso so vale para um atendimento que ja comecou. */
    public void concluir(LocalDateTime agora) {
        if (status != StatusAgendamento.CONFIRMADO) {
            throw new RegraNegocioException(
                    "Apenas agendamentos confirmados podem ser concluidos (status atual: " + status.getRotulo() + ").");
        }
        if (horario.isAfter(agora)) {
            throw new RegraNegocioException("Não é possível concluir um agendamento que ainda não começou.");
        }
        status = StatusAgendamento.CONCLUIDO;
    }
}
