package org.rest.apirest_barbershop.integration;

import com.jayway.jsonpath.JsonPath;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Sobe a aplicacao inteira (Flyway + Hibernate validate + Spring Security) contra um PostgreSQL real.
 * Habilitado apenas quando TEST_DB_URL esta definida, ex.:
 * TEST_DB_URL=jdbc:postgresql://localhost:5432/barbershop_test TEST_DB_PASSWORD=... ./mvnw test
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@EnabledIfEnvironmentVariable(named = "TEST_DB_URL", matches = ".+")
class ApiIntegrationTest {

    private static final String SENHA = "senha-de-teste-123";
    private static final String ADMIN_EMAIL = "admin@test.com";
    private static final String ADMIN_SENHA = "admin12345";

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;

    // ============================ autenticacao e erros ============================

    @Test
    void semLoginTudoDa401EmJsonPadrao() throws Exception {
        mvc.perform(get("/api/servicos"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.path").value("/api/servicos"));
    }

    @Test
    void cadastroValidaCamposEDevolve400ComMensagemPorCampo() throws Exception {
        mvc.perform(post("/api/usuarios").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nome":"","email":"nao-e-email","senha":"curta"}"""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.nome").exists())
                .andExpect(jsonPath("$.campos.email").exists())
                .andExpect(jsonPath("$.campos.senha").value("A senha deve ter entre 8 e 72 caracteres"));
    }

    @Test
    void cadastroDuplicadoDa409() throws Exception {
        String email = emailUnico();
        cadastrar(email);

        mvc.perform(post("/api/usuarios").contentType(MediaType.APPLICATION_JSON)
                        .content(json("{\"nome\":\"Outro\",\"email\":\"%s\",\"senha\":\"%s\"}", email, SENHA)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }

    @Test
    void cadastroNaoDevolveSenhaNemIdSequencial() throws Exception {
        String corpo = mvc.perform(post("/api/usuarios").contentType(MediaType.APPLICATION_JSON)
                        .content(json("{\"nome\":\"Ana\",\"email\":\"%s\",\"senha\":\"%s\"}", emailUnico(), SENHA)))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", containsString("/api/usuarios/")))
                .andReturn().getResponse().getContentAsString();

        assertThat(corpo).doesNotContain("senha", "password", "idUsuario", "role");
    }

    @Test
    void loginDefineCookieHttpOnlyENaoExpoeOTokenNoCorpo() throws Exception {
        String email = emailUnico();
        cadastrar(email);

        MvcResult resultado = mvc.perform(post("/api/usuarios/login").contentType(MediaType.APPLICATION_JSON)
                        .content(json("{\"email\":\"%s\",\"senha\":\"%s\"}", email, SENHA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(email))
                .andReturn();

        String setCookie = resultado.getResponse().getHeader("Set-Cookie");
        assertThat(setCookie).contains("token=", "HttpOnly", "SameSite=Strict", "Path=/");
        assertThat(resultado.getResponse().getContentAsString()).doesNotContain("token");
    }

    @Test
    void loginComSenhaErradaOuEmailInexistenteDa401ComAMesmaMensagem() throws Exception {
        String email = emailUnico();
        cadastrar(email);

        String senhaErrada = mvc.perform(post("/api/usuarios/login").contentType(MediaType.APPLICATION_JSON)
                        .content(json("{\"email\":\"%s\",\"senha\":\"errada-errada\"}", email)))
                .andExpect(status().isUnauthorized()).andReturn().getResponse().getContentAsString();
        String emailInexistente = mvc.perform(post("/api/usuarios/login").contentType(MediaType.APPLICATION_JSON)
                        .content(json("{\"email\":\"%s\",\"senha\":\"qualquer-coisa\"}", emailUnico())))
                .andExpect(status().isUnauthorized()).andReturn().getResponse().getContentAsString();

        assertThat(JsonPath.<String>read(senhaErrada, "$.message"))
                .isEqualTo(JsonPath.<String>read(emailInexistente, "$.message"));
    }

    @Test
    void usuarioInativoNaoConsegueLogarNemUsarTokenQueJaTinha() throws Exception {
        String email = emailUnico();
        cadastrar(email);
        Cookie cookie = login(email, SENHA);
        mvc.perform(get("/api/usuarios/me").cookie(cookie)).andExpect(status().isOk());

        jdbc.update("UPDATE usuario SET ativo = false WHERE email = ?", email);

        mvc.perform(get("/api/usuarios/me").cookie(cookie)).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/usuarios/login").contentType(MediaType.APPLICATION_JSON)
                        .content(json("{\"email\":\"%s\",\"senha\":\"%s\"}", email, SENHA)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void tokenTambemFuncionaComoBearerEMeDevolveOUsuario() throws Exception {
        String email = emailUnico();
        cadastrar(email);
        Cookie cookie = login(email, SENHA);

        mvc.perform(get("/api/usuarios/me").header("Authorization", "Bearer " + cookie.getValue()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(email));
        mvc.perform(get("/api/usuarios/me").header("Authorization", "Bearer lixo"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void logoutExpiraOCookie() throws Exception {
        mvc.perform(post("/api/usuarios/logout"))
                .andExpect(status().isNoContent())
                .andExpect(header().string("Set-Cookie", containsString("Max-Age=0")));
    }

    @Test
    void clienteSoConsultaOProprioCadastroPorUuid() throws Exception {
        Cookie ana = novoCliente();
        Cookie bia = novoCliente();
        String uuidDaAna = JsonPath.read(
                mvc.perform(get("/api/usuarios/me").cookie(ana)).andReturn().getResponse().getContentAsString(), "$.uuid");

        mvc.perform(get("/api/usuarios/" + uuidDaAna).cookie(ana)).andExpect(status().isOk());
        mvc.perform(get("/api/usuarios/" + uuidDaAna).cookie(bia)).andExpect(status().isForbidden());
        mvc.perform(get("/api/usuarios/" + uuidDaAna).cookie(loginAdmin())).andExpect(status().isOk());
        mvc.perform(get("/api/usuarios/" + UUID.randomUUID()).cookie(loginAdmin())).andExpect(status().isNotFound());
    }

    @Test
    void errosDoSpringMvcNaoViram500() throws Exception {
        Cookie admin = loginAdmin();

        mvc.perform(get("/api/servicos/abc").cookie(admin)).andExpect(status().isBadRequest());
        mvc.perform(get("/api/servicos/99999999").cookie(admin))
                .andExpect(status().isNotFound()).andExpect(jsonPath("$.status").value(404));
        mvc.perform(get("/api/rota-que-nao-existe").cookie(admin)).andExpect(status().isNotFound());
        mvc.perform(delete("/api/servicos").cookie(admin)).andExpect(status().isMethodNotAllowed());
        mvc.perform(post("/api/servicos").cookie(admin).contentType(MediaType.APPLICATION_JSON).content("{ isto nao e json"))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/servicos").cookie(admin).contentType(MediaType.APPLICATION_JSON).content("{\"valor\":\"abc\"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/agendamentos/horarios-disponiveis").cookie(admin))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/servicos").cookie(admin).contentType(MediaType.TEXT_PLAIN).content("x"))
                .andExpect(status().isUnsupportedMediaType());
    }

    // ============================ autorizacao por perfil ============================

    @Test
    void clienteNaoAcessaAreaAdminNemAlteraCatalogo() throws Exception {
        Cookie cliente = novoCliente();
        long servicoId = criarServico(loginAdmin(), 30);

        mvc.perform(get("/api/admin/dashboard").cookie(cliente))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.status").value(403));
        mvc.perform(get("/api/admin/clientes").cookie(cliente)).andExpect(status().isForbidden());
        mvc.perform(put("/api/admin/configuracoes").cookie(cliente).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());

        mvc.perform(post("/api/servicos").cookie(cliente).contentType(MediaType.APPLICATION_JSON).content(servicoJson(30)))
                .andExpect(status().isForbidden());
        mvc.perform(put("/api/servicos/" + servicoId).cookie(cliente).contentType(MediaType.APPLICATION_JSON).content(servicoJson(30)))
                .andExpect(status().isForbidden());
        mvc.perform(patch("/api/servicos/" + servicoId + "/desativar").cookie(cliente)).andExpect(status().isForbidden());
        mvc.perform(delete("/api/servicos/" + servicoId).cookie(cliente)).andExpect(status().isForbidden());
        mvc.perform(post("/api/profissionais").cookie(cliente).contentType(MediaType.APPLICATION_JSON)
                .content("{\"nome\":\"Invasor\"}")).andExpect(status().isForbidden());
        mvc.perform(get("/api/agendamentos/verificar-dependencia?id=1&tipo=servicos").cookie(cliente))
                .andExpect(status().isForbidden());

        // leitura do catalogo continua liberada para qualquer usuario logado
        mvc.perform(get("/api/servicos").cookie(cliente)).andExpect(status().isOk());
        mvc.perform(get("/api/profissionais").cookie(cliente)).andExpect(status().isOk());
    }

    // ============================ catalogo (admin) ============================

    @Test
    void adminGerenciaServicoComValidacaoEStatusCorretos() throws Exception {
        Cookie admin = loginAdmin();

        mvc.perform(post("/api/servicos").cookie(admin).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"\",\"valor\":-5,\"duracao\":0}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.nome").exists())
                .andExpect(jsonPath("$.campos.valor").exists())
                .andExpect(jsonPath("$.campos.duracao").exists());

        MvcResult criado = mvc.perform(post("/api/servicos").cookie(admin).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"Barba\",\"descricao\":\"Barba completa\",\"valor\":35.50,\"duracao\":30,\"ativo\":false}"))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", containsString("/api/servicos/")))
                .andExpect(jsonPath("$.valor").value(35.50))
                .andExpect(jsonPath("$.ativo").value(true)) // "ativo" do corpo e ignorado (sem mass assignment)
                .andReturn();
        long id = ((Number) JsonPath.read(criado.getResponse().getContentAsString(), "$.idServico")).longValue();

        mvc.perform(put("/api/servicos/" + id).cookie(admin).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"Barba premium\",\"valor\":50.00,\"duracao\":45}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value("Barba premium"))
                .andExpect(jsonPath("$.duracao").value(45));

        mvc.perform(patch("/api/servicos/" + id + "/desativar").cookie(admin)).andExpect(status().isNoContent());
        mvc.perform(get("/api/servicos/" + id).cookie(admin)).andExpect(jsonPath("$.ativo").value(false));
        // PUT nao reativa o servico desativado
        mvc.perform(put("/api/servicos/" + id).cookie(admin).contentType(MediaType.APPLICATION_JSON)
                .content("{\"nome\":\"Barba premium\",\"valor\":50.00,\"duracao\":45}")).andExpect(status().isOk());
        mvc.perform(get("/api/servicos/" + id).cookie(admin)).andExpect(jsonPath("$.ativo").value(false));
        mvc.perform(patch("/api/servicos/" + id + "/ativar").cookie(admin)).andExpect(status().isNoContent());
        mvc.perform(get("/api/servicos/" + id).cookie(admin)).andExpect(jsonPath("$.ativo").value(true));

        mvc.perform(delete("/api/servicos/" + id).cookie(admin)).andExpect(status().isNoContent());
        mvc.perform(get("/api/servicos/" + id).cookie(admin)).andExpect(status().isNotFound());
        mvc.perform(patch("/api/servicos/" + id + "/ativar").cookie(admin)).andExpect(status().isNotFound());
    }

    @Test
    void adminGerenciaProfissionalEVeContagemDeAgendamentos() throws Exception {
        Cookie admin = loginAdmin();
        long servico = criarServico(admin, 30);
        long pro = criarProfissional(admin);
        Cookie cliente = novoCliente();

        mvc.perform(get("/api/profissionais/" + pro).cookie(admin))
                .andExpect(status().isOk()).andExpect(jsonPath("$.numServicos").value(0));

        agendar(cliente, servico, pro, proximoDia(3).atTime(9, 0)).andExpect(status().isCreated());

        mvc.perform(get("/api/profissionais/" + pro).cookie(admin)).andExpect(jsonPath("$.numServicos").value(1));
        mvc.perform(put("/api/profissionais/" + pro).cookie(admin).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"Carlos Atualizado\",\"descricao\":\"nova\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value("Carlos Atualizado"))
                .andExpect(jsonPath("$.numServicos").value(1));
        mvc.perform(get("/api/profissionais").cookie(admin)).andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.idFuncionario==" + pro + ")].numServicos").value(hasItem(1)));
    }

    @Test
    void excluirServicoOuProfissionalComAgendamentosDa409() throws Exception {
        Cookie admin = loginAdmin();
        long servico = criarServico(admin, 30);
        long pro = criarProfissional(admin);
        agendar(novoCliente(), servico, pro, proximoDia(4).atTime(9, 0)).andExpect(status().isCreated());

        mvc.perform(delete("/api/servicos/" + servico).cookie(admin))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.status").value(409));
        mvc.perform(delete("/api/profissionais/" + pro).cookie(admin)).andExpect(status().isConflict());
        mvc.perform(get("/api/servicos/" + servico).cookie(admin)).andExpect(status().isOk());
    }

    // ============================ agendamentos ============================

    @Test
    void fluxoCompletoDeAgendamentoComDonoCancelamentoEConclusao() throws Exception {
        Cookie admin = loginAdmin();
        long servico = criarServico(admin, 30);
        long pro = criarProfissional(admin);
        Cookie ana = novoCliente();
        Cookie bia = novoCliente();
        var horario = proximoDia(5).atTime(10, 0);

        // o uuid do corpo (antigo contrato) e ignorado: o cliente e quem esta logado
        MvcResult criado = mvc.perform(post("/api/agendamentos").cookie(ana).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"uuid\":\"" + UUID.randomUUID() + "\",\"id_servico\":" + servico
                                + ",\"id_profissioanl\":" + pro + ",\"horario\":\"" + horario + "\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("Confirmado"))
                .andExpect(jsonPath("$.uuid_agendamento").exists())
                .andExpect(jsonPath("$.id_agendamento").exists())
                .andReturn();
        String uuid = JsonPath.read(criado.getResponse().getContentAsString(), "$.uuid_agendamento");
        assertThat(criado.getResponse().getHeader("Location")).endsWith("/api/agendamentos/" + uuid);

        // posse
        mvc.perform(get("/api/agendamentos/" + uuid).cookie(ana)).andExpect(status().isOk());
        mvc.perform(get("/api/agendamentos/" + uuid).cookie(bia)).andExpect(status().isForbidden());
        mvc.perform(delete("/api/agendamentos/" + uuid).cookie(bia)).andExpect(status().isForbidden());
        mvc.perform(patch("/api/agendamentos/" + uuid + "/concluir").cookie(ana)).andExpect(status().isForbidden());

        // listagens: cada cliente ve so o que e seu, mesmo tentando filtrar por outro
        mvc.perform(get("/api/agendamentos").cookie(ana)).andExpect(jsonPath("$[0].uuid_agendamento").value(uuid));
        mvc.perform(get("/api/agendamentos").cookie(bia)).andExpect(jsonPath("$[?(@.uuid_agendamento=='" + uuid + "')]").isEmpty());
        mvc.perform(get("/api/home").cookie(bia).param("usuarioId", "1"))
                .andExpect(jsonPath("$.meusAgendamentos[?(@.uuid_agendamento=='" + uuid + "')]").isEmpty())
                .andExpect(jsonPath("$.servicos").isArray())
                .andExpect(jsonPath("$.sistema.nomeEstudio").exists());
        mvc.perform(get("/api/agendamentos").cookie(admin)).andExpect(jsonPath("$[?(@.uuid_agendamento=='" + uuid + "')]").isNotEmpty());

        // horario ocupado nao aparece nos livres
        mvc.perform(get("/api/agendamentos/horarios-disponiveis").cookie(bia)
                        .param("profissionalId", String.valueOf(pro)).param("data", horario.toLocalDate().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", not(hasItem(horario.toString() + ":00"))))
                .andExpect(jsonPath("$.length()").value(19));

        // conflito no mesmo horario
        agendar(bia, servico, pro, horario).andExpect(status().isConflict());

        // cancelar libera o horario; cancelar de novo e regra de negocio
        mvc.perform(delete("/api/agendamentos/" + uuid).cookie(ana)).andExpect(status().isNoContent());
        mvc.perform(delete("/api/agendamentos/" + uuid).cookie(ana)).andExpect(status().isUnprocessableEntity());
        mvc.perform(get("/api/agendamentos/" + uuid).cookie(ana)).andExpect(jsonPath("$.status").value("Cancelado"));

        MvcResult novo = agendar(bia, servico, pro, horario).andExpect(status().isCreated()).andReturn();
        String uuidNovo = JsonPath.read(novo.getResponse().getContentAsString(), "$.uuid_agendamento");

        // concluir: so ADMIN; depois nao pode mais cancelar; entra no dashboard
        mvc.perform(patch("/api/agendamentos/" + uuidNovo + "/concluir").cookie(admin)).andExpect(status().isNoContent());
        mvc.perform(delete("/api/agendamentos/" + uuidNovo).cookie(bia)).andExpect(status().isUnprocessableEntity());
        mvc.perform(patch("/api/agendamentos/" + uuidNovo + "/concluir").cookie(admin)).andExpect(status().isUnprocessableEntity());

        mvc.perform(get("/api/admin/dashboard").cookie(admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalServicos").value(org.hamcrest.Matchers.greaterThanOrEqualTo(1)))
                .andExpect(jsonPath("$.faturamentoTotal").value(org.hamcrest.Matchers.greaterThan(0.0)))
                .andExpect(jsonPath("$.ticketMedio").isNumber())
                .andExpect(jsonPath("$.faturamentoMaximo").value(org.hamcrest.Matchers.greaterThanOrEqualTo(1.0)))
                .andExpect(jsonPath("$.desempenhoProfissionais[0].nome").exists())
                .andExpect(jsonPath("$.desempenhoProfissionais[0].faturamento").isNumber())
                .andExpect(jsonPath("$.mixServicos[0].servico").exists())
                .andExpect(jsonPath("$.mixServicos[0].quantidade").isNumber());
    }

    @Test
    void adminListaClientesComTotalDeAtendimentosConcluidos() throws Exception {
        Cookie admin = loginAdmin();
        long servico = criarServico(admin, 30);
        long pro = criarProfissional(admin);
        String email = emailUnico();
        cadastrar(email);
        Cookie cliente = login(email, SENHA);

        String uuid = JsonPath.read(
                agendar(cliente, servico, pro, proximoDia(6).atTime(11, 0)).andReturn().getResponse().getContentAsString(),
                "$.uuid_agendamento");
        mvc.perform(patch("/api/agendamentos/" + uuid + "/concluir").cookie(admin)).andExpect(status().isNoContent());

        mvc.perform(get("/api/admin/clientes").cookie(admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.email=='" + email + "')].totalServicos").value(hasItem(1)))
                // o admin nao e listado como cliente
                .andExpect(jsonPath("$[?(@.email=='" + ADMIN_EMAIL + "')]").isEmpty());
    }

    @Test
    void agendamentoRespeitaRegrasDeNegocio() throws Exception {
        Cookie admin = loginAdmin();
        Cookie cliente = novoCliente();
        long servico = criarServico(admin, 30);
        long servicoLongo = criarServico(admin, 120);
        long pro = criarProfissional(admin);
        LocalDate dia = proximoDia(7);

        agendar(cliente, servico, pro, LocalDate.now().minusDays(1).atTime(10, 0)).andExpect(status().isUnprocessableEntity());
        agendar(cliente, servico, pro, dia.atTime(3, 17)).andExpect(status().isUnprocessableEntity());
        agendar(cliente, servico, pro, dia.atTime(10, 10)).andExpect(status().isUnprocessableEntity());
        agendar(cliente, servicoLongo, pro, dia.atTime(17, 30)).andExpect(status().isUnprocessableEntity());
        agendar(cliente, 999999L, pro, dia.atTime(10, 0)).andExpect(status().isNotFound());
        agendar(cliente, servico, 999999L, dia.atTime(10, 0)).andExpect(status().isNotFound());

        mvc.perform(patch("/api/servicos/" + servico + "/desativar").cookie(admin)).andExpect(status().isNoContent());
        agendar(cliente, servico, pro, dia.atTime(10, 0)).andExpect(status().isUnprocessableEntity());
        mvc.perform(patch("/api/servicos/" + servico + "/ativar").cookie(admin)).andExpect(status().isNoContent());

        mvc.perform(patch("/api/profissionais/" + pro + "/desativar").cookie(admin)).andExpect(status().isNoContent());
        agendar(cliente, servico, pro, dia.atTime(10, 0)).andExpect(status().isUnprocessableEntity());
        mvc.perform(patch("/api/profissionais/" + pro + "/ativar").cookie(admin)).andExpect(status().isNoContent());

        mvc.perform(post("/api/agendamentos").cookie(cliente).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.id_servico").exists())   // chave = nome do campo no JSON
                .andExpect(jsonPath("$.campos.id_profissional").exists())
                .andExpect(jsonPath("$.campos.horario").exists())
                .andExpect(jsonPath("$.campos.length()").value(3));

        // servico de 2h as 10:00 ocupa 10:00-12:00: 11:00 conflita, 12:00 nao
        agendar(cliente, servicoLongo, pro, dia.atTime(10, 0)).andExpect(status().isCreated());
        agendar(cliente, servico, pro, dia.atTime(11, 0)).andExpect(status().isConflict());
        agendar(cliente, servico, pro, dia.atTime(12, 0)).andExpect(status().isCreated());
    }

    @Test
    void doisClientesNoMesmoHorarioAoMesmoTempoSoUmGanha() throws Exception {
        Cookie admin = loginAdmin();
        long servico = criarServico(admin, 30);
        long pro = criarProfissional(admin);
        List<Cookie> clientes = List.of(novoCliente(), novoCliente(), novoCliente(), novoCliente());
        var horario = proximoDia(8).atTime(15, 0);

        ExecutorService pool = Executors.newFixedThreadPool(clientes.size());
        CountDownLatch largada = new CountDownLatch(1);
        List<Future<Integer>> resultados = new ArrayList<>();
        for (Cookie cliente : clientes) {
            Callable<Integer> tarefa = () -> {
                largada.await();
                return agendar(cliente, servico, pro, horario).andReturn().getResponse().getStatus();
            };
            resultados.add(pool.submit(tarefa));
        }
        largada.countDown();
        List<Integer> statuses = new ArrayList<>();
        for (Future<Integer> resultado : resultados) {
            statuses.add(resultado.get());
        }
        pool.shutdown();

        assertThat(statuses).containsOnlyOnce(201);
        assertThat(statuses.stream().filter(s -> s == 409)).hasSize(clientes.size() - 1);
    }

    // ============================ configuracoes ============================

    @Test
    void adminAtualizaConfiguracoesEValidaEntrada() throws Exception {
        Cookie admin = loginAdmin();

        mvc.perform(put("/api/admin/configuracoes").cookie(admin).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nomeEstudio":"X","corPrincipal":"vermelho","tipografia":"Roboto",
                                 "emailPublico":"nao-e-email","telefone":"1","endereco":"","instagram":"@x"}"""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.corPrincipal").exists())
                .andExpect(jsonPath("$.campos.emailPublico").exists());

        mvc.perform(put("/api/admin/configuracoes").cookie(admin).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nomeEstudio":"Barbearia Teste","corPrincipal":"#1A1A1A","tipografia":"Inter",
                                 "emailPublico":"contato@teste.com","telefone":"(51) 99999-0000",
                                 "endereco":"Rua A, 1","instagram":"@teste"}"""))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nomeEstudio").value("Barbearia Teste"));

        mvc.perform(get("/api/admin/configuracoes").cookie(admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.corPrincipal").value("#1A1A1A"));
    }

    // ============================ documentacao ============================

    @Test
    void swaggerEOpenApiSaoPublicosEDocumentamErrosESeguranca() throws Exception {
        String docs = mvc.perform(get("/api-docs"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        assertThat(docs).contains("API Barbearia", "cookieAuth", "bearerAuth", "ErroResponseDTO", "ErroValidacaoDTO",
                "/api/agendamentos/{uuid}", "Agendamentos", "horarios-disponiveis");
        // login e cadastro sao publicos: nao anunciam 401/403 de "nao autenticado"
        assertThat((List<?>) JsonPath.read(docs, "$.paths['/api/usuarios/login'].post.security")).isEmpty();
        assertThat((Object) JsonPath.read(docs, "$.paths['/api/servicos'].get.responses['401']")).isNotNull();
        assertThat((Object) JsonPath.read(docs, "$.paths['/api/servicos'].post.responses['201']")).isNotNull();

        mvc.perform(get("/swagger-ui/index.html")).andExpect(status().isOk());
    }

    @Test
    void corsPermiteSoAsOrigensConfiguradasEOMetodoPatch() throws Exception {
        mvc.perform(options("/api/servicos/1/ativar")
                        .header("Origin", "http://localhost:5173")
                        .header("Access-Control-Request-Method", "PATCH"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:5173"))
                .andExpect(header().string("Access-Control-Allow-Credentials", "true"));

        mvc.perform(options("/api/servicos/1/ativar")
                        .header("Origin", "http://site-malicioso.com")
                        .header("Access-Control-Request-Method", "PATCH"))
                .andExpect(status().isForbidden());
    }

    // ============================ helpers ============================

    private static long contador = 0;

    private static synchronized String emailUnico() {
        return "t" + System.nanoTime() % 1_000_000_000L + "-" + (++contador) + "@teste.com";
    }

    private static String json(String modelo, Object... args) {
        return modelo.formatted(args);
    }

    private static LocalDate proximoDia(int diasAFrente) {
        return LocalDate.now().plusDays(diasAFrente);
    }

    private void cadastrar(String email) throws Exception {
        mvc.perform(post("/api/usuarios").contentType(MediaType.APPLICATION_JSON)
                        .content(json("{\"nome\":\"Teste\",\"email\":\"%s\",\"senha\":\"%s\"}", email, SENHA)))
                .andExpect(status().isCreated());
    }

    private Cookie login(String email, String senha) throws Exception {
        MvcResult resultado = mvc.perform(post("/api/usuarios/login").contentType(MediaType.APPLICATION_JSON)
                        .content(json("{\"email\":\"%s\",\"senha\":\"%s\"}", email, senha)))
                .andExpect(status().isOk()).andReturn();
        Cookie cookie = resultado.getResponse().getCookie("token");
        assertThat(cookie).isNotNull();
        return cookie;
    }

    private Cookie loginAdmin() throws Exception {
        return login(ADMIN_EMAIL, ADMIN_SENHA);
    }

    private Cookie novoCliente() throws Exception {
        String email = emailUnico();
        cadastrar(email);
        return login(email, SENHA);
    }

    private static String servicoJson(int duracao) {
        return "{\"nome\":\"Servico " + System.nanoTime() % 100000 + "\",\"descricao\":\"d\",\"valor\":40.00,\"duracao\":" + duracao + "}";
    }

    private long criarServico(Cookie admin, int duracao) throws Exception {
        String corpo = mvc.perform(post("/api/servicos").cookie(admin).contentType(MediaType.APPLICATION_JSON)
                        .content(servicoJson(duracao)))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(corpo, "$.idServico")).longValue();
    }

    private long criarProfissional(Cookie admin) throws Exception {
        String corpo = mvc.perform(post("/api/profissionais").cookie(admin).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"Pro " + System.nanoTime() % 100000 + "\",\"descricao\":\"barbeiro\"}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(corpo, "$.idFuncionario")).longValue();
    }

    private org.springframework.test.web.servlet.ResultActions agendar(
            Cookie cliente, long servico, long pro, java.time.LocalDateTime horario) throws Exception {
        MockHttpServletRequestBuilder requisicao = post("/api/agendamentos").cookie(cliente)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"id_servico\":" + servico + ",\"id_profissional\":" + pro + ",\"horario\":\"" + horario + "\"}");
        return mvc.perform(requisicao);
    }
}
