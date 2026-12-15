package com.interviewcoach.domain.practice.application;

import com.interviewcoach.domain.practice.domain.KeywordGradingResult;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * AI 없이도 바로 나오는 1차 채점기: "꼭 말해야 할 개념을 몇 개나 말했나"를 센다.
 *
 * <p>규칙
 * <ol>
 *   <li>답변과 키워드를 모두 소문자로 바꾸고 공백·문장부호를 지운 뒤 포함 여부를 본다
 *       ("Method Area" 와 "methodarea" 를 같게 취급)</li>
 *   <li>키워드 그룹 하나 = 개념 하나. 그룹 안의 동의어 중 하나만 나와도 그 개념을 말한 것으로 본다</li>
 *   <li>부정 접두어 처리: "동기" 를 찾을 때 "비동기" 안의 "동기" 는 세지 않는다 ("블로킹" ↔ "논블로킹" 도 같음)</li>
 *   <li>점수 = 말한 개념 수 / 전체 개념 수 × 100. 답변이 너무 짧으면(공백 제외 40자 미만) 최대 40점</li>
 * </ol>
 * 한계: 뜻은 맞는데 다른 단어로 설명한 경우를 못 잡는다 → 그래서 AI 첨삭으로 2차 평가를 한다.
 */
@Component
public class KeywordAnswerGrader {

    private static final int SHORT_ANSWER_LENGTH = 40;
    private static final int SHORT_ANSWER_MAX_SCORE = 40;
    private static final int NO_KEYWORD_DEFAULT_SCORE = 50;
    private static final List<String> NEGATING_PREFIXES = List.of("비", "논", "non", "a");

    public KeywordGradingResult grade(String answerText, List<List<String>> keywordGroups) {
        String normalizedAnswer = normalize(answerText);
        List<String> matchedKeywords = new ArrayList<>();
        List<String> missingKeywords = new ArrayList<>();

        for (List<String> keywordGroup : keywordGroups) {
            if (keywordGroup.isEmpty()) {
                continue;
            }
            String representativeKeyword = keywordGroup.get(0);
            boolean conceptMentioned = keywordGroup.stream()
                    .map(this::normalize)
                    .filter(normalizedKeyword -> !normalizedKeyword.isEmpty())
                    .anyMatch(normalizedKeyword -> containsWithoutNegation(normalizedAnswer, normalizedKeyword));
            (conceptMentioned ? matchedKeywords : missingKeywords).add(representativeKeyword);
        }

        int conceptCount = matchedKeywords.size() + missingKeywords.size();
        int coverageScore = conceptCount == 0 ? NO_KEYWORD_DEFAULT_SCORE : Math.round(matchedKeywords.size() * 100f / conceptCount);
        int finalScore = normalizedAnswer.length() < SHORT_ANSWER_LENGTH ? Math.min(coverageScore, SHORT_ANSWER_MAX_SCORE) : coverageScore;
        return new KeywordGradingResult(finalScore, matchedKeywords, missingKeywords);
    }

    /** 키워드가 나오는 자리 중 "앞에 부정 접두어가 붙지 않은" 자리가 하나라도 있으면 true */
    private boolean containsWithoutNegation(String normalizedAnswer, String normalizedKeyword) {
        int searchFrom = 0;
        while (true) {
            int foundIndex = normalizedAnswer.indexOf(normalizedKeyword, searchFrom);
            if (foundIndex < 0) {
                return false;
            }
            if (!isNegatedAt(normalizedAnswer, foundIndex, normalizedKeyword)) {
                return true;
            }
            searchFrom = foundIndex + 1;
        }
    }

    private boolean isNegatedAt(String normalizedAnswer, int keywordStartIndex, String normalizedKeyword) {
        for (String negatingPrefix : NEGATING_PREFIXES) {
            if (normalizedKeyword.startsWith(negatingPrefix)) {
                continue; // 키워드 자체가 "비동기" 라면 앞 글자를 볼 필요가 없다
            }
            if ("a".equals(negatingPrefix) && !normalizedKeyword.startsWith("sync")) {
                continue; // 영어 a- 는 asynchronous 처럼 sync 앞에서만 부정 의미
            }
            int prefixStartIndex = keywordStartIndex - negatingPrefix.length();
            if (prefixStartIndex >= 0 && normalizedAnswer.startsWith(negatingPrefix, prefixStartIndex)) {
                return true;
            }
        }
        return false;
    }

    private String normalize(String rawText) {
        if (rawText == null) {
            return "";
        }
        return rawText.toLowerCase(Locale.ROOT).replaceAll("[\\s\\p{Punct}·“”‘’]", "");
    }
}
