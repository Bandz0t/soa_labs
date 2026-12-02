package ru.ifmo.soa.client.model;

import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlElementWrapper;
import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlProperty;

import java.util.ArrayList;
import java.util.List;

/** Ответ поиска по префиксу: {@code <musicBands><musicBand/>...</musicBands>}. */
public class MusicBands {
    @JacksonXmlElementWrapper(useWrapping = false)
    @JacksonXmlProperty(localName = "musicBand")
    public List<MusicBand> musicBands = new ArrayList<>();
}
