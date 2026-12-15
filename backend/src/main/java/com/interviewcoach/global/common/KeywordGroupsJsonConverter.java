package com.interviewcoach.global.common;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

import java.util.ArrayList;
import java.util.List;

/**
 * 핵심 키워드 그룹 (List&lt;List&lt;String&gt;&gt;) ↔ JSON 문자열 변환기.
 * 예: [["heap","힙"],["stack","스택"]] — 바깥 목록 하나가 "꼭 말해야 할 개념 하나", 안쪽은 그 개념의 동의어 표기들.
 */
@Converter
public class KeywordGroupsJsonConverter implements AttributeConverter<List<List<String>>, String> {

    private static final ObjectMapper JSON_MAPPER = new ObjectMapper();
    private static final TypeReference<List<List<String>>> KEYWORD_GROUPS_TYPE = new TypeReference<>() { };

    @Override
    public String convertToDatabaseColumn(List<List<String>> keywordGroups) {
        try {
            return JSON_MAPPER.writeValueAsString(keywordGroups == null ? List.of() : keywordGroups);
        } catch (JsonProcessingException conversionFailure) {
            throw new IllegalStateException("키워드 그룹을 JSON 으로 바꾸지 못했습니다", conversionFailure);
        }
    }

    @Override
    public List<List<String>> convertToEntityAttribute(String jsonText) {
        if (jsonText == null || jsonText.isBlank()) {
            return new ArrayList<>();
        }
        try {
            return JSON_MAPPER.readValue(jsonText, KEYWORD_GROUPS_TYPE);
        } catch (JsonProcessingException conversionFailure) {
            throw new IllegalStateException("저장된 키워드 그룹을 읽지 못했습니다", conversionFailure);
        }
    }
}
