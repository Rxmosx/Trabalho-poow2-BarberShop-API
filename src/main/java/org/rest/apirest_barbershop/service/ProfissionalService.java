package org.rest.apirest_barbershop.service;

import lombok.RequiredArgsConstructor;
import org.rest.apirest_barbershop.dto.profissional.ProfissionalRequestDTO;
import org.rest.apirest_barbershop.dto.profissional.ProfissionalResponseDTO;
import org.rest.apirest_barbershop.exception.RecursoNaoEncontradoException;
import org.rest.apirest_barbershop.model.Profissional;
import org.rest.apirest_barbershop.repository.ProfissionalRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ProfissionalService {

    private final ProfissionalRepository repository;

    @Transactional(readOnly = true)
    public List<ProfissionalResponseDTO> listar() {
        return repository.listarComTotalDeAgendamentos();
    }

    @Transactional(readOnly = true)
    public ProfissionalResponseDTO buscarPorId(Long id) {
        return repository.buscarComTotalDeAgendamentos(id)
                .orElseThrow(() -> naoEncontrado(id));
    }

    @Transactional
    public ProfissionalResponseDTO criar(ProfissionalRequestDTO dto) {
        Profissional salvo = repository.save(new Profissional(dto.nome(), dto.descricao()));
        return ProfissionalResponseDTO.fromEntity(salvo, 0);
    }

    @Transactional
    public ProfissionalResponseDTO atualizar(Long id, ProfissionalRequestDTO dto) {
        buscarEntidade(id).atualizar(dto.nome(), dto.descricao());
        return buscarPorId(id); // a consulta faz flush antes e devolve tambem o total de agendamentos
    }

    @Transactional
    public void ativar(Long id) {
        buscarEntidade(id).ativar();
    }

    @Transactional
    public void desativar(Long id) {
        buscarEntidade(id).desativar();
    }

    @Transactional
    public void excluir(Long id) {
        repository.delete(buscarEntidade(id));
        repository.flush(); // FK violada (profissional com agendamentos) vira 409 aqui
    }

    private Profissional buscarEntidade(Long id) {
        return repository.findById(id).orElseThrow(() -> naoEncontrado(id));
    }

    private RecursoNaoEncontradoException naoEncontrado(Long id) {
        return new RecursoNaoEncontradoException("Profissional não encontrado com ID: " + id);
    }
}
