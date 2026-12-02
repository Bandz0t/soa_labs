package ru.ifmo.soa.grammy.model;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlRootElement;

/** Тело PUT /bands/{id} первого сервиса: все редактируемые поля группы. */
@JacksonXmlRootElement(localName = "musicBand")
@JsonPropertyOrder({"name", "coordinates", "numberOfParticipants", "genre", "frontMan"})
public class MusicBandInput {
    public String name;
    public Coordinates coordinates;
    public Long numberOfParticipants;
    public MusicGenre genre;
    public Person frontMan;

    public static MusicBandInput of(MusicBand band) {
        MusicBandInput in = new MusicBandInput();
        in.name = band.name;
        in.coordinates = band.coordinates;
        in.numberOfParticipants = band.numberOfParticipants;
        in.genre = band.genre;
        in.frontMan = band.frontMan;
        return in;
    }
}
