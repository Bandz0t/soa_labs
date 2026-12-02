package ru.ifmo.soa.musicband.model;

import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlElementWrapper;
import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlProperty;
import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlRootElement;

import java.util.List;

/** {@code <frontMen><person/>...</frontMen>}. */
@JacksonXmlRootElement(localName = "frontMen")
public class UniqueFrontMenResponse {
    @JacksonXmlElementWrapper(useWrapping = false)
    @JacksonXmlProperty(localName = "person")
    public List<Person> persons;

    public UniqueFrontMenResponse(List<Person> persons) {
        this.persons = persons;
    }
}
