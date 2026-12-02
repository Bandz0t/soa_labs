package ru.ifmo.soa.musicband.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlRootElement;

/**
 * Тело POST/PUT /bands. id и creationDate назначаются сервером: если клиент
 * их прислал (readOnly-поля), они игнорируются. Любые другие лишние элементы - 400.
 */
@JacksonXmlRootElement(localName = "musicBand")
@JsonIgnoreProperties(value = {"id", "creationDate"}, allowGetters = false)
@JsonPropertyOrder({"name", "coordinates", "numberOfParticipants", "genre", "frontMan"})
public class MusicBandInput {
    public String name;
    public Coordinates coordinates;
    public Long numberOfParticipants;
    public MusicGenre genre;
    public Person frontMan;
}
