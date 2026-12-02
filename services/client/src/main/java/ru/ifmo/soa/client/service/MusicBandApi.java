package ru.ifmo.soa.client.service;

import org.springframework.stereotype.Component;
import ru.ifmo.soa.client.model.FrontMen;
import ru.ifmo.soa.client.model.GrammyAward;
import ru.ifmo.soa.client.model.MusicBand;
import ru.ifmo.soa.client.model.MusicBandList;
import ru.ifmo.soa.client.model.MusicBands;
import ru.ifmo.soa.client.model.ParticipantsSum;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/** Операции обоих сервисов в терминах модели клиента. */
@Component
public class MusicBandApi {
    private final ApiClient api;

    public MusicBandApi(ApiClient api) {
        this.api = api;
    }

    public MusicBandList list(ListQuery q) {
        return api.get(Service.MUSICBAND, "/bands" + q.toServiceQuery(), MusicBandList.class);
    }

    public MusicBand get(String id) {
        return api.get(Service.MUSICBAND, "/bands/" + path(id), MusicBand.class);
    }

    public MusicBand create(BandForm form) {
        return api.exchange(Service.MUSICBAND, "POST", "/bands", form.toXml(), MusicBand.class, 201);
    }

    public MusicBand update(String id, BandForm form) {
        return api.exchange(Service.MUSICBAND, "PUT", "/bands/" + path(id), form.toXml(), MusicBand.class, 200);
    }

    public void delete(String id) {
        api.exchange(Service.MUSICBAND, "DELETE", "/bands/" + path(id), null, Void.class, 204);
    }

    public long participantsSum() {
        return api.get(Service.MUSICBAND, "/bands/participants/sum", ParticipantsSum.class).sum;
    }

    public MusicBands searchByPrefix(String prefix) {
        return api.get(Service.MUSICBAND, "/bands/search/by-name-prefix?prefix=" + query(prefix), MusicBands.class);
    }

    public FrontMen uniqueFrontMen() {
        return api.get(Service.MUSICBAND, "/bands/frontmen/unique", FrontMen.class);
    }

    public MusicBand removeParticipant(String bandId) {
        return api.exchange(Service.GRAMMY, "POST", "/grammy/band/" + path(bandId) + "/participants/remove",
                null, MusicBand.class, 200);
    }

    public GrammyAward reward(String bandId, String genre) {
        return api.exchange(Service.GRAMMY, "POST", "/grammy/band/" + path(bandId) + "/reward/" + path(genre),
                null, GrammyAward.class, 201);
    }

    private static String path(String s) {
        return URLEncoder.encode(s == null ? "" : s.strip(), StandardCharsets.UTF_8).replace("+", "%20");
    }

    private static String query(String s) {
        return URLEncoder.encode(s == null ? "" : s, StandardCharsets.UTF_8);
    }
}
