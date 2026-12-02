-- 03I: favoritos da modelagem relacional do Lucas, adaptados aos UUIDs do Spring Boot.
-- A V1-V5 e os dados de usuarios, eventos e inscricoes permanecem inalterados.
CREATE TABLE favorites (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    event_id UUID NOT NULL REFERENCES events(id) ON DELETE CASCADE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_favorites_user_event UNIQUE (user_id, event_id)
);
CREATE INDEX idx_favorites_event ON favorites(event_id);
CREATE INDEX idx_favorites_user_created ON favorites(user_id, created_at DESC);
