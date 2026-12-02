package ru.ifmo.soa.grammy.client;

import com.fasterxml.jackson.dataformat.xml.XmlMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import ru.ifmo.soa.grammy.config.XmlMappers;
import ru.ifmo.soa.grammy.model.MusicBand;
import ru.ifmo.soa.grammy.model.MusicBandInput;
import ru.ifmo.soa.grammy.web.ApiException;

import javax.net.ssl.SSLException;
import java.io.IOException;
import java.io.InputStream;
import java.net.ConnectException;
import java.net.SocketTimeoutException;
import java.net.UnknownHostException;
import java.net.http.HttpTimeoutException;
import java.nio.channels.UnresolvedAddressException;
import java.util.function.Supplier;

/**
 * Вызовы REST API MusicBand Service. Ошибки вышестоящего сервиса переводятся в коды спецификации:
 * 404/400/422 передаются как есть, недоступность - 503, таймаут - 504,
 * 5xx, ошибка TLS или некорректный ответ - 502.
 */
@Component
public class MusicBandClient {
    private static final Logger log = LoggerFactory.getLogger(MusicBandClient.class);

    private final RestClient rest;
    private final XmlMapper mapper = XmlMappers.create();

    public MusicBandClient(RestClient musicBandRestClient) {
        this.rest = musicBandRestClient;
    }

    public MusicBand getBand(int id) {
        return call(() -> rest.get().uri("/bands/{id}", id)
                .accept(MediaType.APPLICATION_XML)
                .exchange((req, res) -> readBand(res.getStatusCode().value(), res.getBody(), id, 200)));
    }

    public MusicBand updateBand(int id, MusicBandInput input) {
        byte[] body;
        try {
            body = mapper.writeValueAsBytes(input);
        } catch (IOException e) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Внутренняя ошибка сервера: не удалось сформировать XML для MusicBand Service.");
        }
        return call(() -> rest.put().uri("/bands/{id}", id)
                .contentType(MediaType.APPLICATION_XML)
                .accept(MediaType.APPLICATION_XML)
                .body(body)
                .exchange((req, res) -> readBand(res.getStatusCode().value(), res.getBody(), id, 200)));
    }

    private MusicBand readBand(int status, InputStream body, int id, int expected) {
        byte[] bytes;
        try {
            bytes = body.readAllBytes();
        } catch (HttpTimeoutException | SocketTimeoutException e) {
            throw timeout();
        } catch (IOException e) {
            throw badGateway("ответ MusicBand Service прерван");
        }
        if (status == expected) {
            try {
                return mapper.readValue(bytes, MusicBand.class);
            } catch (IOException e) {
                log.warn("Unparseable MusicBand response", e);
                throw badGateway("MusicBand Service вернул некорректный XML");
            }
        }
        String upstreamMessage = upstreamMessage(bytes);
        switch (status) {
            case 404 -> throw ApiException.notFound(id);
            case 400, 422 -> throw new ApiException(HttpStatus.valueOf(status),
                    "MusicBand Service отклонил данные (" + status + "): " + upstreamMessage);
            case 503 -> throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Сервис временно недоступен: MusicBand Service ответил 503 (" + upstreamMessage + ").");
            case 504 -> throw timeout();
            default -> throw badGateway("MusicBand Service ответил кодом " + status + " (" + upstreamMessage + ")");
        }
    }

    private String upstreamMessage(byte[] bytes) {
        try {
            String msg = mapper.readTree(bytes).path("message").asText("");
            return msg.isEmpty() ? "без описания" : msg;
        } catch (IOException e) {
            return "без описания";
        }
    }

    private <T> T call(Supplier<T> action) {
        try {
            return action.get();
        } catch (ResourceAccessException e) {
            Throwable root = e;
            while (root.getCause() != null && root.getCause() != root) {
                root = root.getCause();
                if (root instanceof HttpTimeoutException || root instanceof SocketTimeoutException) {
                    throw timeout();
                }
                if (root instanceof SSLException) {
                    log.warn("TLS error calling MusicBand Service", e);
                    throw badGateway("ошибка TLS при соединении с MusicBand Service (сертификат не доверен)");
                }
                if (root instanceof ConnectException || root instanceof UnknownHostException
                        || root instanceof UnresolvedAddressException) {
                    break;
                }
            }
            log.warn("MusicBand Service unavailable", e);
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Сервис временно недоступен: не удалось подключиться к MusicBand Service. Повторите запрос позже.");
        }
    }

    private static ApiException timeout() {
        return new ApiException(HttpStatus.GATEWAY_TIMEOUT,
                "Таймаут шлюза: превышено время ожидания ответа от MusicBand Service.");
    }

    private static ApiException badGateway(String reason) {
        return new ApiException(HttpStatus.BAD_GATEWAY, "Ошибочный шлюз: " + reason + ".");
    }
}
