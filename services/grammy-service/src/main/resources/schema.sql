-- Таблица создаётся в схеме по умолчанию (search_path; на Helios - личная схема студента).
CREATE TABLE IF NOT EXISTS soa_lab2_grammy_award (
    id         BIGSERIAL PRIMARY KEY,
    band_id    INTEGER     NOT NULL CHECK (band_id > 0),
    genre      VARCHAR(16) NOT NULL CHECK (genre IN ('HIP_HOP', 'SOUL', 'POST_ROCK', 'BRIT_POP')),
    awarded_at TIMESTAMPTZ NOT NULL
);
