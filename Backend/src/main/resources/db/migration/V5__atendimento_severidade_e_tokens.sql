ALTER TABLE reclamacoes ADD COLUMN severidade VARCHAR(20) NOT NULL DEFAULT 'MEDIA';
ALTER TABLE reclamacoes ADD COLUMN solucao_colaborador TEXT;
ALTER TABLE reclamacoes ADD COLUMN solucao_ia TEXT;
ALTER TABLE conversas_priscila ADD COLUMN severidade VARCHAR(20);
ALTER TABLE conversas_priscila ADD COLUMN solucao_ia TEXT;

CREATE TABLE tokens_acesso (
    id             BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    reclamacao_id  BIGINT NOT NULL REFERENCES reclamacoes (id),
    token          VARCHAR(255) NOT NULL UNIQUE,
    criado_em      TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    expiracao      TIMESTAMP,
    ativo          BOOLEAN NOT NULL DEFAULT TRUE
);

INSERT INTO tokens_acesso (reclamacao_id, token)
SELECT id, token_acesso FROM reclamacoes WHERE token_acesso IS NOT NULL;

CREATE INDEX idx_tokens_acesso_reclamacao ON tokens_acesso (reclamacao_id);
