package ru.ifmo.soa.client.model;

import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlElementWrapper;
import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlProperty;

import java.util.ArrayList;
import java.util.List;

/** Ответ GET /bands: {@code <musicBands><page/>...<items><musicBand/></items></musicBands>}. */
public class MusicBandList {
    public int page;
    public int size;
    public int totalPages;
    public long totalElements;

    @JacksonXmlElementWrapper(localName = "items")
    @JacksonXmlProperty(localName = "musicBand")
    public List<MusicBand> items = new ArrayList<>();
}
