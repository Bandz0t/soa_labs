package ru.ifmo.soa.grammy.web;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import ru.ifmo.soa.grammy.client.MusicBandClient;
import ru.ifmo.soa.grammy.model.GrammyAward;
import ru.ifmo.soa.grammy.model.MusicBand;
import ru.ifmo.soa.grammy.model.MusicBandInput;
import ru.ifmo.soa.grammy.model.MusicGenre;
import ru.ifmo.soa.grammy.repo.AwardRepository;

@RestController
@RequestMapping(value = "/grammy/band/{band-id}", produces = MediaType.APPLICATION_XML_VALUE)
public class GrammyController {
    private final MusicBandClient musicBands;
    private final AwardRepository awards;

    public GrammyController(MusicBandClient musicBands, AwardRepository awards) {
        this.musicBands = musicBands;
        this.awards = awards;
    }

    /** GET /bands/{id} -> numberOfParticipants - 1 -> PUT /bands/{id}; остальные поля без изменений. */
    @PostMapping("/participants/remove")
    public MusicBand removeParticipant(@PathVariable("band-id") String rawId) {
        int id = parseBandId(rawId);
        MusicBand band = musicBands.getBand(id);
        Long n = band.numberOfParticipants;
        if (n == null || n <= 1) {
            throw ApiException.badRequest("Нельзя удалить участника: число участников группы id=" + id
                    + (n == null ? " не задано." : " равно " + n + " (должно остаться больше 0)."));
        }
        MusicBandInput update = MusicBandInput.of(band);
        update.numberOfParticipants = n - 1;
        return musicBands.updateBand(id, update);
    }

    /** Проверяет существование группы через MusicBand Service и сохраняет награду в БД. */
    @PostMapping("/reward/{genre}")
    public ResponseEntity<GrammyAward> reward(@PathVariable("band-id") String rawId, @PathVariable("genre") String rawGenre) {
        int id = parseBandId(rawId);
        MusicGenre genre;
        try {
            genre = MusicGenre.valueOf(rawGenre);
        } catch (IllegalArgumentException e) {
            throw ApiException.badRequest("Параметр genre должен быть одним из жанров HIP_HOP, SOUL, POST_ROCK, BRIT_POP, получено: '" + rawGenre + "'.");
        }
        musicBands.getBand(id);
        return ResponseEntity.status(HttpStatus.CREATED).body(awards.save(id, genre));
    }

    private static int parseBandId(String raw) {
        try {
            int id = Integer.parseInt(raw);
            if (id >= 1) {
                return id;
            }
        } catch (NumberFormatException ignored) {
            // ниже
        }
        throw ApiException.badRequest("Параметр band-id должен быть положительным целым числом (int32), получено: '" + raw + "'.");
    }
}
