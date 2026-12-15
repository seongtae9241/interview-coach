package com.interviewcoach.global.common;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

import java.util.ArrayList;
import java.util.List;

/**
 * List&lt;String&gt; ↔ JSON 문자열 변환기.
 * 꼬리질문 목록, 놓친 키워드 목록처럼 "검색 조건으로 쓰지 않는 작은 목록"을 별도 테이블 없이 한 칸에 저장할 때 쓴다.
 */
@Converter
public class StringListJsonConverter implements AttributeConverter<List<String>, String> {

    private static final ObjectMapper JSON_MAPPER = new ObjectMapper();
    private static final TypeReference<List<String>> STRING_LIST_TYPE = new TypeReference<>() { };

    @Override
    public String convertToDatabaseColumn(List<String> stringList) {
        try {
            return JSON_MAPPER.writeValueAsString(stringList == null ? List.of() : stringList);
        } catch (JsonProcessingException conversionFailure) {
            throw new IllegalStateException("목록을 JSON 으로 바꾸지 못했습니다", conversionFailure);
        }
    }

    @Override
    public List<String> convertToEntityAttribute(String jsonText) {
        if (jsonText == null || jsonText.isBlank()) {
            return new ArrayList<>();
        }
        try {
            return new ArrayList<>(JSON_MAPPER.readValue(jsonText, STRING_LIST_TYPE));
        } catch (JsonProcessingException conversionFailure) {
            throw new IllegalStateException("저장된 JSON 목록을 읽지 못했습니다", conversionFailure);
        }
    }
}
