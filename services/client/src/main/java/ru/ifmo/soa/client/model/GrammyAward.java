package ru.ifmo.soa.client.model;

import java.time.OffsetDateTime;

public class GrammyAward {
    public long id;
    public int bandId;
    public MusicGenre genre;
    public OffsetDateTime awardedAt;
}
