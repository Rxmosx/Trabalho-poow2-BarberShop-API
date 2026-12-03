package org.rest.apirest_barbershop.repository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.rest.apirest_barbershop.model.Agendamento;
import org.rest.apirest_barbershop.model.Funcionario;
import org.rest.apirest_barbershop.model.Role;
import org.rest.apirest_barbershop.model.Servico;
import org.rest.apirest_barbershop.model.StatusAgendamento;
import org.rest.apirest_barbershop.model.Usuario;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.EnumSet;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Usa o schema criado pelas migrations Flyway (nao o do Hibernate), entao tambem prova que
 * entidades e migrations estao de acordo. Cada teste roda numa transacao que e desfeita.
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
@EnabledIfEnvironmentVariable(named = "TEST_DB_URL", matches = ".+")
class AgendamentoRepositoryTest {

    private static final LocalDateTime HORARIO = LocalDateTime.of(2040, 5, 20, 10, 0);

    @Autowired AgendamentoRepository agendamentos;
    @Autowired UsuarioRepository usuarios;
    @Autowired ServicoRepository servicos;
    @Autowired FuncionarioRepository funcionarios;

    Usuario cliente;
    Servico corte;
    Funcionario pro;

    @BeforeEach
    void dadosBase() {
        cliente = usuarios.save(new Usuario("Cliente", emailCurto(), "hash", Role.CLIENTE));
        corte = servicos.save(new Servico("Corte", "d", new BigDecimal("40.00"), 30));
        pro = funcionarios.save(new Funcionario("Pro", "d"));
    }

    @Test
    void doisAgendamentosAtivosDoMesmoProfissionalNoMesmoHorarioViolamOIndiceUnico() {
        agendamentos.saveAndFlush(novo(HORARIO));

        assertThatThrownBy(() -> agendamentos.saveAndFlush(novo(HORARIO)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void agendamentoCanceladoNaoBloqueiaOHorario() {
        Agendamento primeiro = novo(HORARIO);
        agendamentos.saveAndFlush(primeiro);
        primeiro.cancelar();
        agendamentos.flush();

        Agendamento segundo = agendamentos.saveAndFlush(novo(HORARIO));

        assertThat(segundo.getIdAgenda()).isNotNull();
    }

    @Test
    void mesmoHorarioParaOutroProfissionalEPermitido() {
        agendamentos.saveAndFlush(novo(HORARIO));
        Funcionario outro = funcionarios.save(new Funcionario("Outro", "d"));

        Agendamento noutroPro = agendamentos.saveAndFlush(new Agendamento(cliente, corte, outro, HORARIO));

        assertThat(noutroPro.getIdAgenda()).isNotNull();
    }

    @Test
    void novoAgendamentoNasceConfirmadoComUuidEDataDeCriacao() {
        Agendamento salvo = agendamentos.saveAndFlush(novo(HORARIO));

        assertThat(salvo.getStatus()).isEqualTo(StatusAgendamento.CONFIRMADO);
        assertThat(salvo.getUuid()).isNotNull();
        assertThat(salvo.getDataCriacao()).isNotNull();
        assertThat(agendamentos.findByUuid(salvo.getUuid())).isPresent();
    }

    @Test
    void buscaPorPeriodoIncluiOInicioEExcluiOFimEIgnoraCancelados() {
        Agendamento naBorda = agendamentos.saveAndFlush(novo(HORARIO));                    // 10:00 (inicio: entra)
        agendamentos.saveAndFlush(novo(HORARIO.plusHours(2)));                              // 12:00 (fim: sai)
        Agendamento cancelado = agendamentos.saveAndFlush(novo(HORARIO.plusMinutes(30)));
        cancelado.cancelar();
        agendamentos.flush();

        List<Agendamento> encontrados = agendamentos.buscarDoProfissionalNoPeriodo(
                pro.getIdFuncionario(), HORARIO, HORARIO.plusHours(2),
                EnumSet.of(StatusAgendamento.CONFIRMADO, StatusAgendamento.CONCLUIDO));

        assertThat(encontrados).containsExactly(naBorda);
    }

    @Test
    void consultasDoDashboardConsideramSoOsConcluidos() {
        Agendamento concluido = agendamentos.saveAndFlush(novo(HORARIO));
        concluido.concluir();
        agendamentos.saveAndFlush(novo(HORARIO.plusHours(1))); // continua confirmado
        agendamentos.flush();

        assertThat(agendamentos.contarPorStatus(StatusAgendamento.CONCLUIDO)).isGreaterThanOrEqualTo(1);
        assertThat(agendamentos.somarFaturamento(StatusAgendamento.CONCLUIDO)).isGreaterThanOrEqualTo(new BigDecimal("40.00"));
        assertThat(agendamentos.desempenhoPorProfissional(StatusAgendamento.CONCLUIDO))
                .anySatisfy(d -> {
                    assertThat(d.nome()).isEqualTo("Pro");
                    assertThat(d.totalAtendimentos()).isEqualTo(1L);
                    assertThat(d.faturamento()).isEqualByComparingTo("40.00");
                });
        assertThat(agendamentos.mixDeServicos(StatusAgendamento.CONCLUIDO))
                .anySatisfy(m -> assertThat(m.servico()).isEqualTo("Corte"));
    }

    @Test
    void listagemDeClientesContaSoAtendimentosConcluidosEIgnoraAdmins() {
        Agendamento concluido = agendamentos.saveAndFlush(novo(HORARIO));
        concluido.concluir();
        agendamentos.saveAndFlush(novo(HORARIO.plusHours(1)));
        Usuario admin = usuarios.save(new Usuario("Admin", emailCurto(), "hash", Role.ADMIN));
        agendamentos.flush();

        var clientes = usuarios.listarComTotalDeAtendimentos(Role.CLIENTE, StatusAgendamento.CONCLUIDO);

        assertThat(clientes).anySatisfy(c -> {
            assertThat(c.email()).isEqualTo(cliente.getEmail());
            assertThat(c.totalServicos()).isEqualTo(1L);
        });
        assertThat(clientes).noneMatch(c -> c.email().equals(admin.getEmail()));
    }

    @Test
    void profissionaisVemComTotalDeAgendamentos() {
        agendamentos.saveAndFlush(novo(HORARIO));
        agendamentos.saveAndFlush(novo(HORARIO.plusHours(1)));
        Funcionario semAgendamentos = funcionarios.save(new Funcionario("Livre", "d"));
        funcionarios.flush();

        assertThat(funcionarios.buscarComTotalDeAgendamentos(pro.getIdFuncionario()))
                .get().extracting(f -> f.numServicos()).isEqualTo(2L);
        assertThat(funcionarios.buscarComTotalDeAgendamentos(semAgendamentos.getIdFuncionario()))
                .get().extracting(f -> f.numServicos()).isEqualTo(0L);
    }

    private static String emailCurto() {
        return UUID.randomUUID().toString().substring(0, 8) + "@t.com"; // a coluna aceita no maximo 40
    }

    private Agendamento novo(LocalDateTime horario) {
        return new Agendamento(cliente, corte, pro, horario);
    }
}
