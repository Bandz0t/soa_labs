package ru.ifmo.soa.client.service;

import ru.ifmo.soa.client.model.ServiceError;

public class ServiceCallException extends RuntimeException {
    private final ServiceError error;

    public ServiceCallException(ServiceError error) {
        super(error.title + ": " + error.message);
        this.error = error;
    }

    public ServiceError getError() {
        return error;
    }
}
