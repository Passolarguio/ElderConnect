-- 03H: inscricoes da modelagem relacional do Lucas, adaptadas aos UUIDs das V1/V4.
-- NAO executa database/01_schema.sql, nao recria users nem events.
CREATE TABLE registrations (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES users(id),
    event_id UUID NOT NULL REFERENCES events(id),
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_registrations_user_event UNIQUE (user_id, event_id),
    CONSTRAINT ck_registrations_status CHECK (status IN ('ACTIVE', 'CANCELLED'))
);
CREATE INDEX idx_registrations_event_status ON registrations(event_id, status);
CREATE INDEX idx_registrations_user_status ON registrations(user_id, status);
