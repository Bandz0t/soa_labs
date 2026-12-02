package ru.ifmo.soa.client.service;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.dataformat.xml.XmlMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;
import ru.ifmo.soa.client.model.ServiceError;

import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLException;
import javax.net.ssl.TrustManagerFactory;
import java.io.IOException;
import java.io.InputStream;
import java.net.ConnectException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyStore;
import java.time.Duration;

/**
 * HTTPS-клиент обоих сервисов. Успешный XML-ответ разбирается в модель,
 * любой другой исход превращается в {@link ServiceCallException} с понятным пользователю текстом.
 */
@Component
public class ApiClient {
    private static final Logger log = LoggerFactory.getLogger(ApiClient.class);

    private final HttpClient http;
    private final XmlMapper mapper;
    private final String musicBandUrl;
    private final String grammyUrl;

    public ApiClient(Environment env) throws Exception {
        HttpClient.Builder b = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .followRedirects(HttpClient.Redirect.NEVER);
        String trustStore = env.getProperty("truststore", "");
        if (!trustStore.isEmpty()) {
            b.sslContext(sslContext(trustStore, env.getProperty("truststore.password", "changeit")));
        }
        this.http = b.build();
        this.musicBandUrl = https(env.getRequiredProperty("musicband.url"));
        this.grammyUrl = https(env.getRequiredProperty("grammy.url"));
        this.mapper = XmlMapper.builder()
                .addModule(new JavaTimeModule())
                .defaultUseWrapper(false)
                .serializationInclusion(JsonInclude.Include.NON_NULL)
                .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
                .disable(DeserializationFeature.ADJUST_DATES_TO_CONTEXT_TIME_ZONE)
                .build();
    }

    public String baseUrl(Service service) {
        return service == Service.MUSICBAND ? musicBandUrl : grammyUrl;
    }

    public <T> T get(Service service, String pathAndQuery, Class<T> type) {
        return exchange(service, "GET", pathAndQuery, null, type, 200);
    }

    /** body - XML-строка или null; expected - код успешного ответа. */
    public <T> T exchange(Service service, String method, String pathAndQuery, String body, Class<T> type, int expected) {
        HttpRequest.Builder rb = HttpRequest.newBuilder(URI.create(baseUrl(service) + pathAndQuery))
                .timeout(Duration.ofSeconds(15))
                .header("Accept", "application/xml");
        if (body != null) {
            rb.header("Content-Type", "application/xml; charset=UTF-8")
                    .method(method, HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8));
        } else {
            rb.method(method, HttpRequest.BodyPublishers.noBody());
        }
        HttpResponse<byte[]> res;
        try {
            res = http.send(rb.build(), HttpResponse.BodyHandlers.ofByteArray());
        } catch (HttpTimeoutException e) {
            throw fail(service, 0, "Сервис не ответил вовремя", service.title + " не ответил за отведённое время.");
        } catch (ConnectException e) {
            throw fail(service, 0, "Сервис недоступен", "Не удалось подключиться к " + service.title + " (" + baseUrl(service) + ").");
        } catch (SSLException e) {
            throw fail(service, 0, "Ошибка TLS", "Не удалось установить HTTPS-соединение с " + service.title + ": " + e.getMessage());
        } catch (IOException e) {
            log.warn("Request to {} failed", service.title, e);
            throw fail(service, 0, "Сервис недоступен", "Ошибка соединения с " + service.title + ": " + e.getMessage());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw fail(service, 0, "Запрос прерван", "Запрос к " + service.title + " был прерван.");
        }
        int status = res.statusCode();
        if (status == expected) {
            if (type == Void.class) {
                return null;
            }
            try {
                return mapper.readValue(res.body(), type);
            } catch (IOException e) {
                log.warn("Unparseable response from {}", service.title, e);
                throw fail(service, status, "Некорректный ответ сервиса",
                        service.title + " вернул данные, которые не удалось разобрать: " + snippet(res.body()));
            }
        }
        throw fail(service, status, titleFor(status), messageFrom(res.body()));
    }

    private String messageFrom(byte[] body) {
        try {
            JsonNode node = mapper.readTree(body);
            String msg = node.path("message").asText("");
            if (!msg.isEmpty()) {
                return msg;
            }
        } catch (IOException ignored) {
            // не XML <error>
        }
        return body.length == 0 ? "Сервис не сообщил подробностей." : "Ответ сервиса: " + snippet(body);
    }

    private static String snippet(byte[] body) {
        String s = new String(body, StandardCharsets.UTF_8).replaceAll("\\s+", " ");
        return s.length() > 300 ? s.substring(0, 300) + "…" : s;
    }

    static String titleFor(int status) {
        return switch (status) {
            case 400 -> "Сервис отклонил запрос: неверный формат данных или параметров (400)";
            case 404 -> "Объект не найден (404)";
            case 405 -> "Операция не поддерживается (405)";
            case 422 -> "Сервис отклонил невалидные данные: нарушены ограничения модели (422)";
            case 500 -> "Внутренняя ошибка сервиса (500)";
            case 502 -> "Ошибка шлюза: некорректный ответ вышестоящего сервиса (502)";
            case 503 -> "Сервис временно недоступен (503)";
            case 504 -> "Таймаут шлюза: вышестоящий сервис не ответил вовремя (504)";
            default -> "Неожиданный ответ сервиса (" + status + ")";
        };
    }

    private static ServiceCallException fail(Service service, int status, String title, String message) {
        return new ServiceCallException(new ServiceError(status, service.title, title, message));
    }

    private static String https(String url) {
        if (!url.startsWith("https://")) {
            throw new IllegalStateException("Адрес сервиса должен использовать https: " + url);
        }
        return url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
    }

    private static SSLContext sslContext(String path, String password) throws Exception {
        KeyStore ks = KeyStore.getInstance("PKCS12");
        try (InputStream in = Files.newInputStream(Path.of(path))) {
            ks.load(in, password.toCharArray());
        }
        TrustManagerFactory tmf = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());
        tmf.init(ks);
        SSLContext ctx = SSLContext.getInstance("TLS");
        ctx.init(null, tmf.getTrustManagers(), null);
        return ctx;
    }
}
