package ru.ifmo.soa.musicband.web;

import ru.ifmo.soa.musicband.model.Coordinates;
import ru.ifmo.soa.musicband.model.Location;
import ru.ifmo.soa.musicband.model.MusicBandInput;
import ru.ifmo.soa.musicband.model.Person;

import java.util.ArrayList;
import java.util.List;

/** Проверка ограничений модели для корректно разобранного тела: нарушения -> 422. */
public final class BandValidator {
    private BandValidator() {
    }

    public static void validate(MusicBandInput in) {
        if (in == null) {
            throw ApiException.badRequest("Тело запроса обязательно: ожидается XML <musicBand>.");
        }
        List<String> errors = new ArrayList<>();
        if (in.name == null) {
            errors.add("Поле name обязательно.");
        } else if (in.name.isEmpty()) {
            errors.add("Поле name не может быть пустой строкой.");
        }
        Coordinates c = in.coordinates;
        if (c == null) {
            errors.add("Поле coordinates обязательно.");
        } else {
            if (c.x == null) {
                errors.add("Поле coordinates.x обязательно.");
            } else if (c.x <= -620) {
                errors.add("Поле coordinates.x должно быть больше -620.");
            }
            if (c.y == null) {
                errors.add("Поле coordinates.y обязательно.");
            } else if (!Float.isFinite(c.y)) {
                errors.add("Поле coordinates.y должно быть конечным числом.");
            }
        }
        if (in.numberOfParticipants != null && in.numberOfParticipants <= 0) {
            errors.add("Поле numberOfParticipants должно быть больше 0.");
        }
        Person p = in.frontMan;
        if (p != null) {
            if (p.name == null) {
                errors.add("Поле frontMan.name обязательно.");
            } else if (p.name.isEmpty()) {
                errors.add("Поле frontMan.name не может быть пустой строкой.");
            }
            if (p.weight == null) {
                errors.add("Поле frontMan.weight обязательно.");
            } else if (p.weight <= 0) {
                errors.add("Поле frontMan.weight должно быть больше 0.");
            }
            Location l = p.location;
            if (l != null) {
                if (l.x == null) {
                    errors.add("Поле frontMan.location.x обязательно.");
                } else if (!Double.isFinite(l.x)) {
                    errors.add("Поле frontMan.location.x должно быть конечным числом.");
                }
                if (l.y == null) {
                    errors.add("Поле frontMan.location.y обязательно.");
                }
                if (l.name == null) {
                    errors.add("Поле frontMan.location.name обязательно.");
                }
            }
        }
        if (!errors.isEmpty()) {
            throw ApiException.unprocessable(String.join(" ", errors));
        }
    }

    /** Path-параметр id: положительный int32, иначе 400. */
    public static int parseId(String raw, String name) {
        try {
            int id = Integer.parseInt(raw);
            if (id >= 1) {
                return id;
            }
        } catch (NumberFormatException ignored) {
            // ниже
        }
        throw ApiException.badRequest("Параметр " + name + " должен быть положительным целым числом (int32), получено: '" + raw + "'.");
    }
}
