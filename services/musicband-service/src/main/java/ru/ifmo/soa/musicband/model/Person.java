package ru.ifmo.soa.musicband.model;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlRootElement;

import java.util.Objects;

@JacksonXmlRootElement(localName = "person")
@JsonPropertyOrder({"name", "weight", "location"})
public class Person {
    /** Не null, не пустая. */
    public String name;
    /** Не null, > 0. */
    public Long weight;
    /** Может быть null. */
    public Location location;

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Person p)) return false;
        return Objects.equals(name, p.name) && Objects.equals(weight, p.weight)
                && Objects.equals(location, p.location);
    }

    @Override
    public int hashCode() {
        return Objects.hash(name, weight, location);
    }
}
