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
| Módulo 3: checklist de instalação e fotos (API REST) | Pronto |
| Landing page | A fazer |

## Tecnologias

Java 21, Spring Boot 3 (Web, Data JPA, Security, Validation), Hibernate, PostgreSQL, Flyway, JWT (Spring Security OAuth2 Resource Server), AWS SDK S3 com MinIO, OpenAPI/Swagger UI, JUnit 5, Mockito, Testcontainers, Maven, Docker Compose e GitHub Actions.

## Arquitetura

Monólito modular: um pacote por módulo, cada um com as camadas `dominio`, `repositorio`, `servico` e `web`.

```
br.com.jnet.sgt
├── auth        usuários, login e emissão do token JWT
├── comum       exceções e tratamento de erros (RFC 7807)
├── config      segurança e OpenAPI
├── ordens      Módulo 1: clientes, técnicos, ordens de serviço, histórico de status
├── estoque     Módulo 2: tipos de item, equipamentos, saldos e movimentações
├── checklist   Módulo 3: modelos de checklist, preenchimento, fotos (S3) e alertas de sinal
└── demo        dados fictícios para demonstração (perfil "demo")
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

### Checklist

- Cada tipo de ordem tem um modelo de checklist que o administrador configura. Ao salvar, o checklist guarda uma cópia dos itens, então mudar o modelo depois não altera atendimentos antigos.
- A regra "só conclui com checklist completo e pelo menos uma foto" segue a inversão de dependência. O Módulo 1 declara a interface `RequisitoConclusao` e o Módulo 3 a implementa, de modo que o pacote `ordens` não conhece o `checklist`.
- As fotos são reduzidas para no máximo 1600 px e regravadas em JPEG no servidor (uma foto de celular de 4 MB fica com cerca de 300 KB). O arquivo vai para o armazenamento S3 e só os metadados ficam no banco. Se a transação falhar, o arquivo enviado é apagado.
- Sinal óptico fora da faixa configurável (padrão de -27 a -8 dBm) gera, na conclusão, um alerta para o escritório.
- Os materiais usados no atendimento são informados na conclusão da ordem (`materiaisUsados`) e dão baixa no estoque do técnico (Módulo 2).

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

Para subir com dados fictícios de demonstração, use o perfil `demo`:

```bash
SPRING_PROFILES_ACTIVE=demo docker compose --profile app up --build
```

- API: http://localhost:8080
- Swagger UI: http://localhost:8080/swagger-ui.html
- Na primeira subida é criado o administrador `admin@jnet.local` com a senha `admin123`. Para mudar, use as variáveis `ADMIN_EMAIL` e `ADMIN_SENHA`. Em produção, defina também `JWT_SECRET`.

## Roteiro de teste pelo Swagger (perfil demo)

1. Abra o Swagger UI e chame `POST /api/auth/login` com `{"email":"admin@jnet.local","senha":"admin123"}`.
2. Copie o `token`, clique em **Authorize** (cadeado) e cole.
3. Experimente:
   - `GET /api/ordens/agenda`: agenda de hoje dos três técnicos;
   - `GET /api/ordens/{id}/historico`: quem mudou cada status;
   - `GET /api/checklist/alertas`: a OS 2 foi concluída com sinal de -28,6 dBm;
   - `GET /api/estoque/alertas`: esticador abaixo do mínimo;
   - `GET /api/estoque/equipamentos/ONU-DEMO-01/movimentacoes`: o caminho da ONU, da compra até o cliente;
   - `GET /api/ordens/1/fotos/1/arquivo`: uma das fotos.
4. Faça login como técnico (`joao@jnet.local`, senha `tecnico123`), autorize com o novo token e termine a OS 3:
   - `GET /api/ordens/3/checklist` mostra o que falta;
   - `PUT /api/ordens/3/checklist` completa o checklist;
   - `POST /api/ordens/3/status` com `{"status":"CONCLUIDA","equipamentosInstalados":["ONU-DEMO-02"]}` conclui a ordem.

Para ver os arquivos das fotos, o console do MinIO fica em http://localhost:9001 (usuário `sgt`, senha `sgt-minio-dev`).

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

## Endpoints do Módulo 3

| Método | Caminho | Quem |
|---|---|---|
| GET, PUT | `/api/ordens/{id}/checklist` | admin ou técnico da ordem |
| POST, GET | `/api/ordens/{id}/fotos` (multipart: `arquivo`, `tipo`) | admin ou técnico da ordem |
| GET | `/api/ordens/{id}/fotos/{fotoId}/arquivo` (image/jpeg) | admin ou técnico da ordem |
| DELETE | `/api/ordens/{id}/fotos/{fotoId}` | admin ou técnico da ordem |
| GET, PUT | `/api/checklist/modelos`, `/api/checklist/modelos/{tipoOrdem}` | admin |
| GET, PUT | `/api/checklist/faixa-sinal` | admin |
| GET | `/api/checklist/alertas?apenasPendentes=true` | admin |
| POST | `/api/checklist/alertas/{id}/leitura` | admin |
