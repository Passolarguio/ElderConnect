-- 03G: estrutura de eventos da modelagem original do Lucas, adaptada ao UUID de users.
-- A V1, V2, V3 e a pasta database/ permanecem intocadas.
-- categories ja foi criada e preenchida pela V3; nao duplicar esse catalogo.
CREATE TABLE events (
    id UUID PRIMARY KEY,
    organizer_id UUID NOT NULL REFERENCES users(id),
    category_id VARCHAR(64) NOT NULL REFERENCES categories(id),
    title VARCHAR(200) NOT NULL,
    description TEXT NOT NULL,
    starts_at TIMESTAMPTZ NOT NULL,
    address VARCHAR(255) NOT NULL,
    neighborhood VARCHAR(100),
    city VARCHAR(100) NOT NULL,
    state VARCHAR(2) NOT NULL DEFAULT 'SE',
    latitude DOUBLE PRECISION,
    longitude DOUBLE PRECISION,
    capacity INTEGER NOT NULL,
    price NUMERIC(10,2) NOT NULL DEFAULT 0,
    image TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'PUBLISHED',
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT ck_events_capacity CHECK (capacity BETWEEN 1 AND 10000),
    CONSTRAINT ck_events_price CHECK (price >= 0),
    CONSTRAINT ck_events_state CHECK (state = 'SE'),
    CONSTRAINT ck_events_status CHECK (status IN ('PUBLISHED','CANCELLED')),
    CONSTRAINT ck_events_latitude CHECK (latitude IS NULL OR latitude BETWEEN -90 AND 90),
    CONSTRAINT ck_events_longitude CHECK (longitude IS NULL OR longitude BETWEEN -180 AND 180)
);
CREATE INDEX idx_events_organizer ON events(organizer_id);
CREATE INDEX idx_events_category ON events(category_id);
CREATE INDEX idx_events_city ON events(city);
CREATE INDEX idx_events_starts_at ON events(starts_at);
CREATE INDEX idx_events_status_starts ON events(status,starts_at);
