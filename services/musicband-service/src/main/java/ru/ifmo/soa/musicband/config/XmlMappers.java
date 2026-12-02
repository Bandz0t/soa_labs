package ru.ifmo.soa.musicband.config;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.cfg.CoercionAction;
import com.fasterxml.jackson.databind.cfg.CoercionInputShape;
import com.fasterxml.jackson.databind.type.LogicalType;
import com.fasterxml.jackson.dataformat.xml.XmlMapper;
import com.fasterxml.jackson.dataformat.xml.ser.ToXmlGenerator;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

public final class XmlMappers {
    private XmlMappers() {
    }

    /**
     * Строгий XML-маппер: неизвестные элементы и пустой элемент вместо числа/объекта/жанра
     * дают ошибку разбора (400), null передаётся только отсутствием элемента.
     */
    public static XmlMapper create() {
        XmlMapper mapper = XmlMapper.builder()
                .addModule(new JavaTimeModule())
                .defaultUseWrapper(false)
                .serializationInclusion(JsonInclude.Include.NON_NULL)
                .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
                .disable(DeserializationFeature.ADJUST_DATES_TO_CONTEXT_TIME_ZONE)
                .enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
                .enable(DeserializationFeature.FAIL_ON_NULL_FOR_PRIMITIVES)
                .enable(DeserializationFeature.FAIL_ON_READING_DUP_TREE_KEY)
                .enable(ToXmlGenerator.Feature.WRITE_XML_DECLARATION)
                .build();
        for (LogicalType type : new LogicalType[]{LogicalType.Integer, LogicalType.Float,
                LogicalType.Enum, LogicalType.POJO, LogicalType.DateTime, LogicalType.Boolean}) {
            mapper.coercionConfigFor(type).setCoercion(CoercionInputShape.EmptyString, CoercionAction.Fail);
        }
        return mapper;
    }
}
