# SGT J.NET

Sistema web em Java e Spring Boot para organizar o trabalho técnico de um provedor de internet: ordens de serviço, estoque de equipamentos e checklist de instalação em campo, mais uma landing page que apresenta o produto.

A especificação completa está em [docs/especificacao.md](docs/especificacao.md).

## Situação

| Parte | Situação |
|---|---|
| Base (Spring Boot, Flyway, JWT, OpenAPI, Docker, CI) | Pronta |
| Módulo 1: ordens de serviço e agenda (API REST) | Pronto |
| Módulo 1: telas Thymeleaf + HTMX | A fazer |
| Módulo 2: estoque de equipamentos (API REST) | Pronto |
| Módulo 3: checklist de instalação | A fazer |
| Landing page | A fazer |

## Tecnologias

Java 21, Spring Boot 3 (Web, Data JPA, Security, Validation), Hibernate, PostgreSQL, Flyway, JWT (Spring Security OAuth2 Resource Server), OpenAPI/Swagger UI, JUnit 5, Mockito, Testcontainers, Maven, Docker Compose e GitHub Actions.

## Arquitetura

Monólito modular: um pacote por módulo, cada um com as camadas `dominio`, `repositorio`, `servico` e `web`.

```
br.com.jnet.sgt
├── auth        usuários, login e emissão do token JWT
├── comum       exceções e tratamento de erros (RFC 7807)
├── config      segurança e OpenAPI
├── ordens      Módulo 1: clientes, técnicos, ordens de serviço, histórico de status
├── estoque     Módulo 2: tipos de item, equipamentos, saldos e movimentações
└── checklist   Módulo 3
```

As regras de transição de status ficam na entidade `OrdemServico`, e não no serviço. Assim valem para qualquer caminho de entrada (API, telas, testes):

```
ABERTA ──► AGENDADA ──► EM_ANDAMENTO ──► CONCLUIDA
   │           │              │
   └───────────┴──────────────┴──► CANCELADA (exige motivo)
```

Uma ordem concluída não volta a Aberta. A reabertura cria uma nova ordem ligada à anterior (`ordemOrigemId`). Cada mudança de status grava um registro em `historico_status`, com o autor e a data e hora.

### Estoque

- Cada movimentação gera um registro imutável em `movimentacao`. Uma trigger no PostgreSQL recusa `UPDATE` e `DELETE`.
- Equipamentos têm uma linha cada, com o lugar atual (almoxarifado, técnico ou cliente). Por isso o número de série nunca está em dois lugares ao mesmo tempo.
- Materiais têm saldo por lugar em `saldo_material`, alterado só junto com uma movimentação. O teste de integração confere que esse saldo é igual ao recalculado a partir das movimentações.
- `@Version` (lock otimista) em `Equipamento` e `SaldoMaterial`: de duas saídas simultâneas do mesmo item, a segunda recebe HTTP 409. Veja `ConcorrenciaEstoqueIT`.
- Os módulos se comunicam por evento. Ao concluir uma ordem, o Módulo 1 publica `OrdemConcluidaEvent`, e o estoque dá baixa no que foi instalado, retirado e gasto. O ouvinte é síncrono e roda na mesma transação: se a baixa falhar, a ordem não é concluída.

## Como rodar

Requisitos: Java 21 ou mais recente e Docker.

```bash
# Banco e MinIO em contêiner, aplicação pela IDE ou pelo Maven
docker compose up -d postgres minio
./mvnw spring-boot:run

# Ou tudo em contêiner
docker compose --profile app up --build
```

Se as portas 5432 ou 8080 já estiverem em uso, troque-as com `PG_PORT=55432 APP_PORT=18080 docker compose ...`.

- API: http://localhost:8080
- Swagger UI: http://localhost:8080/swagger-ui.html
- Na primeira subida é criado o administrador `admin@jnet.local` com a senha `admin123`. Para mudar, use as variáveis `ADMIN_EMAIL` e `ADMIN_SENHA`. Em produção, defina também `JWT_SECRET`.

## Testes

```bash
./mvnw test     # unitários (JUnit 5 + Mockito)
./mvnw verify   # unitários + integração com PostgreSQL real (Testcontainers, precisa do Docker)
```

## Endpoints do Módulo 1

| Método | Caminho | Quem |
|---|---|---|
| POST | `/api/auth/login` | público |
| POST, GET, PUT | `/api/clientes`, `/api/clientes/{id}` | admin |
| GET | `/api/clientes/{id}/ordens` (histórico do cliente) | admin |
| POST, GET, PUT | `/api/tecnicos`, `/api/tecnicos/{id}` | admin |
| POST | `/api/ordens` (abrir) | admin |
| GET | `/api/ordens?status=&tipo=&tecnicoId=&clienteId=&dataDe=&dataAte=` | admin |
| GET | `/api/ordens/agenda?data=&tecnicoId=` (visão do escritório) | admin |
| GET | `/api/ordens/minha-agenda?data=` | técnico |
| GET | `/api/ordens/{id}`, `/api/ordens/{id}/historico` | admin ou técnico da ordem |
| POST | `/api/ordens/{id}/atribuicao` | admin |
| POST | `/api/ordens/{id}/status` (Em andamento, Concluída; na conclusão, equipamentos instalados e retirados e materiais usados) | admin ou técnico da ordem |
| POST | `/api/ordens/{id}/cancelamento` | admin |
| POST | `/api/ordens/{id}/reabertura` | admin |

## Endpoints do Módulo 2

| Método | Caminho | Quem |
|---|---|---|
| POST, PUT | `/api/estoque/tipos-item`, `/api/estoque/tipos-item/{id}` | admin |
| GET | `/api/estoque/tipos-item` | autenticado |
| POST | `/api/estoque/entradas` (compra) | admin |
| POST | `/api/estoque/saidas` (almoxarifado → técnico) | admin |
| POST | `/api/estoque/devolucoes` (técnico → almoxarifado) | admin |
| POST | `/api/estoque/retiradas` (cliente → almoxarifado, com estado) | admin |
| GET | `/api/estoque/saldos`, `/api/estoque/alertas` (abaixo do mínimo) | admin |
| GET | `/api/estoque/tecnicos/{id}` | admin |
| GET | `/api/estoque/meu-estoque` | técnico |
| GET | `/api/estoque/equipamentos?numeroSerie=&local=&estado=&tecnicoId=&clienteId=` | admin |
| GET | `/api/estoque/equipamentos/{numeroSerie}/movimentacoes` (rastreio) | admin |
| GET | `/api/estoque/movimentacoes?tipo=&tipoItemId=&tecnicoId=&ordemServicoId=&dataDe=&dataAte=` | admin |
