package org.rest.apirest_barbershop.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.rest.apirest_barbershop.config.AgendaProperties;
import org.rest.apirest_barbershop.dto.agendamento.AgendamentoRequestDTO;
import org.rest.apirest_barbershop.dto.agendamento.AgendamentoResponseDTO;
import org.rest.apirest_barbershop.exception.AcessoNegadoException;
import org.rest.apirest_barbershop.exception.HorarioIndisponivelException;
import org.rest.apirest_barbershop.exception.RecursoNaoEncontradoException;
import org.rest.apirest_barbershop.exception.RegraNegocioException;
import org.rest.apirest_barbershop.model.Agendamento;
import org.rest.apirest_barbershop.model.Funcionario;
import org.rest.apirest_barbershop.model.Role;
import org.rest.apirest_barbershop.model.Servico;
import org.rest.apirest_barbershop.model.StatusAgendamento;
import org.rest.apirest_barbershop.model.Usuario;
import org.rest.apirest_barbershop.repository.AgendamentoRepository;
import org.rest.apirest_barbershop.repository.FuncionarioRepository;
import org.rest.apirest_barbershop.repository.ServicoRepository;
import org.rest.apirest_barbershop.repository.UsuarioRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AgendamentoServiceTest {

    private static final ZoneId ZONA = ZoneId.of("America/Sao_Paulo");
    /** "Agora" fixo: 2030-01-15 10:00. O dia do teste e o seguinte. */
    private static final LocalDateTime AGORA = LocalDateTime.of(2030, 1, 15, 10, 0);
    private static final LocalDate DIA = LocalDate.of(2030, 1, 16);

    @Mock AgendamentoRepository repository;
    @Mock FuncionarioRepository funcionarioRepository;
    @Mock ServicoRepository servicoRepository;
    @Mock UsuarioRepository usuarioRepository;

    AgendamentoService service;

    Usuario cliente = usuario(1L, "Maria", Role.CLIENTE);
    Usuario outroCliente = usuario(2L, "Joao", Role.CLIENTE);
    Usuario admin = usuario(3L, "Admin", Role.ADMIN);
    Servico corte = servico(1L, 30);
    Funcionario carlos = profissional(10L);

    @BeforeEach
    void setUp() {
        Clock relogio = Clock.fixed(AGORA.atZone(ZONA).toInstant(), ZONA);
        AgendaProperties agenda = new AgendaProperties(LocalTime.of(8, 0), LocalTime.of(17, 30), 30);
        service = new AgendamentoService(repository, funcionarioRepository, servicoRepository,
                usuarioRepository, agenda, relogio);
    }

    // ---- criar -------------------------------------------------------------------

    @Test
    void criaAgendamentoParaOUsuarioAutenticado() {
        prepararCadastros();
        when(repository.saveAndFlush(any(Agendamento.class))).thenAnswer(i -> i.getArgument(0));

        AgendamentoResponseDTO resposta = service.criarAgendamento(cliente, requisicao(DIA.atTime(14, 0)));

        ArgumentCaptor<Agendamento> salvo = ArgumentCaptor.forClass(Agendamento.class);
        verify(repository).saveAndFlush(salvo.capture());
        assertThat(salvo.getValue().getCliente()).isSameAs(cliente);
        assertThat(salvo.getValue().getStatus()).isEqualTo(StatusAgendamento.CONFIRMADO);
        assertThat(resposta.status()).isEqualTo("Confirmado");
        assertThat(resposta.nome_cliente()).isEqualTo("Maria");
    }

    @Test
    void rejeitaHorarioNoPassado() {
        assertThatThrownBy(() -> service.criarAgendamento(cliente, requisicao(AGORA.minusMinutes(30))))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("passado");
        verify(repository, never()).saveAndFlush(any());
    }

    @Test
    void rejeitaServicoInexistente() {
        when(servicoRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.criarAgendamento(cliente, requisicao(DIA.atTime(14, 0))))
                .isInstanceOf(RecursoNaoEncontradoException.class);
    }

    @Test
    void rejeitaServicoInativo() {
        prepararCadastros();
        corte.desativar();

        assertThatThrownBy(() -> service.criarAgendamento(cliente, requisicao(DIA.atTime(14, 0))))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("serviço");
    }

    @Test
    void rejeitaProfissionalInativo() {
        prepararCadastros();
        carlos.desativar();

        assertThatThrownBy(() -> service.criarAgendamento(cliente, requisicao(DIA.atTime(14, 0))))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("profissional");
    }

    @Test
    void rejeitaHorariosForaDaGrade() {
        prepararCadastros();

        for (LocalDateTime foraDaGrade : List.of(
                DIA.atTime(7, 30),   // antes de abrir
                DIA.atTime(14, 10),  // nao alinhado em 30 min
                DIA.atTime(14, 0, 30), // segundos
                DIA.atTime(18, 0),   // depois do ultimo horario
                DIA.atTime(3, 17))) {
            assertThatThrownBy(() -> service.criarAgendamento(cliente, requisicao(foraDaGrade)))
                    .as("horario %s", foraDaGrade)
                    .isInstanceOf(RegraNegocioException.class)
                    .hasMessageContaining("grade");
        }
    }

    @Test
    void rejeitaServicoQueTerminariaDepoisDoFechamento() {
        corte = servico(1L, 60);
        prepararCadastros();

        // 17:30 + 60 min = 18:30, depois do fechamento (18:00)
        assertThatThrownBy(() -> service.criarAgendamento(cliente, requisicao(DIA.atTime(17, 30))))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("fechamento");
    }

    @Test
    void rejeitaHorarioQueSobrepoeOutroAgendamentoDoProfissional() {
        prepararCadastros();
        // existente: 14:00 as 15:00. Novo servico de 30 min as 14:30 cai no meio.
        Agendamento existente = agendamentoExistente(servico(2L, 60), DIA.atTime(14, 0));
        when(repository.buscarDoProfissionalNoPeriodo(eq(10L), any(), any(), anyCollection()))
                .thenReturn(List.of(existente));

        assertThatThrownBy(() -> service.criarAgendamento(cliente, requisicao(DIA.atTime(14, 30))))
                .isInstanceOf(HorarioIndisponivelException.class);
        verify(repository, never()).saveAndFlush(any());
    }

    @Test
    void aceitaHorarioColadoNoFimDeOutroAgendamento() {
        prepararCadastros();
        Agendamento existente = agendamentoExistente(servico(2L, 60), DIA.atTime(14, 0)); // ate 15:00
        when(repository.buscarDoProfissionalNoPeriodo(eq(10L), any(), any(), anyCollection()))
                .thenReturn(List.of(existente));
        when(repository.saveAndFlush(any(Agendamento.class))).thenAnswer(i -> i.getArgument(0));

        AgendamentoResponseDTO resposta = service.criarAgendamento(cliente, requisicao(DIA.atTime(15, 0)));

        assertThat(resposta.horario()).isEqualTo(DIA.atTime(15, 0));
    }

    @Test
    void conflitoDetectadoPeloBancoViraHorarioIndisponivel() {
        prepararCadastros();
        when(repository.saveAndFlush(any(Agendamento.class)))
                .thenThrow(new DataIntegrityViolationException("ux_agendamento_profissional_horario_ativo"));

        assertThatThrownBy(() -> service.criarAgendamento(cliente, requisicao(DIA.atTime(14, 0))))
                .isInstanceOf(HorarioIndisponivelException.class);
    }

    // ---- cancelar / concluir / acesso -----------------------------------------------

    @Test
    void donoCancelaOProprioAgendamento() {
        Agendamento agendamento = agendamentoDe(cliente);
        when(repository.findByUuid(agendamento.getUuid())).thenReturn(Optional.of(agendamento));

        service.cancelarAgendamento(agendamento.getUuid(), cliente);

        assertThat(agendamento.getStatus()).isEqualTo(StatusAgendamento.CANCELADO);
    }

    @Test
    void outroClienteNaoCancelaAgendamentoAlheio() {
        Agendamento agendamento = agendamentoDe(cliente);
        when(repository.findByUuid(agendamento.getUuid())).thenReturn(Optional.of(agendamento));

        assertThatThrownBy(() -> service.cancelarAgendamento(agendamento.getUuid(), outroCliente))
                .isInstanceOf(AcessoNegadoException.class);
        assertThat(agendamento.getStatus()).isEqualTo(StatusAgendamento.CONFIRMADO);
    }

    @Test
    void adminCancelaQualquerAgendamento() {
        Agendamento agendamento = agendamentoDe(cliente);
        when(repository.findByUuid(agendamento.getUuid())).thenReturn(Optional.of(agendamento));

        service.cancelarAgendamento(agendamento.getUuid(), admin);

        assertThat(agendamento.getStatus()).isEqualTo(StatusAgendamento.CANCELADO);
    }

    @Test
    void naoCancelaDuasVezes() {
        Agendamento agendamento = agendamentoDe(cliente);
        agendamento.cancelar();
        when(repository.findByUuid(agendamento.getUuid())).thenReturn(Optional.of(agendamento));

        assertThatThrownBy(() -> service.cancelarAgendamento(agendamento.getUuid(), cliente))
                .isInstanceOf(RegraNegocioException.class);
    }

    @Test
    void concluirMarcaComoConcluidoENaoPermiteCancelarDepois() {
        Agendamento agendamento = agendamentoDe(cliente);
        when(repository.findByUuid(agendamento.getUuid())).thenReturn(Optional.of(agendamento));

        service.concluirAgendamento(agendamento.getUuid());

        assertThat(agendamento.getStatus()).isEqualTo(StatusAgendamento.CONCLUIDO);
        assertThatThrownBy(() -> service.cancelarAgendamento(agendamento.getUuid(), cliente))
                .isInstanceOf(RegraNegocioException.class);
    }

    @Test
    void buscarAgendamentoAlheioEProibido() {
        Agendamento agendamento = agendamentoDe(cliente);
        when(repository.findByUuid(agendamento.getUuid())).thenReturn(Optional.of(agendamento));

        assertThatThrownBy(() -> service.buscarPorUuid(agendamento.getUuid(), outroCliente))
                .isInstanceOf(AcessoNegadoException.class);
    }

    @Test
    void agendamentoInexistenteDa404() {
        UUID uuid = UUID.randomUUID();
        when(repository.findByUuid(uuid)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.buscarPorUuid(uuid, cliente))
                .isInstanceOf(RecursoNaoEncontradoException.class);
    }

    // ---- listagens --------------------------------------------------------------------

    @Test
    void clienteIgnoraFiltroDeUsuarioEVeSoOsProprios() {
        Agendamento meu = agendamentoDe(cliente);
        when(repository.findByCliente_IdUsuarioOrderByHorarioDesc(1L)).thenReturn(List.of(meu));

        List<AgendamentoResponseDTO> lista = service.listar(cliente, outroCliente.getUuid());

        assertThat(lista).hasSize(1);
        verify(repository, never()).findAllByOrderByHorarioDesc();
        verify(usuarioRepository, never()).findByUuid(any());
    }

    @Test
    void adminSemFiltroVeTodos() {
        when(repository.findAllByOrderByHorarioDesc()).thenReturn(List.of(agendamentoDe(cliente), agendamentoDe(outroCliente)));

        assertThat(service.listar(admin, null)).hasSize(2);
    }

    @Test
    void horariosDisponiveisExcluemPassadoEOcupadosConsiderandoADuracao() {
        when(funcionarioRepository.existsById(10L)).thenReturn(true);
        when(servicoRepository.findById(1L)).thenReturn(Optional.of(servico(1L, 60)));
        // existente 09:00-10:00
        Agendamento existente = agendamentoExistente(servico(2L, 60), DIA.atTime(9, 0));
        when(repository.buscarDoProfissionalNoPeriodo(eq(10L), any(), any(), anyCollection()))
                .thenReturn(List.of(existente));

        List<LocalDateTime> livres = service.listarHorariosDisponiveis(DIA, 10L, 1L);

        assertThat(livres)
                .doesNotContain(DIA.atTime(8, 30),  // 08:30-09:30 invade o das 09:00
                        DIA.atTime(9, 0), DIA.atTime(9, 30),
                        DIA.atTime(17, 30))         // 17:30-18:30 passa do fechamento
                .contains(DIA.atTime(8, 0),         // 08:00-09:00 cabe, encosta no existente
                        DIA.atTime(10, 0), DIA.atTime(17, 0));
    }

    @Test
    void horariosDeHojeNaoIncluemOQueJaPassou() {
        when(funcionarioRepository.existsById(10L)).thenReturn(true);
        when(repository.buscarDoProfissionalNoPeriodo(eq(10L), any(), any(), anyCollection())).thenReturn(List.of());

        List<LocalDateTime> livres = service.listarHorariosDisponiveis(AGORA.toLocalDate(), 10L, null);

        assertThat(livres).isNotEmpty().allMatch(h -> h.isAfter(AGORA));
        assertThat(livres.get(0)).isEqualTo(AGORA.toLocalDate().atTime(10, 30));
    }

    @Test
    void horariosDeProfissionalInexistenteDa404() {
        when(funcionarioRepository.existsById(99L)).thenReturn(false);

        assertThatThrownBy(() -> service.listarHorariosDisponiveis(DIA, 99L, null))
                .isInstanceOf(RecursoNaoEncontradoException.class);
    }

    // ---- helpers ---------------------------------------------------------------------------

    private void prepararCadastros() {
        when(servicoRepository.findById(1L)).thenReturn(Optional.of(corte));
        when(funcionarioRepository.findById(10L)).thenReturn(Optional.of(carlos));
    }

    private AgendamentoRequestDTO requisicao(LocalDateTime horario) {
        return new AgendamentoRequestDTO(1L, 10L, horario);
    }

    private Agendamento agendamentoDe(Usuario dono) {
        Agendamento a = new Agendamento(dono, corte, carlos, DIA.atTime(14, 0));
        ReflectionTestUtils.setField(a, "uuid", UUID.randomUUID());
        return a;
    }

    private Agendamento agendamentoExistente(Servico servico, LocalDateTime inicio) {
        return new Agendamento(outroCliente, servico, carlos, inicio);
    }

    private static Usuario usuario(long id, String nome, Role role) {
        Usuario u = new Usuario(nome, nome.toLowerCase() + "@email.com", "hash", role);
        ReflectionTestUtils.setField(u, "idUsuario", id);
        ReflectionTestUtils.setField(u, "uuid", UUID.randomUUID());
        return u;
    }

    private static Servico servico(long id, int duracao) {
        Servico s = new Servico("Corte", "descricao", new BigDecimal("40.00"), duracao);
        ReflectionTestUtils.setField(s, "idServico", id);
        return s;
    }

    private static Funcionario profissional(long id) {
        Funcionario f = new Funcionario("Carlos", "barbeiro");
        ReflectionTestUtils.setField(f, "idFuncionario", id);
        return f;
    }
}
