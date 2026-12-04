package org.rest.apirest_barbershop.repository;

import org.rest.apirest_barbershop.exception.RecursoNaoEncontradoException;
import org.rest.apirest_barbershop.dto.dashboard.DesempenhoProfissionalDTO;
import org.rest.apirest_barbershop.dto.dashboard.MixServicoDTO;
import org.rest.apirest_barbershop.model.Agendamento;
import org.rest.apirest_barbershop.model.StatusAgendamento;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AgendamentoRepository extends JpaRepository<Agendamento, Long> {

    // As consultas com @EntityGraph carregam cliente, servico e profissional de uma vez
    @EntityGraph(attributePaths = {"cliente", "servico", "profissional"})
    Optional<Agendamento> findByUuid(UUID uuid);

    default Agendamento buscarPorUuid(UUID uuid) {
        return findByUuid(uuid)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Agendamento não encontrado: " + uuid));
    }

    @EntityGraph(attributePaths = {"cliente", "servico", "profissional"})
    List<Agendamento> findByCliente_IdUsuarioOrderByHorarioDesc(Long idCliente);

    @EntityGraph(attributePaths = {"cliente", "servico", "profissional"})
    List<Agendamento> findAllByOrderByHorarioDesc();

    boolean existsByProfissional_IdProfissionalAndStatus(Long idProfissional, StatusAgendamento status);

    boolean existsByServico_IdServicoAndStatus(Long idServico, StatusAgendamento status);

    /**
     * Agendamentos do profissional que comecam no intervalo [inicio, fim].
     */
    @Query("""
            SELECT a FROM Agendamento a JOIN FETCH a.servico
            WHERE a.profissional.idProfissional = :idPro
              AND a.horario >= :inicio AND a.horario < :fim
              AND a.status IN :status
            ORDER BY a.horario
            """)
    List<Agendamento> buscarDoProfissionalNoPeriodo(@Param("idPro") Long idPro,
                                                    @Param("inicio") LocalDateTime inicio,
                                                    @Param("fim") LocalDateTime fim,
                                                    @Param("status") Collection<StatusAgendamento> status);

    // ---- Dashboard ----------------------------------------------------------

    @Query("SELECT COALESCE(SUM(a.servico.valor), 0) FROM Agendamento a WHERE a.status = :status")
    BigDecimal somarFaturamento(@Param("status") StatusAgendamento status);

    @Query("SELECT COUNT(a) FROM Agendamento a WHERE a.status = :status")
    long contarPorStatus(@Param("status") StatusAgendamento status);

    @Query("""
            SELECT new org.rest.apirest_barbershop.dto.dashboard.DesempenhoProfissionalDTO(
                       p.idProfissional, p.nome, COUNT(a), SUM(s.valor))
            FROM Agendamento a JOIN a.profissional p JOIN a.servico s
            WHERE a.status = :status
            GROUP BY p.idProfissional, p.nome
            ORDER BY SUM(s.valor) DESC
            """)
    List<DesempenhoProfissionalDTO> desempenhoPorProfissional(@Param("status") StatusAgendamento status);

    @Query("""
            SELECT new org.rest.apirest_barbershop.dto.dashboard.MixServicoDTO(s.nome, COUNT(a))
            FROM Agendamento a JOIN a.servico s
            WHERE a.status = :status
            GROUP BY s.idServico, s.nome
            ORDER BY COUNT(a) DESC
            """)
    List<MixServicoDTO> mixDeServicos(@Param("status") StatusAgendamento status);
}
