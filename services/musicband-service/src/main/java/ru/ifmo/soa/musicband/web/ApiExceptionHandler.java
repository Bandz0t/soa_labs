package ru.ifmo.soa.musicband.web;

import com.fasterxml.jackson.databind.JsonMappingException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.dao.QueryTimeoutException;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.jdbc.CannotGetJdbcConnectionException;
import org.springframework.web.HttpMediaTypeNotAcceptableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.NoHandlerFoundException;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import ru.ifmo.soa.musicband.model.ErrorResponse;

import java.util.stream.Collectors;

/** Все ошибки - XML {@code <error>} с code, равным HTTP-статусу. */
@RestControllerAdvice
public class ApiExceptionHandler {
    private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);

    @ExceptionHandler(ApiException.class)
    public ResponseEntity<ErrorResponse> api(ApiException e) {
        return error(e.getStatus(), e.getMessage());
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> unreadable(HttpMessageNotReadableException e) {
        Throwable cause = e.getCause();
        if (cause instanceof JsonMappingException jme && !jme.getPath().isEmpty()) {
            String path = jme.getPath().stream()
                    .map(r -> r.getFieldName() != null ? r.getFieldName() : "[" + r.getIndex() + "]")
                    .collect(Collectors.joining("."));
            return error(HttpStatus.BAD_REQUEST, "Некорректное значение или неизвестный элемент XML: " + path
                    + ". Проверьте тип поля (числа, даты, жанр HIP_HOP/SOUL/POST_ROCK/BRIT_POP); "
                    + "null передаётся отсутствием элемента, а не пустым элементом.");
        }
        if (cause == null) {
            String msg = e.getMessage();
            if (msg != null && (msg.startsWith("Корневой") || msg.startsWith("Элемент"))) {
                return error(HttpStatus.BAD_REQUEST, msg);
            }
            return error(HttpStatus.BAD_REQUEST, "Тело запроса обязательно: ожидается XML <musicBand>.");
        }
        return error(HttpStatus.BAD_REQUEST, "Некорректный XML в теле запроса.");
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<ErrorResponse> mediaType(HttpMediaTypeNotSupportedException e) {
        return error(HttpStatus.BAD_REQUEST, "Тело запроса должно иметь Content-Type application/xml.");
    }

    @ExceptionHandler(HttpMediaTypeNotAcceptableException.class)
    public ResponseEntity<ErrorResponse> notAcceptable(HttpMediaTypeNotAcceptableException e) {
        return error(HttpStatus.NOT_ACCEPTABLE, "Сервис возвращает только application/xml.");
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ErrorResponse> method(HttpRequestMethodNotSupportedException e) {
        return error(HttpStatus.METHOD_NOT_ALLOWED, "Метод " + e.getMethod() + " не поддерживается для этого ресурса.");
    }

    @ExceptionHandler({NoHandlerFoundException.class, NoResourceFoundException.class})
    public ResponseEntity<ErrorResponse> noHandler(Exception e) {
        return error(HttpStatus.NOT_FOUND, "Ресурс не найден.");
    }

    @ExceptionHandler({CannotGetJdbcConnectionException.class, DataAccessResourceFailureException.class})
    public ResponseEntity<ErrorResponse> dbUnavailable(Exception e) {
        log.error("Database unavailable", e);
        return error(HttpStatus.SERVICE_UNAVAILABLE, "Сервис временно недоступен: нет соединения с базой данных. Повторите запрос позже.");
    }

    @ExceptionHandler(QueryTimeoutException.class)
    public ResponseEntity<ErrorResponse> dbTimeout(Exception e) {
        log.error("Database timeout", e);
        return error(HttpStatus.INTERNAL_SERVER_ERROR, "Внутренняя ошибка сервера: превышено время выполнения запроса к базе данных.");
    }

    @ExceptionHandler(ArithmeticException.class)
    public ResponseEntity<ErrorResponse> overflow(ArithmeticException e) {
        return error(HttpStatus.INTERNAL_SERVER_ERROR, "Внутренняя ошибка сервера: переполнение int64 при подсчёте суммы участников.");
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> other(Exception e) {
        log.error("Unexpected error", e);
        return error(HttpStatus.INTERNAL_SERVER_ERROR, "Внутренняя непредвиденная ошибка сервера при обработке запроса.");
    }

    static ResponseEntity<ErrorResponse> error(HttpStatus status, String message) {
        return ResponseEntity.status(status).contentType(MediaType.APPLICATION_XML)
                .body(new ErrorResponse(status.value(), message));
    }
}
