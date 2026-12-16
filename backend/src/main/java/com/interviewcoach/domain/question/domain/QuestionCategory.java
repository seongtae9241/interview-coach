package com.interviewcoach.domain.question.domain;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 면접 질문 분야. 화면 표시 이름과 큰 묶음(CS / 백엔드 / 프론트 / 공통)을 함께 가진다.
 * 시드 JSON 의 category 값은 반드시 이 enum 이름 중 하나여야 한다.
 */
@Getter
@RequiredArgsConstructor
public enum QuestionCategory {

    JAVA("Java", "백엔드"),
    SPRING("Spring", "백엔드"),
    JPA("JPA", "백엔드"),
    DATABASE("데이터베이스", "CS"),
    NETWORK("네트워크", "CS"),
    OS("운영체제", "CS"),
    DATA_STRUCTURE("자료구조·알고리즘", "CS"),
    /** 코딩테스트 문제 풀이 패턴(완전탐색, 그리디, DP, 구현 등). 이론 위주인 DATA_STRUCTURE 와 나눠 둔다. */
    ALGORITHM("알고리즘·코딩테스트", "CS"),
    DESIGN_PATTERN("OOP·설계", "CS"),
    WEB("웹", "공통"),
    SECURITY("보안", "공통"),
    HTML_CSS("HTML·CSS", "프론트엔드"),
    JAVASCRIPT("JavaScript", "프론트엔드"),
    TYPESCRIPT("TypeScript", "프론트엔드"),
    REACT("React", "프론트엔드"),
    INFRA("인프라·협업", "공통"),
    EXPERIENCE("경험·인성", "인성"),
    AI_USAGE("AI 활용", "인성"),
    PROJECT("프로젝트·트레이드오프", "인성");

    private final String displayName;
    private final String groupName;
}
