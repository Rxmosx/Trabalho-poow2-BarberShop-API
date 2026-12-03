# API Barbearia

API REST de agendamento de serviços de barbearia (Spring Boot 4, Spring Data JPA, Spring Security + JWT, PostgreSQL, Flyway, SpringDoc).

## Como rodar

1. Crie o banco: `createdb barbershop` (PostgreSQL 13+).
2. Copie `.env.example` para `.env` e preencha (`DB_USERNAME`, `DB_PASSWORD`, `JWT_SECRET`; opcionalmente `ADMIN_EMAIL` e `ADMIN_PASSWORD`).
3. `./mvnw spring-boot:run` (perfil de desenvolvimento, com SQL e logs de segurança: `SPRING_PROFILES_ACTIVE=dev`).

O schema é criado e atualizado pelo **Flyway** (`src/main/resources/db/migration`); o Hibernate só valida (`ddl-auto=validate`).
Um banco que já existia (criado antes pelo `ddl-auto=update`) é adotado automaticamente: o Flyway o marca como versão 1 e aplica apenas as migrations seguintes.

- Swagger UI: <http://localhost:8080/swagger-ui.html>
- OpenAPI JSON: <http://localhost:8080/api-docs>

## Autenticação e perfis

- `POST /api/usuarios` cadastra um **CLIENTE**; `POST /api/usuarios/login` devolve o usuário e grava o JWT num cookie HttpOnly (`token`). Também vale `Authorization: Bearer <jwt>`.
- O primeiro **ADMIN** é criado na subida se `ADMIN_EMAIL` e `ADMIN_PASSWORD` estiverem definidos.
- CLIENTE: lê o catálogo, cria/consulta/cancela **os próprios** agendamentos. ADMIN: tudo isso, mais escrita no catálogo, `/api/admin/**`, listar todos os agendamentos e marcar como concluído.

## Regras de agendamento

- Grade: 08:00–17:30, a cada 30 min (`barbearia.agenda.*`). O serviço precisa terminar até o fechamento (18:00).
- Um profissional não pode ter dois agendamentos ativos sobrepostos (considera a duração do serviço); o banco garante isso com índice único, mesmo sob concorrência.
- Serviço e profissional precisam estar ativos. Só agendamentos `Confirmado` podem ser cancelados ou concluídos; só os `Concluido` entram no dashboard.

## Testes

```bash
./mvnw test                      # unitários (não precisam de banco); os de integração são pulados
TEST_DB_URL=jdbc:postgresql://localhost:5432/barbershop_test \
TEST_DB_USERNAME=postgres TEST_DB_PASSWORD=... ./mvnw test   # todos, contra um PostgreSQL descartável
```

Use um banco **só para testes**: os testes de integração criam usuários, serviços e agendamentos reais nele.

## Configuração (variáveis de ambiente)

| Variável | Padrão | Uso |
|---|---|---|
| `DB_URL` | `jdbc:postgresql://localhost:5432/barbershop` | conexão |
| `DB_USERNAME` / `DB_PASSWORD` | – | credenciais |
| `JWT_SECRET` | – (obrigatória) | assinatura do JWT; use 32+ caracteres aleatórios |
| `JWT_EXPIRATION` | `8h` | validade do token e do cookie |
| `COOKIE_SECURE` | `false` | `true` em produção (HTTPS) |
| `CORS_ORIGINS` | `http://localhost:5173` | origens do front, separadas por vírgula |
| `ADMIN_EMAIL` / `ADMIN_PASSWORD` | – | cria o primeiro admin |
| `SWAGGER_ENABLED` | `true` | desligue em produção se preferir |
