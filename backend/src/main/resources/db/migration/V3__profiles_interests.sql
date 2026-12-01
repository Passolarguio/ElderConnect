-- 03F: evolui a tabela existente; NUNCA recria users e nao muda a V1/V2.
ALTER TABLE users
    ADD COLUMN age INTEGER,
    ADD COLUMN city VARCHAR(100),
    ADD COLUMN state VARCHAR(2) NOT NULL DEFAULT 'SE',
    ADD COLUMN avatar_url TEXT,
    ADD COLUMN latitude DOUBLE PRECISION,
    ADD COLUMN longitude DOUBLE PRECISION;

ALTER TABLE users
    ADD CONSTRAINT ck_users_age CHECK (age IS NULL OR age BETWEEN 18 AND 120),
    ADD CONSTRAINT ck_users_latitude CHECK (latitude IS NULL OR latitude BETWEEN -90 AND 90),
    ADD CONSTRAINT ck_users_longitude CHECK (longitude IS NULL OR longitude BETWEEN -180 AND 180);

-- Estrutura relacional original do Lucas, adaptada aos usuarios UUID da V1.
CREATE TABLE interests (
    id VARCHAR(64) PRIMARY KEY,
    name VARCHAR(100) NOT NULL UNIQUE
);

CREATE TABLE categories (
    id VARCHAR(64) PRIMARY KEY,
    name VARCHAR(100) NOT NULL UNIQUE
);

CREATE TABLE user_interests (
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    interest_id VARCHAR(64) NOT NULL REFERENCES interests(id) ON DELETE CASCADE,
    PRIMARY KEY(user_id, interest_id)
);
CREATE INDEX idx_user_interests_interest ON user_interests(interest_id);

INSERT INTO interests(id,name) VALUES
('musica','Música'),
('danca','Dança'),
('bem-estar','Bem-estar'),
('caminhada','Caminhadas'),
('arte','Arte e artesanato'),
('cultura','Cultura'),
('gastronomia','Gastronomia'),
('tecnologia','Tecnologia'),
('leitura','Leitura'),
('jardinagem','Jardinagem'),
('voluntariado','Voluntariado'),
('esportes','Esportes');

INSERT INTO categories(id,name) SELECT id,name FROM interests;
