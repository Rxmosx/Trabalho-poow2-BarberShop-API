package org.rest.apirest_barbershop.service;

import lombok.RequiredArgsConstructor;
import org.rest.apirest_barbershop.config.AgendaProperties;
import org.rest.apirest_barbershop.dto.agendamento.AgendamentoRequestDTO;
import org.rest.apirest_barbershop.dto.agendamento.AgendamentoResponseDTO;
import org.rest.apirest_barbershop.exception.AcessoNegadoException;
import org.rest.apirest_barbershop.exception.HorarioIndisponivelException;
import org.rest.apirest_barbershop.exception.RecursoNaoEncontradoException;
import org.rest.apirest_barbershop.exception.RegraNegocioException;
import org.rest.apirest_barbershop.model.Agendamento;
import org.rest.apirest_barbershop.model.Funcionario;
import org.rest.apirest_barbershop.model.Servico;
import org.rest.apirest_barbershop.model.StatusAgendamento;
import org.rest.apirest_barbershop.model.Usuario;
import org.rest.apirest_barbershop.repository.AgendamentoRepository;
import org.rest.apirest_barbershop.repository.FuncionarioRepository;
import org.rest.apirest_barbershop.repository.ServicoRepository;
import org.rest.apirest_barbershop.repository.UsuarioRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AgendamentoService {

    /** Statuses que ocupam a agenda do profissional (cancelado libera o horario). */
    private static final Set<StatusAgendamento> OCUPAM_HORARIO =
            EnumSet.of(StatusAgendamento.CONFIRMADO, StatusAgendamento.CONCLUIDO);

    private final AgendamentoRepository repository;
    private final FuncionarioRepository funcionarioRepository;
    private final ServicoRepository servicoRepository;
    private final UsuarioRepository usuarioRepository;
    private final AgendaProperties agenda;
    private final Clock clock;

    /** O cliente e sempre o usuario autenticado: nunca vem do corpo da requisicao. */
    @Transactional
    public AgendamentoResponseDTO criarAgendamento(Usuario cliente, AgendamentoRequestDTO dto) {
        LocalDateTime inicio = dto.horario();
        if (!inicio.isAfter(LocalDateTime.now(clock))) {
            throw new RegraNegocioException("Não é possível realizar um agendamento com data/horário no passado.");
        }

        Servico servico = servicoRepository.findById(dto.id_servico())
                .orElseThrow(() -> new RecursoNaoEncontradoException("Serviço não encontrado"));
        Funcionario profissional = funcionarioRepository.findById(dto.id_profissional())
                .orElseThrow(() -> new RecursoNaoEncontradoException("Funcionário não encontrado"));

        if (!servico.isAtivo()) {
            throw new RegraNegocioException("O serviço selecionado não está disponível.");
        }
        if (!profissional.isAtivo()) {
            throw new RegraNegocioException("O profissional selecionado não está disponível.");
        }

        LocalDateTime fim = inicio.plusMinutes(servico.getDuracao());
        validarGradeDeHorarios(inicio, fim);

        boolean conflito = buscarOcupados(profissional.getIdFuncionario(), inicio.toLocalDate()).stream()
                .anyMatch(existente -> existente.conflitaCom(inicio, fim));
        if (conflito) {
            throw new HorarioIndisponivelException("O profissional selecionado já possui um agendamento neste horário.");
        }

        try {
            Agendamento salvo = repository.saveAndFlush(new Agendamento(cliente, servico, profissional, inicio));
            return AgendamentoResponseDTO.fromEntity(salvo);
        } catch (DataIntegrityViolationException e) {
            // Duas requisicoes simultaneas passaram pela checagem acima; o indice unico no banco decide.
            throw new HorarioIndisponivelException("O profissional selecionado já possui um agendamento neste horário.");
        }
    }

    @Transactional(readOnly = true)
    public List<AgendamentoResponseDTO> listarDoCliente(Usuario cliente) {
        return repository.findByCliente_IdUsuarioOrderByHorarioDesc(cliente.getIdUsuario()).stream()
                .map(AgendamentoResponseDTO::fromEntity)
                .toList();
    }

    /**
     * Cliente: sempre a propria lista. ADMIN: todos os agendamentos, ou os de um cliente se
     * {@code clienteUuid} for informado.
     */
    @Transactional(readOnly = true)
    public List<AgendamentoResponseDTO> listar(Usuario solicitante, UUID clienteUuid) {
        if (!solicitante.isAdmin()) {
            return listarDoCliente(solicitante);
        }
        if (clienteUuid != null) {
            Usuario cliente = usuarioRepository.findByUuid(clienteUuid)
                    .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário não encontrado"));
            return listarDoCliente(cliente);
        }
        return repository.findAllByOrderByHorarioDesc().stream()
                .map(AgendamentoResponseDTO::fromEntity)
                .toList();
    }

    @Transactional(readOnly = true)
    public AgendamentoResponseDTO buscarPorUuid(UUID uuid, Usuario solicitante) {
        return AgendamentoResponseDTO.fromEntity(buscarComPermissao(uuid, solicitante));
    }

    @Transactional
    public void cancelarAgendamento(UUID uuid, Usuario solicitante) {
        buscarComPermissao(uuid, solicitante).cancelar();
    }

    @Transactional
    public void concluirAgendamento(UUID uuid) {
        buscarPorUuidOuFalhar(uuid).concluir();
    }

    /**
     * Horarios da grade em que o profissional esta livre. Com {@code servicoId}, so devolve os
     * horarios em que o servico inteiro (considerando a duracao) cabe antes do proximo
     * agendamento e do fechamento.
     */
    @Transactional(readOnly = true)
    public List<LocalDateTime> listarHorariosDisponiveis(LocalDate data, Long idProfissional, Long servicoId) {
        if (!funcionarioRepository.existsById(idProfissional)) {
            throw new RecursoNaoEncontradoException("Funcionário não encontrado");
        }
        int duracao = servicoId == null
                ? agenda.intervaloMinutos()
                : servicoRepository.findById(servicoId)
                        .orElseThrow(() -> new RecursoNaoEncontradoException("Serviço não encontrado"))
                        .getDuracao();

        List<Agendamento> ocupados = buscarOcupados(idProfissional, data);
        LocalDateTime agora = LocalDateTime.now(clock);
        LocalDateTime fechamento = data.atTime(agenda.fechamento());

        return gerarSlotsDoDia(data).stream()
                .filter(slot -> slot.isAfter(agora))
                .filter(slot -> !slot.plusMinutes(duracao).isAfter(fechamento))
                .filter(slot -> ocupados.stream().noneMatch(a -> a.conflitaCom(slot, slot.plusMinutes(duracao))))
                .toList();
    }

    @Transactional(readOnly = true)
    public boolean possuiAgendamentos(Long id, String tipo) {
        if ("profissionais".equalsIgnoreCase(tipo)) {
            return repository.existsByProfissional_IdFuncionarioAndStatus(id, StatusAgendamento.CONFIRMADO);
        }
        return repository.existsByServico_IdServicoAndStatus(id, StatusAgendamento.CONFIRMADO);
    }

    // ---- internos --------------------------------------------------------------

    private List<Agendamento> buscarOcupados(Long idProfissional, LocalDate data) {
        return repository.buscarDoProfissionalNoPeriodo(
                idProfissional, data.atStartOfDay(), data.plusDays(1).atStartOfDay(), OCUPAM_HORARIO);
    }

    private Agendamento buscarPorUuidOuFalhar(UUID uuid) {
        return repository.findByUuid(uuid)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Agendamento não encontrado: " + uuid));
    }

    private Agendamento buscarComPermissao(UUID uuid, Usuario solicitante) {
        Agendamento agendamento = buscarPorUuidOuFalhar(uuid);
        if (!solicitante.isAdmin() && !agendamento.pertenceA(solicitante)) {
            throw new AcessoNegadoException("Este agendamento pertence a outro cliente.");
        }
        return agendamento;
    }

    /** O inicio deve cair na grade (ex.: 08:00, 08:30...) e o servico deve terminar ate o fechamento. */
    private void validarGradeDeHorarios(LocalDateTime inicio, LocalDateTime fim) {
        LocalTime hora = inicio.toLocalTime();
        boolean dentroDoExpediente = !hora.isBefore(agenda.abertura()) && !hora.isAfter(agenda.ultimoHorario());
        boolean alinhado = dentroDoExpediente
                && hora.getSecond() == 0 && hora.getNano() == 0
                && Duration.between(agenda.abertura(), hora).toMinutes() % agenda.intervaloMinutos() == 0;

        if (!alinhado) {
            throw new RegraNegocioException("Horário fora da grade de atendimento (das %s às %s, a cada %d minutos)."
                    .formatted(agenda.abertura(), agenda.ultimoHorario(), agenda.intervaloMinutos()));
        }
        if (!fim.toLocalDate().equals(inicio.toLocalDate()) || fim.toLocalTime().isAfter(agenda.fechamento())) {
            throw new RegraNegocioException(
                    "O serviço terminaria depois do fechamento (%s).".formatted(agenda.fechamento()));
        }
    }

    private List<LocalDateTime> gerarSlotsDoDia(LocalDate data) {
        LocalDateTime ultimo = data.atTime(agenda.ultimoHorario());
        List<LocalDateTime> slots = new ArrayList<>();
        for (LocalDateTime atual = data.atTime(agenda.abertura()); !atual.isAfter(ultimo);
             atual = atual.plusMinutes(agenda.intervaloMinutos())) {
            slots.add(atual);
        }
        return slots;
    }
}
