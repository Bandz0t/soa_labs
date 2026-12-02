package ru.ifmo.soa.musicband.config;

import com.fasterxml.jackson.dataformat.xml.XmlMapper;
import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlRootElement;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpInputMessage;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.http.converter.xml.MappingJackson2XmlHttpMessageConverter;

import javax.xml.stream.XMLInputFactory;
import javax.xml.stream.XMLStreamConstants;
import javax.xml.stream.XMLStreamException;
import javax.xml.stream.XMLStreamReader;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Type;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.Set;

/**
 * Перед разбором Jackson проверяет структуру XML: корневой элемент совпадает с ожидаемым
 * (например, {@code <musicBand>}), а один и тот же дочерний элемент не повторяется
 * (Jackson молча взял бы последнее значение). Нарушение - 400.
 */
public class StrictXmlHttpMessageConverter extends MappingJackson2XmlHttpMessageConverter {
    private final XMLInputFactory inputFactory;

    public StrictXmlHttpMessageConverter(XmlMapper mapper) {
        super(mapper);
        this.inputFactory = mapper.getFactory().getXMLInputFactory();
    }

    @Override
    public Object read(Type type, Class<?> contextClass, HttpInputMessage inputMessage) throws IOException {
        byte[] body = inputMessage.getBody().readAllBytes();
        if (body.length > 0) {
            Class<?> target = type instanceof Class<?> c ? c : null;
            JacksonXmlRootElement root = target == null ? null : target.getAnnotation(JacksonXmlRootElement.class);
            checkStructure(body, root == null ? null : root.localName(), inputMessage);
        }
        HttpInputMessage replay = new HttpInputMessage() {
            @Override
            public InputStream getBody() {
                return new ByteArrayInputStream(body);
            }

            @Override
            public HttpHeaders getHeaders() {
                return inputMessage.getHeaders();
            }
        };
        return super.read(type, contextClass, replay);
    }

    private void checkStructure(byte[] body, String expectedRoot, HttpInputMessage msg) {
        Deque<Set<String>> children = new ArrayDeque<>();
        Deque<String> path = new ArrayDeque<>();
        XMLStreamReader r = null;
        try {
            r = inputFactory.createXMLStreamReader(new ByteArrayInputStream(body));
            while (r.hasNext()) {
                int event = r.next();
                if (event == XMLStreamConstants.START_ELEMENT) {
                    String name = r.getLocalName();
                    if (children.isEmpty()) {
                        if (expectedRoot != null && !expectedRoot.equals(name)) {
                            throw new HttpMessageNotReadableException(
                                    "Корневой элемент XML должен быть <" + expectedRoot + ">, получен <" + name + ">.", msg);
                        }
                    } else if (!children.peek().add(name)) {
                        throw new HttpMessageNotReadableException("Элемент <" + name + "> повторяется внутри <"
                                + path.peek() + ">: каждое поле передаётся не более одного раза.", msg);
                    }
                    children.push(new HashSet<>());
                    path.push(name);
                } else if (event == XMLStreamConstants.END_ELEMENT) {
                    children.pop();
                    path.pop();
                }
            }
        } catch (XMLStreamException e) {
            // Синтаксические ошибки сообщит Jackson при разборе (тот же парсер, тот же ответ 400).
        } finally {
            if (r != null) {
                try {
                    r.close();
                } catch (XMLStreamException ignored) {
                    // ничего
                }
            }
        }
    }
}
