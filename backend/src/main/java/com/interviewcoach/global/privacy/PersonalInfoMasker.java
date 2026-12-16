package com.interviewcoach.global.privacy;

import java.util.List;
import java.util.regex.Pattern;

/**
 * 외부(Claude API·웹 검색)로 보내는 글에서 개인정보로 보이는 값을 가린다.
 *
 * <p>사용자가 답변이나 경험 글에 실수로 연락처·주민등록번호를 적어도, 그 값이 우리 서버 밖으로 나가지 않게 한다.
 * 원문은 본인만 볼 수 있는 DB 에 그대로 두고(본인 기록이므로), AI 에 보내는 사본만 가린다.
 * 면접 답변에는 숫자가 많이 나오므로(포트 번호, 버전, 시간복잡도 등) 형식이 분명한 것만 가린다.
 */
public final class PersonalInfoMasker {

    private record Rule(Pattern pattern, String replacement) {
    }

    /** 순서가 중요하다: 주민등록번호를 전화번호·카드번호보다 먼저 가린다 */
    private static final List<Rule> RULES = List.of(
            // 주민등록번호·외국인등록번호: 앞 6자리(생년월일) - 뒤 7자리(첫 자리 1~8)
            new Rule(Pattern.compile("(?<!\\d)\\d{2}(?:0[1-9]|1[0-2])(?:0[1-9]|[12]\\d|3[01])\\s?-\\s?[1-8]\\d{6}(?!\\d)"), "[주민등록번호]"),
            // 이메일
            new Rule(Pattern.compile("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}"), "[이메일]"),
            // 카드번호: 4자리씩 네 묶음
            new Rule(Pattern.compile("(?<!\\d)\\d{4}[-\\s]\\d{4}[-\\s]\\d{4}[-\\s]\\d{4}(?!\\d)"), "[카드번호]"),
            // 휴대전화: 010-1234-5678, 010 1234 5678, 01012345678, +82 10-1234-5678
            new Rule(Pattern.compile("(?:\\+82[-\\s]?|(?<!\\d)0)1[016789][-.\\s]?\\d{3,4}[-.\\s]?\\d{4}(?!\\d)"), "[전화번호]"),
            // 지역번호 유선전화: 02-123-4567, 031-1234-5678 (구분자가 있는 것만)
            new Rule(Pattern.compile("(?<!\\d)0(?:2|[3-6][1-5])[-.)]\\s?\\d{3,4}[-.]\\d{4}(?!\\d)"), "[전화번호]")
    );

    private PersonalInfoMasker() {
    }

    public static String mask(String text) {
        if (text == null || text.isBlank()) {
            return text;
        }
        String masked = text;
        for (Rule rule : RULES) {
            masked = rule.pattern().matcher(masked).replaceAll(rule.replacement());
        }
        return masked;
    }
}
