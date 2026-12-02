package ru.ifmo.soa.musicband.web;

import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import ru.ifmo.soa.musicband.model.ErrorResponse;

/** Ошибки уровня контейнера (error-page в web.xml) тоже отдаются как XML {@code <error>}. */
@RestController
public class ContainerErrorController {

    @RequestMapping(value = "/container-error", produces = "application/xml")
    public ResponseEntity<ErrorResponse> error(HttpServletRequest request) {
        Object code = request.getAttribute(RequestDispatcher.ERROR_STATUS_CODE);
        HttpStatus status = HttpStatus.resolve(code instanceof Integer i ? i : 404);
        if (status == null) {
            status = HttpStatus.INTERNAL_SERVER_ERROR;
        }
        String message = switch (status) {
            case BAD_REQUEST -> "Некорректный запрос.";
            case NOT_FOUND -> "Ресурс не найден.";
            case METHOD_NOT_ALLOWED -> "Метод не поддерживается для этого ресурса.";
            case SERVICE_UNAVAILABLE -> "Сервис временно недоступен. Повторите запрос позже.";
            default -> "Внутренняя непредвиденная ошибка сервера при обработке запроса.";
        };
        return ApiExceptionHandler.error(status, message);
    }
}
