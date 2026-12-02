package ru.ifmo.soa.musicband.model;

import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlRootElement;

@JacksonXmlRootElement(localName = "participantsSum")
public class ParticipantsSumResponse {
    public long sum;

    public ParticipantsSumResponse(long sum) {
        this.sum = sum;
    }
}
