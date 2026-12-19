-- Modelo de checklist por tipo de ordem, configurável pelo administrador
CREATE TABLE modelo_checklist (
    id              BIGSERIAL PRIMARY KEY,
    tipo_ordem      VARCHAR(30) NOT NULL UNIQUE,
    exige_medicoes  BOOLEAN     NOT NULL DEFAULT FALSE,
    atualizado_em   TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE item_checklist (
    id           BIGSERIAL PRIMARY KEY,
    modelo_id    BIGINT       NOT NULL REFERENCES modelo_checklist (id) ON DELETE CASCADE,
    descricao    VARCHAR(120) NOT NULL,
    obrigatorio  BOOLEAN      NOT NULL DEFAULT TRUE,
    posicao      INT          NOT NULL
);

CREATE TABLE checklist_preenchido (
    id                BIGSERIAL PRIMARY KEY,
    ordem_servico_id  BIGINT       NOT NULL UNIQUE REFERENCES ordem_servico (id),
    exige_medicoes    BOOLEAN      NOT NULL,
    sinal_optico_dbm  NUMERIC(5,2) CHECK (sinal_optico_dbm BETWEEN -50 AND 10),
    velocidade_mbps   NUMERIC(7,1) CHECK (velocidade_mbps >= 0),
    nome_cliente      VARCHAR(120),
    preenchido_por_id BIGINT       NOT NULL REFERENCES usuario (id),
    atualizado_em     TIMESTAMPTZ  NOT NULL,
    versao            BIGINT       NOT NULL DEFAULT 0
);

-- Cópia dos itens no momento do preenchimento: mudar o modelo não altera checklists antigos
CREATE TABLE resposta_item (
    id                 BIGSERIAL PRIMARY KEY,
    checklist_id       BIGINT       NOT NULL REFERENCES checklist_preenchido (id) ON DELETE CASCADE,
    item_checklist_id  BIGINT       REFERENCES item_checklist (id) ON DELETE SET NULL,
    descricao          VARCHAR(120) NOT NULL,
    obrigatorio        BOOLEAN      NOT NULL,
    marcado            BOOLEAN      NOT NULL,
    posicao            INT          NOT NULL
);

-- Metadados das fotos; o arquivo fica no armazenamento S3, fora do banco
CREATE TABLE foto (
    id                BIGSERIAL PRIMARY KEY,
    ordem_servico_id  BIGINT       NOT NULL REFERENCES ordem_servico (id),
    tipo              VARCHAR(30)  NOT NULL CHECK (tipo IN ('CTO', 'PONTO_TERMINACAO', 'EQUIPAMENTO', 'ASSINATURA', 'OUTRA')),
    chave             VARCHAR(200) NOT NULL UNIQUE,
    tamanho_bytes     BIGINT       NOT NULL,
    largura           INT          NOT NULL,
    altura            INT          NOT NULL,
    enviado_por_id    BIGINT       NOT NULL REFERENCES usuario (id),
    criado_em         TIMESTAMPTZ  NOT NULL
);
CREATE INDEX idx_foto_ordem ON foto (ordem_servico_id);

-- Faixa aceitável de sinal óptico, configurável pela empresa (linha única)
CREATE TABLE faixa_sinal (
    id          SMALLINT     PRIMARY KEY CHECK (id = 1),
    minimo_dbm  NUMERIC(5,2) NOT NULL,
    maximo_dbm  NUMERIC(5,2) NOT NULL,
    CHECK (minimo_dbm < maximo_dbm)
);
INSERT INTO faixa_sinal (id, minimo_dbm, maximo_dbm) VALUES (1, -27.00, -8.00);

CREATE TABLE alerta_sinal (
    id                BIGSERIAL PRIMARY KEY,
    ordem_servico_id  BIGINT       NOT NULL UNIQUE REFERENCES ordem_servico (id),
    sinal_medido_dbm  NUMERIC(5,2) NOT NULL,
    minimo_dbm        NUMERIC(5,2) NOT NULL,
    maximo_dbm        NUMERIC(5,2) NOT NULL,
    criado_em         TIMESTAMPTZ  NOT NULL,
    lido_em           TIMESTAMPTZ,
    lido_por_id       BIGINT       REFERENCES usuario (id)
);

-- Modelos iniciais (o administrador pode alterar)
INSERT INTO modelo_checklist (tipo_ordem, exige_medicoes) VALUES
    ('INSTALACAO', TRUE), ('MANUTENCAO', TRUE), ('TROCA_EQUIPAMENTO', TRUE),
    ('MUDANCA_ENDERECO', TRUE), ('RETIRADA', FALSE);

INSERT INTO item_checklist (modelo_id, descricao, obrigatorio, posicao)
SELECT m.id, i.descricao, i.obrigatorio, i.posicao
FROM modelo_checklist m
JOIN (VALUES
    ('INSTALACAO', 'Fibra fusionada', TRUE, 1),
    ('INSTALACAO', 'Caixa (CTO) fechada', TRUE, 2),
    ('INSTALACAO', 'Roteador configurado', TRUE, 3),
    ('INSTALACAO', 'Teste de velocidade feito', TRUE, 4),
    ('INSTALACAO', 'Cliente orientado', TRUE, 5),
    ('MANUTENCAO', 'Problema identificado', TRUE, 1),
    ('MANUTENCAO', 'Conectores limpos ou refeitos', FALSE, 2),
    ('MANUTENCAO', 'Teste de velocidade feito', TRUE, 3),
    ('MANUTENCAO', 'Cliente orientado', TRUE, 4),
    ('TROCA_EQUIPAMENTO', 'Equipamento antigo recolhido', TRUE, 1),
    ('TROCA_EQUIPAMENTO', 'Novo equipamento configurado', TRUE, 2),
    ('TROCA_EQUIPAMENTO', 'Teste de velocidade feito', TRUE, 3),
    ('MUDANCA_ENDERECO', 'Fibra fusionada', TRUE, 1),
    ('MUDANCA_ENDERECO', 'Caixa (CTO) fechada', TRUE, 2),
    ('MUDANCA_ENDERECO', 'Teste de velocidade feito', TRUE, 3),
    ('RETIRADA', 'Equipamentos recolhidos', TRUE, 1),
    ('RETIRADA', 'Drop recolhido ou cortado', FALSE, 2)
) AS i (tipo, descricao, obrigatorio, posicao) ON i.tipo = m.tipo_ordem;
