CREATE TABLE tipo_item (
    id              BIGSERIAL PRIMARY KEY,
    nome            VARCHAR(80)   NOT NULL UNIQUE,
    categoria       VARCHAR(20)   NOT NULL CHECK (categoria IN ('EQUIPAMENTO', 'MATERIAL')),
    unidade         VARCHAR(10)   NOT NULL CHECK (unidade IN ('UN', 'M')),
    estoque_minimo  NUMERIC(12,2) NOT NULL DEFAULT 0 CHECK (estoque_minimo >= 0),
    ativo           BOOLEAN       NOT NULL DEFAULT TRUE,
    CONSTRAINT ck_equipamento_por_unidade CHECK (categoria <> 'EQUIPAMENTO' OR unidade = 'UN')
);

-- Cada ONU/roteador, rastreado pelo número de série. Uma linha por equipamento
-- garante que ele esteja em um único lugar por vez.
CREATE TABLE equipamento (
    id            BIGSERIAL PRIMARY KEY,
    tipo_item_id  BIGINT       NOT NULL REFERENCES tipo_item (id),
    numero_serie  VARCHAR(60)  NOT NULL UNIQUE,
    local         VARCHAR(20)  NOT NULL,
    tecnico_id    BIGINT       REFERENCES tecnico (id),
    cliente_id    BIGINT       REFERENCES cliente (id),
    estado        VARCHAR(20)  NOT NULL CHECK (estado IN ('FUNCIONANDO', 'DEFEITO')),
    criado_em     TIMESTAMPTZ  NOT NULL,
    versao        BIGINT       NOT NULL DEFAULT 0,
    CONSTRAINT ck_equipamento_local CHECK (
        (local = 'ALMOXARIFADO' AND tecnico_id IS NULL AND cliente_id IS NULL) OR
        (local = 'TECNICO' AND tecnico_id IS NOT NULL AND cliente_id IS NULL) OR
        (local = 'CLIENTE' AND cliente_id IS NOT NULL AND tecnico_id IS NULL))
);
CREATE INDEX idx_equipamento_local ON equipamento (local, tecnico_id);
CREATE INDEX idx_equipamento_cliente ON equipamento (cliente_id);

-- Saldo de materiais por quantidade. tecnico_id nulo = almoxarifado.
-- Atualizado somente junto com uma movimentação, na mesma transação.
CREATE TABLE saldo_material (
    id            BIGSERIAL PRIMARY KEY,
    tipo_item_id  BIGINT        NOT NULL REFERENCES tipo_item (id),
    tecnico_id    BIGINT        REFERENCES tecnico (id),
    quantidade    NUMERIC(12,2) NOT NULL CHECK (quantidade >= 0),
    versao        BIGINT        NOT NULL DEFAULT 0,
    CONSTRAINT uk_saldo_local UNIQUE NULLS NOT DISTINCT (tipo_item_id, tecnico_id)
);

CREATE TABLE movimentacao (
    id                 BIGSERIAL PRIMARY KEY,
    tipo               VARCHAR(30)   NOT NULL,
    tipo_item_id       BIGINT        NOT NULL REFERENCES tipo_item (id),
    equipamento_id     BIGINT        REFERENCES equipamento (id),
    quantidade         NUMERIC(12,2) NOT NULL CHECK (quantidade > 0),
    origem_local       VARCHAR(20)   NOT NULL,
    origem_tecnico_id  BIGINT        REFERENCES tecnico (id),
    origem_cliente_id  BIGINT        REFERENCES cliente (id),
    destino_local      VARCHAR(20)   NOT NULL,
    destino_tecnico_id BIGINT        REFERENCES tecnico (id),
    destino_cliente_id BIGINT        REFERENCES cliente (id),
    ordem_servico_id   BIGINT        REFERENCES ordem_servico (id),
    usuario_id         BIGINT        NOT NULL REFERENCES usuario (id),
    criado_em          TIMESTAMPTZ   NOT NULL,
    observacao         VARCHAR(500)
);
CREATE INDEX idx_mov_equipamento ON movimentacao (equipamento_id);
CREATE INDEX idx_mov_tipo_item ON movimentacao (tipo_item_id, criado_em);
CREATE INDEX idx_mov_ordem ON movimentacao (ordem_servico_id);

-- O registro de movimentações é imutável: nem a aplicação nem um UPDATE manual alteram o passado.
CREATE FUNCTION impedir_alteracao_movimentacao() RETURNS trigger AS $$
BEGIN
    RAISE EXCEPTION 'Movimentações são imutáveis';
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_movimentacao_imutavel
    BEFORE UPDATE OR DELETE ON movimentacao
    FOR EACH ROW EXECUTE FUNCTION impedir_alteracao_movimentacao();
