package ru.ifmo.soa.client.service;

public enum Service {
    MUSICBAND("MusicBand Service"), GRAMMY("Grammy Service");

    public final String title;

    Service(String title) {
        this.title = title;
    }
}
