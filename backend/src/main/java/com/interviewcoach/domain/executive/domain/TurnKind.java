package com.interviewcoach.domain.executive.domain;

public enum TurnKind {
    /** 본 질문: 질문 데이터베이스에서 고른 질문 (자기소개, 지원 동기, 갈등 경험 ...) */
    MAIN,
    /** 꼬리 질문: 바로 앞 답변의 주장·숫자·빈틈을 검증하려고 AI 가 만든 질문 */
    FOLLOW_UP
}
