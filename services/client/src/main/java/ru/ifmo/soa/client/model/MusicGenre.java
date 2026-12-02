package ru.ifmo.soa.client.model;

public enum MusicGenre {
    HIP_HOP("Хип-хоп"), SOUL("Соул"), POST_ROCK("Пост-рок"), BRIT_POP("Брит-поп");

    private final String title;

    MusicGenre(String title) {
        this.title = title;
    }

    public String getTitle() {
        return title;
    }
}
