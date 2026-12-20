CREATE TABLE IF NOT EXISTS talks (
    id BIGSERIAL PRIMARY KEY,
    speaker_id BIGINT NOT NULL REFERENCES speakers(id),
    title TEXT NOT NULL,
    section TEXT NOT NULL,
    minutes INTEGER NOT NULL CHECK (minutes > 0),
    approved BOOLEAN NOT NULL DEFAULT FALSE
);
