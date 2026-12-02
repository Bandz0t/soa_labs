package ru.ifmo.soa.musicband.model;

import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlElementWrapper;
import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlProperty;
import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlRootElement;

import java.util.List;

/** {@code <musicBands><musicBand/>...</musicBands>} без метаданных страниц. */
@JacksonXmlRootElement(localName = "musicBands")
public class MusicBandPrefixSearchResponse {
    @JacksonXmlElementWrapper(useWrapping = false)
    @JacksonXmlProperty(localName = "musicBand")
    public List<MusicBand> musicBands;

    public MusicBandPrefixSearchResponse(List<MusicBand> musicBands) {
        this.musicBands = musicBands;
    }
}
