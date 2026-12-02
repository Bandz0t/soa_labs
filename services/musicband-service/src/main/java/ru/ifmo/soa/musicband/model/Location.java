package ru.ifmo.soa.musicband.model;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;

import java.util.Objects;

@JsonPropertyOrder({"x", "y", "name"})
public class Location {
    /** Не null. */
    public Double x;
    /** Обязателен по спецификации. */
    public Long y;
    /** Не null (может быть пустой строкой). */
    public String name;

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Location l)) return false;
        return Objects.equals(x, l.x) && Objects.equals(y, l.y) && Objects.equals(name, l.name);
    }

    @Override
    public int hashCode() {
        return Objects.hash(x, y, name);
    }
}
