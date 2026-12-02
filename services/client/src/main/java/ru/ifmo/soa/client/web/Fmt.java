package ru.ifmo.soa.client.web;

import org.springframework.stereotype.Component;
import ru.ifmo.soa.client.model.MusicBand;
import ru.ifmo.soa.client.model.Person;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** Человекочитаемое представление данных сервисов (вызывается из шаблонов как @fmt). */
@Component("fmt")
public class Fmt {
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("d MMMM yyyy, HH:mm:ss 'UTC'", Locale.forLanguageTag("ru"));

    public String date(OffsetDateTime t) {
        return t == null ? "—" : DATE.format(t.withOffsetSameInstant(ZoneOffset.UTC));
    }

    public String plural(long n, String one, String few, String many) {
        long m100 = Math.abs(n) % 100;
        long m10 = m100 % 10;
        if (m100 >= 11 && m100 <= 14) return n + " " + many;
        if (m10 == 1) return n + " " + one;
        if (m10 >= 2 && m10 <= 4) return n + " " + few;
        return n + " " + many;
    }

    public String participants(Long n) {
        return n == null ? "не указано" : plural(n, "участник", "участника", "участников");
    }

    public String number(Object n) {
        return n == null ? "—" : String.valueOf(n);
    }

    public String person(Person p) {
        if (p == null) {
            return "не указан";
        }
        StringBuilder s = new StringBuilder(p.name).append(" (вес ").append(p.weight).append(" кг");
        if (p.location != null) {
            s.append(", локация «").append(p.location.name).append("», x = ").append(p.location.x)
                    .append(", y = ").append(p.location.y);
        }
        return s.append(")").toString();
    }

    /** Связный текст о группе для карточки. */
    public String describe(MusicBand b) {
        StringBuilder s = new StringBuilder();
        s.append("Музыкальная группа «").append(b.name).append("» (идентификатор ").append(b.id)
                .append(") добавлена в коллекцию ").append(date(b.creationDate)).append(". ");
        s.append("Она расположена в точке с координатами x = ").append(b.coordinates.x)
                .append(", y = ").append(b.coordinates.y).append(". ");
        s.append(b.numberOfParticipants == null ? "Число участников не указано. "
                : "В составе " + participants(b.numberOfParticipants) + ". ");
        s.append(b.genre == null ? "Жанр не указан. " : "Жанр — " + b.genre.getTitle().toLowerCase(Locale.ROOT) + ". ");
        if (b.frontMan == null) {
            s.append("Фронтмен не указан.");
        } else {
            s.append("Фронтмен — ").append(b.frontMan.name).append(", вес ").append(b.frontMan.weight).append(" кг");
            if (b.frontMan.location != null) {
                s.append(", находится в локации «").append(b.frontMan.location.name).append("» (x = ")
                        .append(b.frontMan.location.x).append(", y = ").append(b.frontMan.location.y).append(")");
            }
            s.append(".");
        }
        return s.toString();
    }
}
