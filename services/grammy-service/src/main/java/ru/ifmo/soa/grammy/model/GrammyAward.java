package ru.ifmo.soa.grammy.model;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlRootElement;

import java.time.OffsetDateTime;

@JacksonXmlRootElement(localName = "grammyAward")
@JsonPropertyOrder({"id", "bandId", "genre", "awardedAt"})
public class GrammyAward {
    public long id;
    public int bandId;
    public MusicGenre genre;
    public OffsetDateTime awardedAt;
}
