package ru.ifmo.soa.musicband.model;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;

@JsonPropertyOrder({"x", "y"})
public class Coordinates {
    /** Не null, > -620. */
    public Long x;
    /** Не null. */
    public Float y;
}
