package ru.ifmo.soa.client.service;

import ru.ifmo.soa.client.model.MusicBand;

/**
 * Поля формы создания/редактирования группы - строки "как ввёл пользователь".
 * Клиент сам не валидирует данные: XML отправляется сервису как есть, чтобы
 * пользователь увидел ответ сервиса (400/422) на невалидный ввод.
 * Пустое необязательное поле = null (элемент не передаётся).
 */
public class BandForm {
    private String name = "";
    private String coordX = "";
    private String coordY = "";
    private String participants = "";
    private String genre = "";
    private String frontManName = "";
    private String frontManWeight = "";
    private String locationX = "";
    private String locationY = "";
    private String locationName = "";
    /** Чекбокс: передать location даже с пустым названием (name может быть пустой строкой). */
    private boolean withLocation;

    public static BandForm of(MusicBand b) {
        BandForm f = new BandForm();
        f.name = b.name;
        f.coordX = String.valueOf(b.coordinates.x);
        f.coordY = String.valueOf(b.coordinates.y);
        f.participants = b.numberOfParticipants == null ? "" : String.valueOf(b.numberOfParticipants);
        f.genre = b.genre == null ? "" : b.genre.name();
        if (b.frontMan != null) {
            f.frontManName = b.frontMan.name;
            f.frontManWeight = b.frontMan.weight == null ? "" : String.valueOf(b.frontMan.weight);
            if (b.frontMan.location != null) {
                f.withLocation = true;
                f.locationX = b.frontMan.location.x == null ? "" : String.valueOf(b.frontMan.location.x);
                f.locationY = b.frontMan.location.y == null ? "" : String.valueOf(b.frontMan.location.y);
                f.locationName = b.frontMan.location.name == null ? "" : b.frontMan.location.name;
            }
        }
        return f;
    }

    public String toXml() {
        StringBuilder x = new StringBuilder("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n<musicBand>");
        x.append(el("name", name));
        x.append("<coordinates>").append(el("x", coordX)).append(el("y", coordY)).append("</coordinates>");
        if (!blank(participants)) {
            x.append(el("numberOfParticipants", participants));
        }
        if (!blank(genre)) {
            x.append(el("genre", genre));
        }
        boolean hasLocation = withLocation || !blank(locationX) || !blank(locationY) || !blank(locationName);
        if (!blank(frontManName) || !blank(frontManWeight) || hasLocation) {
            x.append("<frontMan>").append(el("name", frontManName)).append(el("weight", frontManWeight));
            if (hasLocation) {
                x.append("<location>").append(el("x", locationX)).append(el("y", locationY))
                        .append(el("name", locationName)).append("</location>");
            }
            x.append("</frontMan>");
        }
        return x.append("</musicBand>").toString();
    }

    private static boolean blank(String s) {
        return s == null || s.isBlank();
    }

    private static String el(String tag, String value) {
        return "<" + tag + ">" + escape(value == null ? "" : value.strip()) + "</" + tag + ">";
    }

    static String escape(String s) {
        StringBuilder b = new StringBuilder(s.length());
        for (char c : s.toCharArray()) {
            switch (c) {
                case '<' -> b.append("&lt;");
                case '>' -> b.append("&gt;");
                case '&' -> b.append("&amp;");
                case '"' -> b.append("&quot;");
                case '\'' -> b.append("&apos;");
                default -> b.append(c);
            }
        }
        return b.toString();
    }

    // --- getters / setters для привязки формы ---
    public String getName() { return name; }
    public void setName(String v) { name = v; }
    public String getCoordX() { return coordX; }
    public void setCoordX(String v) { coordX = v; }
    public String getCoordY() { return coordY; }
    public void setCoordY(String v) { coordY = v; }
    public String getParticipants() { return participants; }
    public void setParticipants(String v) { participants = v; }
    public String getGenre() { return genre; }
    public void setGenre(String v) { genre = v; }
    public String getFrontManName() { return frontManName; }
    public void setFrontManName(String v) { frontManName = v; }
    public String getFrontManWeight() { return frontManWeight; }
    public void setFrontManWeight(String v) { frontManWeight = v; }
    public String getLocationX() { return locationX; }
    public void setLocationX(String v) { locationX = v; }
    public String getLocationY() { return locationY; }
    public void setLocationY(String v) { locationY = v; }
    public String getLocationName() { return locationName; }
    public void setLocationName(String v) { locationName = v; }
    public boolean isWithLocation() { return withLocation; }
    public void setWithLocation(boolean v) { withLocation = v; }
}
