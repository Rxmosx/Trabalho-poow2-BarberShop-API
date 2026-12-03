package org.rest.apirest_barbershop.service;

import lombok.RequiredArgsConstructor;
import org.rest.apirest_barbershop.dto.funcionario.FuncionarioRequestDTO;
import org.rest.apirest_barbershop.dto.funcionario.FuncionarioResponseDTO;
import org.rest.apirest_barbershop.exception.RecursoNaoEncontradoException;
import org.rest.apirest_barbershop.model.Funcionario;
import org.rest.apirest_barbershop.repository.FuncionarioRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class FuncionarioService {

    private final FuncionarioRepository repository;

    @Transactional(readOnly = true)
    public List<FuncionarioResponseDTO> listar() {
        return repository.listarComTotalDeAgendamentos();
    }

    @Transactional(readOnly = true)
    public FuncionarioResponseDTO buscarPorId(Long id) {
        return repository.buscarComTotalDeAgendamentos(id)
                .orElseThrow(() -> naoEncontrado(id));
    }

    @Transactional
    public FuncionarioResponseDTO inserir(FuncionarioRequestDTO dto) {
        Funcionario salvo = repository.save(new Funcionario(dto.nome(), dto.descricao()));
        return FuncionarioResponseDTO.fromEntity(salvo, 0);
    }

    @Transactional
    public FuncionarioResponseDTO atualizar(Long id, FuncionarioRequestDTO dto) {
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

    private Funcionario buscarEntidade(Long id) {
        return repository.findById(id).orElseThrow(() -> naoEncontrado(id));
    }

    private RecursoNaoEncontradoException naoEncontrado(Long id) {
        return new RecursoNaoEncontradoException("Profissional não encontrado com ID: " + id);
    }
}
