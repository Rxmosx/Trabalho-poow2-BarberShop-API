# API Barbearia

API REST de agendamento de serviços de barbearia.

## Requisições de teste

Requisições para teste no Postman

### Sem login

| Requisição | Corpo | Esperado |
|---|---|---|
| `POST /api/usuarios` | `{"nome":"Maria","email":"maria@email.com","senha":"senhaSegura123"}` | 201 |
| `POST /api/usuarios/login` | `{"email":"maria@email.com","senha":"senhaSegura123"}` | 200, com cookie `token` |
| `POST /api/usuarios/login` | `{"email":"maria@email.com","senha":"errada123"}` | 401 |
| `GET /api/usuarios/me` | – | 401 |

### Logado como cliente

| Requisição | Corpo | Esperado |
|---|---|---|
| `GET /api/usuarios/me` | – | 200 |
| `GET /api/home` | – | 200 |
| `GET /api/servicos` | – | 200 (anote um `idServico`) |
| `GET /api/profissionais` | – | 200 (anote um `idFuncionario`) |
| `GET /api/agendamentos/horarios-disponiveis?profissionalId=1&data=2030-01-15&servicoId=1` | – | 200, com lista de horários |
| `POST /api/agendamentos` | `{"id_servico":1,"id_profissional":1,"horario":"2030-01-15T10:00:00"}` | 201 (anote o `uuid_agendamento`) |
| `POST /api/agendamentos` | o mesmo corpo da anterior | 409, horário ocupado |
| `POST /api/agendamentos` | `{"id_servico":1,"id_profissional":1,"horario":"2030-01-15T10:10:00"}` | 422, fora da grade |
| `GET /api/agendamentos` | – | 200 |
| `GET /api/agendamentos/{uuid}` | – | 200 |
| `DELETE /api/agendamentos/{uuid}` | – | 204 |
| `GET /api/admin/dashboard` | – | 403 |
| `POST /api/servicos` | `{"nome":"Corte","descricao":"","valor":45.00,"duracao":30}` | 403 |

### Logado como ADMIN

| Requisição | Corpo | Esperado |
|---|---|---|
| `POST /api/servicos` | `{"nome":"Corte","descricao":"","valor":45.00,"duracao":30}` | 201 |
| `PUT /api/servicos/{id}` | `{"nome":"Corte v2","descricao":"","valor":55.50,"duracao":40}` | 200 |
| `PATCH /api/servicos/{id}/desativar` | – | 204 |
| `POST /api/profissionais` | `{"nome":"Carlos","descricao":"Barba e cabelo"}` | 201 |
| `PATCH /api/agendamentos/{uuid}/concluir` | – | 204 |
| `GET /api/agendamentos/verificar-dependencia?id=1&tipo=servicos` | – | 409 se houver agendamento Confirmado, senão 200 |
| `GET /api/admin/dashboard` | – | 200 |
| `GET /api/admin/clientes` | – | 200 |
| `PUT /api/admin/configuracoes` | `{"nomeEstudio":"Barbearia","corPrincipal":"#1A1A1A","tipografia":"Inter","emailPublico":"contato@barbearia.com","telefone":"11999999999","endereco":"Rua A, 1","instagram":"@barbearia"}` | 200 |
