package com.interviewcoach.domain.executive.application;

import java.util.HashMap;
import java.util.Map;

/** 두 답변이 사실상 같은 글인지 (추천 답변을 그대로 붙여 넣었는지) 판단한다. 띄어쓰기·문장부호 차이는 무시한다 */
final class TextSimilarity {

    /** 글자 2개 묶음(bigram) 기준 Dice 유사도가 이 이상이면 같은 답변으로 본다 */
    static final double SAME_ANSWER_THRESHOLD = 0.85;

    private TextSimilarity() {
    }

    static double dice(String left, String right) {
        String a = normalize(left);
        String b = normalize(right);
        if (a.length() < 2 || b.length() < 2) {
            return a.equals(b) && !a.isEmpty() ? 1.0 : 0.0;
        }
        Map<String, Integer> bigrams = new HashMap<>();
        for (int index = 0; index < a.length() - 1; index++) {
            bigrams.merge(a.substring(index, index + 2), 1, Integer::sum);
        }
        int overlap = 0;
        for (int index = 0; index < b.length() - 1; index++) {
            String bigram = b.substring(index, index + 2);
            Integer count = bigrams.get(bigram);
            if (count != null && count > 0) {
                overlap++;
                bigrams.put(bigram, count - 1);
            }
        }
        return 2.0 * overlap / ((a.length() - 1) + (b.length() - 1));
    }

    private static String normalize(String text) {
        return text == null ? "" : text.replaceAll("[\\s\\p{Punct}·…“”‘’]", "");
    }
}
