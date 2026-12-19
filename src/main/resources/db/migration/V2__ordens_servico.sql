CREATE TABLE cliente (
    id         BIGSERIAL PRIMARY KEY,
    nome       VARCHAR(120) NOT NULL,
    endereco   VARCHAR(255) NOT NULL,
    telefone   VARCHAR(30)  NOT NULL,
    plano      VARCHAR(60)  NOT NULL,
    criado_em  TIMESTAMPTZ  NOT NULL DEFAULT now()
);
CREATE INDEX idx_cliente_nome ON cliente (lower(nome));

CREATE TABLE tecnico (
    id          BIGSERIAL PRIMARY KEY,
    nome        VARCHAR(120) NOT NULL,
    telefone    VARCHAR(30)  NOT NULL,
    ativo       BOOLEAN      NOT NULL DEFAULT TRUE,
    usuario_id  BIGINT       NOT NULL UNIQUE REFERENCES usuario (id)
);

CREATE TABLE ordem_servico (
    id                   BIGSERIAL PRIMARY KEY,
    cliente_id           BIGINT       NOT NULL REFERENCES cliente (id),
    tipo                 VARCHAR(30)  NOT NULL CHECK (tipo IN
                           ('INSTALACAO', 'MANUTENCAO', 'TROCA_EQUIPAMENTO', 'MUDANCA_ENDERECO', 'RETIRADA')),
    status               VARCHAR(20)  NOT NULL CHECK (status IN
                           ('ABERTA', 'AGENDADA', 'EM_ANDAMENTO', 'CONCLUIDA', 'CANCELADA')),
    descricao            VARCHAR(1000),
    tecnico_id           BIGINT       REFERENCES tecnico (id),
    data_agendada        DATE,
    periodo              VARCHAR(10)  CHECK (periodo IN ('MANHA', 'TARDE')),
    motivo_cancelamento  VARCHAR(500),
    ordem_origem_id      BIGINT       REFERENCES ordem_servico (id),
    criado_em            TIMESTAMPTZ  NOT NULL,
    atualizado_em        TIMESTAMPTZ  NOT NULL,
    versao               BIGINT       NOT NULL DEFAULT 0,
    CONSTRAINT ck_cancelamento_com_motivo
        CHECK (status <> 'CANCELADA' OR motivo_cancelamento IS NOT NULL)
);
CREATE INDEX idx_os_status ON ordem_servico (status);
CREATE INDEX idx_os_cliente ON ordem_servico (cliente_id);
CREATE INDEX idx_os_agenda ON ordem_servico (tecnico_id, data_agendada);

CREATE TABLE historico_status (
    id                BIGSERIAL PRIMARY KEY,
    ordem_servico_id  BIGINT      NOT NULL REFERENCES ordem_servico (id),
    status_anterior   VARCHAR(20),
    status_novo       VARCHAR(20) NOT NULL,
    alterado_por_id   BIGINT      NOT NULL REFERENCES usuario (id),
    alterado_em       TIMESTAMPTZ NOT NULL,
    observacao        VARCHAR(500)
);
CREATE INDEX idx_historico_ordem ON historico_status (ordem_servico_id);
