package ru.ifmo.soa.musicband.model;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlRootElement;

import java.time.OffsetDateTime;

@JacksonXmlRootElement(localName = "musicBand")
@JsonPropertyOrder({"id", "name", "coordinates", "creationDate", "numberOfParticipants", "genre", "frontMan"})
public class MusicBand {
    public Integer id;
    public String name;
    public Coordinates coordinates;
    public OffsetDateTime creationDate;
    public Long numberOfParticipants;
    public MusicGenre genre;
    public Person frontMan;
}
