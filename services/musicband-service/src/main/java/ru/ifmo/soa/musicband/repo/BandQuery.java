package ru.ifmo.soa.musicband.repo;

import ru.ifmo.soa.musicband.web.ApiException;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Разбор query-параметров GET /bands: filter[field], filter[numberOfParticipants][gte],
 * sort=field,asc|desc (повторяемый), page (с 1), size (1..100).
 */
public final class BandQuery {
    public static final int DEFAULT_PAGE = 1;
    public static final int DEFAULT_SIZE = 10;
    public static final int MAX_SIZE = 100;

    private static final Pattern FILTER = Pattern.compile("filter\\[([^\\]]*)](?:\\[([^\\]]*)])?");

    public record Condition(String sql, Object value) {
    }

    public record Order(BandField field, boolean asc) {
    }

    public final List<Condition> conditions = new ArrayList<>();
    public final List<Order> orders = new ArrayList<>();
    public int page = DEFAULT_PAGE;
    public int size = DEFAULT_SIZE;

    public static BandQuery parse(Map<String, String[]> params) {
        BandQuery q = new BandQuery();
        for (Map.Entry<String, String[]> e : params.entrySet()) {
            String name = e.getKey();
            String[] values = e.getValue();
            if (name.equals("sort")) {
                for (String v : values) {
                    q.orders.add(parseSort(v));
                }
            } else if (name.equals("page")) {
                q.page = parseInt(name, single(name, values), 1, Integer.MAX_VALUE);
            } else if (name.equals("size")) {
                q.size = parseInt(name, single(name, values), 1, MAX_SIZE);
            } else if (name.startsWith("filter")) {
                q.conditions.add(parseFilter(name, single(name, values)));
            }
            // прочие параметры не входят в контракт и игнорируются
        }
        boolean hasId = q.orders.stream().anyMatch(o -> o.field == BandField.ID);
        if (!hasId) {
            q.orders.add(new Order(BandField.ID, true));
        }
        return q;
    }

    private static String single(String name, String[] values) {
        if (values.length != 1) {
            throw ApiException.badRequest("Параметр " + name + " указан более одного раза.");
        }
        return values[0];
    }

    private static int parseInt(String name, String raw, int min, int max) {
        try {
            int v = Integer.parseInt(raw);
            if (v >= min && v <= max) {
                return v;
            }
        } catch (NumberFormatException ignored) {
            // ниже
        }
        String range = max == Integer.MAX_VALUE ? "целым числом не меньше " + min : "целым числом от " + min + " до " + max;
        throw ApiException.badRequest("Параметр " + name + " должен быть " + range + ", получено: '" + raw + "'.");
    }

    private static Order parseSort(String raw) {
        String[] parts = raw.split(",", -1);
        if (parts.length != 2) {
            throw ApiException.badRequest("Параметр sort должен иметь формат field,asc или field,desc, получено: '" + raw + "'.");
        }
        BandField field = BandField.byApiName(parts[0]);
        if (field == null) {
            throw ApiException.badRequest("Неизвестное поле сортировки '" + parts[0] + "'. Допустимые поля: " + BandField.allNames() + ".");
        }
        String dir = parts[1];
        if (!dir.equals("asc") && !dir.equals("desc")) {
            throw ApiException.badRequest("Направление сортировки должно быть asc или desc, получено: '" + dir + "'.");
        }
        return new Order(field, dir.equals("asc"));
    }

    private static Condition parseFilter(String name, String raw) {
        Matcher m = FILTER.matcher(name);
        if (!m.matches()) {
            throw ApiException.badRequest("Некорректный параметр фильтрации '" + name + "': ожидается filter[field].");
        }
        BandField field = BandField.byApiName(m.group(1));
        if (field == null) {
            throw ApiException.badRequest("Неизвестное поле фильтрации '" + m.group(1) + "'. Допустимые поля: " + BandField.allNames() + ".");
        }
        String op = m.group(2);
        if (op == null) {
            return new Condition(field.column + " = ?", field.parse(name, raw));
        }
        if (op.equals("gte") && field == BandField.NUMBER_OF_PARTICIPANTS) {
            return new Condition(field.column + " >= ?", field.parse(name, raw));
        }
        throw ApiException.badRequest("Оператор [" + op + "] не поддерживается для поля " + field.apiName
                + ": доступен только filter[numberOfParticipants][gte].");
    }

    public String whereClause() {
        if (conditions.isEmpty()) {
            return "";
        }
        return " WHERE " + String.join(" AND ", conditions.stream().map(Condition::sql).toList());
    }

    public Object[] whereArgs() {
        return conditions.stream().map(Condition::value).toArray();
    }

    /** NULL всегда после заданных значений, независимо от направления. */
    public String orderByClause() {
        return " ORDER BY " + String.join(", ", orders.stream()
                .map(o -> o.field.column + (o.asc ? " ASC" : " DESC") + " NULLS LAST").toList());
    }
}
