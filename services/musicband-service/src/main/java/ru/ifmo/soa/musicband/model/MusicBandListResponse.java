package ru.ifmo.soa.musicband.model;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlElementWrapper;
import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlProperty;
import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlRootElement;

import java.util.List;

@JacksonXmlRootElement(localName = "musicBands")
@JsonPropertyOrder({"page", "size", "totalPages", "totalElements", "items"})
public class MusicBandListResponse {
    public int page;
    public int size;
    public int totalPages;
    public long totalElements;

    @JacksonXmlElementWrapper(localName = "items")
    @JacksonXmlProperty(localName = "musicBand")
    public List<MusicBand> items;
}
