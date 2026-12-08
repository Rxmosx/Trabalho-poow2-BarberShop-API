# API Barbearia

API REST de agendamento de serviços de barbearia.

## Rodando com Docker

Copie `.env.example` para `.env`, preencha `DB_PASSWORD`, `JWT_SECRET`, `ADMIN_EMAIL` e `ADMIN_PASSWORD`, e rode:

```bash
docker compose up --build
```

A API fica em `http://localhost:8080` e o banco em `localhost:5433`. Para parar, `docker compose down` (com `-v` os dados são apagados).

## Requisições de teste

Requisições para teste no Postman, na ordem abaixo. O admin é criado na subida do app a partir de `ADMIN_EMAIL` e `ADMIN_PASSWORD`.

### Como ADMIN

| Requisição | Corpo | Esperado |
|---|---|---|
| `POST /api/usuarios/login` | `{"email":"<ADMIN_EMAIL>","senha":"<ADMIN_PASSWORD>"}` | 200, com cookie `token` |
| `POST /api/servicos` | `{"nome":"Corte","descricao":"","valor":45.00,"duracao":30}` | 201 (anote o `idServico`) |
| `POST /api/profissionais` | `{"nome":"Carlos","descricao":"Barba e cabelo"}` | 201 (anote o `idProfissional`) |

### Como cliente

| Requisição | Corpo | Esperado |
|---|---|---|
| `POST /api/usuarios` | `{"nome":"Maria","email":"maria@email.com","senha":"senhaSegura123"}` | 201 |
| `POST /api/usuarios/login` | `{"email":"maria@email.com","senha":"senhaSegura123"}` | 200, com cookie `token` |
| `POST /api/agendamentos` | `{"idServico":1,"idProfissional":1,"horario":"2030-01-15T10:00:00"}` | 201 (anote o `uuidAgendamento`) |
| `POST /api/agendamentos` | o mesmo corpo da anterior | 409, horário ocupado |
| `DELETE /api/agendamentos/{uuid}` | – | 204 |
| `GET /api/admin/dashboard` | – | 403 |
