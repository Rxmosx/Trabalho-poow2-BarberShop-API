package org.rest.apirest_barbershop.repository;

import org.rest.apirest_barbershop.exception.RecursoNaoEncontradoException;
import org.rest.apirest_barbershop.dto.profissional.ProfissionalResponseDTO;
import org.rest.apirest_barbershop.model.Profissional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ProfissionalRepository extends JpaRepository<Profissional, Long> {

    @Query("""
            SELECT new org.rest.apirest_barbershop.dto.profissional.ProfissionalResponseDTO(
                       f.idProfissional, f.nome, f.descricao, f.ativo, COUNT(a))
            FROM Profissional f LEFT JOIN Agendamento a ON a.profissional = f
            GROUP BY f.idProfissional, f.nome, f.descricao, f.ativo
            ORDER BY f.idProfissional
            """)
    List<ProfissionalResponseDTO> listarComTotalDeAgendamentos();

    @Query("""
            SELECT new org.rest.apirest_barbershop.dto.profissional.ProfissionalResponseDTO(
                       f.idProfissional, f.nome, f.descricao, f.ativo, COUNT(a))
            FROM Profissional f LEFT JOIN Agendamento a ON a.profissional = f
            WHERE f.idProfissional = :id
            GROUP BY f.idProfissional, f.nome, f.descricao, f.ativo
            """)
    Optional<ProfissionalResponseDTO> buscarComTotalDeAgendamentos(@Param("id") Long id);

    default Profissional buscarPorId(Long id) {
        return findById(id).orElseThrow(() -> naoEncontrado(id));
    }

    default ProfissionalResponseDTO buscarResumoPorId(Long id) {
        return buscarComTotalDeAgendamentos(id).orElseThrow(() -> naoEncontrado(id));
    }

    private static RecursoNaoEncontradoException naoEncontrado(Long id) {
        return new RecursoNaoEncontradoException("Profissional não encontrado com ID: " + id);
    }
}
