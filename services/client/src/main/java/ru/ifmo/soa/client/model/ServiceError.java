package ru.ifmo.soa.client.model;

/** Ошибка, полученная от сервиса (или невозможность до него достучаться), в виде для пользователя. */
public class ServiceError {
    /** HTTP-код ответа; 0 - ответа нет (сеть/TLS). */
    public final int status;
    public final String service;
    public final String title;
    public final String message;

    public ServiceError(int status, String service, String title, String message) {
        this.status = status;
        this.service = service;
        this.title = title;
        this.message = message;
    }

    public boolean isInvalidData() {
        return status == 400 || status == 422;
    }
}
