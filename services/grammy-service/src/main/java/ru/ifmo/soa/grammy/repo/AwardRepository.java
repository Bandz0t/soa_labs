package ru.ifmo.soa.grammy.repo;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import ru.ifmo.soa.grammy.model.GrammyAward;
import ru.ifmo.soa.grammy.model.MusicGenre;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;

@Repository
public class AwardRepository {
    private final JdbcTemplate jdbc;

    public AwardRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /** Каждый вызов создаёт новую запись награды (без дедупликации по bandId/genre). */
    public GrammyAward save(int bandId, MusicGenre genre) {
        OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC).truncatedTo(ChronoUnit.SECONDS);
        Long id = jdbc.queryForObject(
                "INSERT INTO soa_lab2_grammy_award (band_id, genre, awarded_at) VALUES (?, ?, ?) RETURNING id",
                Long.class, bandId, genre.name(), now);
        GrammyAward award = new GrammyAward();
        award.id = id == null ? 0 : id;
        award.bandId = bandId;
        award.genre = genre;
        award.awardedAt = now;
        return award;
    }
}
