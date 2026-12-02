package ru.ifmo.soa.client.service;

import org.springframework.util.MultiValueMap;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Параметры страницы "Коллекция": значения фильтров, строки сортировки, page и size.
 * Значения передаются сервису без изменений (проверяет их сервис).
 */
public class ListQuery {
    /** Поля фильтрации/сортировки API и их подписи в интерфейсе. */
    public static final Map<String, String> FIELDS = new LinkedHashMap<>();

    static {
        FIELDS.put("id", "ID");
        FIELDS.put("name", "Название");
        FIELDS.put("coordinates.x", "Координата X");
        FIELDS.put("coordinates.y", "Координата Y");
        FIELDS.put("creationDate", "Дата создания");
        FIELDS.put("numberOfParticipants", "Число участников");
        FIELDS.put("genre", "Жанр");
        FIELDS.put("frontMan.name", "Фронтмен: имя");
        FIELDS.put("frontMan.weight", "Фронтмен: вес");
        FIELDS.put("frontMan.location.x", "Локация: X");
        FIELDS.put("frontMan.location.y", "Локация: Y");
        FIELDS.put("frontMan.location.name", "Локация: название");
    }

    public static final String GTE = "numberOfParticipants][gte";
    /** Пустых строк сортировки в форме не меньше 2, всего - от 4 до числа полей (12). */
    public static final int MIN_SORT_ROWS = 4;

    public record SortRow(String field, String dir) {
    }

    /** field -> значение; включает ключ GTE для filter[numberOfParticipants][gte]. */
    public final Map<String, String> filters = new LinkedHashMap<>();
    public final List<SortRow> sort = new ArrayList<>();
    public String page = "";
    public String size = "";

    public static ListQuery from(MultiValueMap<String, String> params) {
        ListQuery q = new ListQuery();
        for (String field : FIELDS.keySet()) {
            q.filters.put(field, params.getFirst("f." + field) == null ? "" : params.getFirst("f." + field));
        }
        q.filters.put(GTE, params.getFirst("f.gte") == null ? "" : params.getFirst("f.gte"));
        List<String> fields = params.getOrDefault("sortField", List.of());
        List<String> dirs = params.getOrDefault("sortDir", List.of());
        for (int i = 0; i < fields.size(); i++) {
            String f = fields.get(i);
            if (f != null && !f.isBlank()) {
                q.sort.add(new SortRow(f, i < dirs.size() ? dirs.get(i) : "asc"));
            }
        }
        q.page = value(params.getFirst("page"));
        q.size = value(params.getFirst("size"));
        return q;
    }

    private static String value(String s) {
        return s == null ? "" : s.strip();
    }

    /** Строки сортировки для формы (заполненные + пустые до SORT_ROWS). */
    public List<SortRow> sortRowsForForm() {
        List<SortRow> rows = new ArrayList<>(sort);
        int target = Math.min(FIELDS.size(), Math.max(MIN_SORT_ROWS, sort.size() + 2));
        while (rows.size() < target) {
            rows.add(new SortRow("", "asc"));
        }
        return rows;
    }

    /** Query string для GET /bands сервиса. */
    public String toServiceQuery() {
        List<String> parts = new ArrayList<>();
        filters.forEach((field, value) -> {
            if (value != null && !value.isEmpty()) {
                parts.add(enc("filter[" + field + "]") + "=" + enc(value));
            }
        });
        for (SortRow r : sort) {
            parts.add("sort=" + enc(r.field() + "," + r.dir()));
        }
        if (!page.isEmpty()) {
            parts.add("page=" + enc(page));
        }
        if (!size.isEmpty()) {
            parts.add("size=" + enc(size));
        }
        return parts.isEmpty() ? "" : "?" + String.join("&", parts);
    }

    /** Ссылка на ту же выборку клиента с другой страницей. */
    public String clientUrlForPage(int targetPage) {
        List<String> parts = new ArrayList<>();
        filters.forEach((field, value) -> {
            if (value != null && !value.isEmpty()) {
                parts.add(enc("f." + (field.equals(GTE) ? "gte" : field)) + "=" + enc(value));
            }
        });
        for (SortRow r : sort) {
            parts.add("sortField=" + enc(r.field()) + "&sortDir=" + enc(r.dir()));
        }
        if (!size.isEmpty()) {
            parts.add("size=" + enc(size));
        }
        parts.add("page=" + targetPage);
        return "?" + String.join("&", parts);
    }

    public boolean hasFilters() {
        return filters.values().stream().anyMatch(v -> v != null && !v.isEmpty());
    }

    private static String enc(String s) {
        return URLEncoder.encode(s, StandardCharsets.UTF_8);
    }
}
