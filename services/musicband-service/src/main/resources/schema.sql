-- Таблица создаётся в схеме по умолчанию (search_path; на Helios - личная схема студента).
CREATE TABLE IF NOT EXISTS soa_lab2_music_band (
    id                     SERIAL PRIMARY KEY,
    name                   TEXT             NOT NULL CHECK (name <> ''),
    coord_x                BIGINT           NOT NULL CHECK (coord_x > -620),
    coord_y                REAL             NOT NULL,
    creation_date          TIMESTAMPTZ      NOT NULL,
    number_of_participants BIGINT CHECK (number_of_participants > 0),
    genre                  VARCHAR(16) CHECK (genre IN ('HIP_HOP', 'SOUL', 'POST_ROCK', 'BRIT_POP')),
    front_man_name         TEXT CHECK (front_man_name <> ''),
    front_man_weight       BIGINT CHECK (front_man_weight > 0),
    location_x             DOUBLE PRECISION,
    location_y             BIGINT,
    location_name          TEXT
);
