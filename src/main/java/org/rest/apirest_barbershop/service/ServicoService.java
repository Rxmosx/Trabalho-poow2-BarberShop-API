package org.rest.apirest_barbershop.service;

import lombok.RequiredArgsConstructor;
import org.rest.apirest_barbershop.dto.servico.ServicoRequestDTO;
import org.rest.apirest_barbershop.dto.servico.ServicoResponseDTO;
import org.rest.apirest_barbershop.model.Servico;
import org.rest.apirest_barbershop.repository.ServicoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ServicoService {

    private final ServicoRepository repository;

    @Transactional(readOnly = true)
    public List<ServicoResponseDTO> listar() {
        return repository.findAllByOrderByIdServico().stream().map(ServicoResponseDTO::fromEntity).toList();
    }

    @Transactional(readOnly = true)
    public ServicoResponseDTO buscarPorId(Long id) {
        return ServicoResponseDTO.fromEntity(repository.buscarPorId(id));
    }

    @Transactional
    public ServicoResponseDTO criar(ServicoRequestDTO dto) {
        Servico servico = new Servico(dto.nome(), dto.descricao(), dto.valor(), dto.duracao());

        return ServicoResponseDTO.fromEntity(repository.save(servico));
    }

    @Transactional
    public ServicoResponseDTO atualizar(Long id, ServicoRequestDTO dto) {
        Servico servico = repository.buscarPorId(id);
        servico.atualizar(dto.nome(), dto.descricao(), dto.valor(), dto.duracao());

        return ServicoResponseDTO.fromEntity(servico);
    }

    @Transactional
    public void ativar(Long id) {
        repository.buscarPorId(id).ativar();
    }

    @Transactional
    public void desativar(Long id) {
        repository.buscarPorId(id).desativar();
    }

    @Transactional
    public void excluir(Long id) {
        repository.delete(repository.buscarPorId(id));
        repository.flush(); // flush aqui para que uma FK violada (servico com agendamentos) vire 409 dentro deste metodo
    }
}
