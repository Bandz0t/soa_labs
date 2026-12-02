package ru.ifmo.soa.grammy.web;

import org.springframework.http.HttpStatus;

/** Ошибка с HTTP-статусом из спецификации; сериализуется в XML {@code <error>}. */
public class ApiException extends RuntimeException {
    private final HttpStatus status;

    public ApiException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }

    public static ApiException badRequest(String message) {
        return new ApiException(HttpStatus.BAD_REQUEST, message);
    }

    public static ApiException notFound(int id) {
        return new ApiException(HttpStatus.NOT_FOUND, "Музыкальная группа с id=" + id + " не найдена в MusicBand Service.");
    }

    public static ApiException unprocessable(String message) {
        return new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, message);
    }
}
