package ru.ifmo.soa.musicband.repo;

import ru.ifmo.soa.musicband.model.MusicGenre;
import ru.ifmo.soa.musicband.web.ApiException;

import java.time.OffsetDateTime;
import java.time.format.DateTimeParseException;
import java.util.Arrays;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/** 12 скалярных полей MusicBand, доступных для фильтрации и сортировки. */
public enum BandField {
    ID("id", "id", Kind.INT, 1L),
    NAME("name", "name", Kind.STRING, null),
    COORDINATES_X("coordinates.x", "coord_x", Kind.LONG, -619L),
    COORDINATES_Y("coordinates.y", "coord_y", Kind.FLOAT, null),
    CREATION_DATE("creationDate", "creation_date", Kind.DATE_TIME, null),
    NUMBER_OF_PARTICIPANTS("numberOfParticipants", "number_of_participants", Kind.LONG, 1L),
    GENRE("genre", "genre", Kind.GENRE, null),
    FRONT_MAN_NAME("frontMan.name", "front_man_name", Kind.STRING, null),
    FRONT_MAN_WEIGHT("frontMan.weight", "front_man_weight", Kind.LONG, 1L),
    LOCATION_X("frontMan.location.x", "location_x", Kind.DOUBLE, null),
    LOCATION_Y("frontMan.location.y", "location_y", Kind.LONG, null),
    LOCATION_NAME("frontMan.location.name", "location_name", Kind.STRING, null);

    enum Kind { INT, LONG, FLOAT, DOUBLE, STRING, DATE_TIME, GENRE }

    private static final Map<String, BandField> BY_API_NAME = Arrays.stream(values())
            .collect(Collectors.toMap(f -> f.apiName, Function.identity()));

    public final String apiName;
    public final String column;
    private final Kind kind;
    private final Long min;

    BandField(String apiName, String column, Kind kind, Long min) {
        this.apiName = apiName;
        this.column = column;
        this.kind = kind;
        this.min = min;
    }

    public static BandField byApiName(String name) {
        return BY_API_NAME.get(name);
    }

    public static String allNames() {
        return Arrays.stream(values()).map(f -> f.apiName).collect(Collectors.joining(", "));
    }

    /** Преобразует строковое значение query-параметра в JDBC-параметр или бросает 400. */
    public Object parse(String param, String raw) {
        try {
            Object value = switch (kind) {
                case INT -> Integer.parseInt(raw);
                case LONG -> Long.parseLong(raw);
                case FLOAT -> {
                    float f = Float.parseFloat(raw);
                    if (!Float.isFinite(f) || raw.isBlank() || hasTypeSuffix(raw)) throw new NumberFormatException();
                    yield f;
                }
                case DOUBLE -> {
                    double d = Double.parseDouble(raw);
                    if (!Double.isFinite(d) || raw.isBlank() || hasTypeSuffix(raw)) throw new NumberFormatException();
                    yield d;
                }
                case STRING -> raw;
                case DATE_TIME -> OffsetDateTime.parse(raw);
                case GENRE -> MusicGenre.valueOf(raw).name();
            };
            if (min != null && ((Number) value).longValue() < min) {
                throw ApiException.badRequest("Параметр " + param + " должен быть не меньше " + min + ", получено: '" + raw + "'.");
            }
            return value;
        } catch (NumberFormatException e) {
            throw ApiException.badRequest("Параметр " + param + " должен быть числом типа " + typeName() + ", получено: '" + raw + "'.");
        } catch (DateTimeParseException e) {
            throw ApiException.badRequest("Параметр " + param + " должен быть датой RFC 3339 с часовым поясом (например, 2026-10-19T11:30:00Z), получено: '" + raw + "'.");
        } catch (IllegalArgumentException e) {
            throw ApiException.badRequest("Параметр " + param + " должен быть одним из жанров HIP_HOP, SOUL, POST_ROCK, BRIT_POP, получено: '" + raw + "'.");
        }
    }

    private static boolean hasTypeSuffix(String raw) {
        char last = Character.toLowerCase(raw.charAt(raw.length() - 1));
        return last == 'f' || last == 'd';
    }

    private String typeName() {
        return switch (kind) {
            case INT -> "int32";
            case LONG -> "int64";
            case FLOAT -> "float";
            case DOUBLE -> "double";
            default -> kind.name();
        };
    }
}
