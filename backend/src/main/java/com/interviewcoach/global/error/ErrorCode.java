package com.interviewcoach.global.error;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;

/**
 * 서비스에서 일부러 던지는 오류의 종류.
 * 화면에는 message 만 보여 주고, 내부 원인(스택트레이스·SQL·외부 API 응답)은 절대 응답에 싣지 않는다.
 */
@Getter
@RequiredArgsConstructor
public enum ErrorCode {

    INVALID_INPUT(HttpStatus.BAD_REQUEST, "입력값을 다시 확인해 주세요."),
    DUPLICATE_LOGIN_ID(HttpStatus.CONFLICT, "이미 사용 중인 아이디입니다."),
    LOGIN_FAILED(HttpStatus.UNAUTHORIZED, "아이디 또는 비밀번호가 올바르지 않습니다."),
    AUTHENTICATION_REQUIRED(HttpStatus.UNAUTHORIZED, "로그인이 필요합니다."),
    ACCESS_DENIED(HttpStatus.FORBIDDEN, "접근 권한이 없습니다."),
    PASSWORD_MISMATCH(HttpStatus.BAD_REQUEST, "비밀번호가 올바르지 않습니다."),

    QUESTION_NOT_FOUND(HttpStatus.NOT_FOUND, "질문을 찾을 수 없습니다."),
    SESSION_NOT_FOUND(HttpStatus.NOT_FOUND, "면접 세션을 찾을 수 없습니다."),
    SESSION_ALREADY_FINISHED(HttpStatus.CONFLICT, "이미 끝난 면접입니다."),
    SESSION_ITEM_NOT_CURRENT(HttpStatus.CONFLICT, "지금 진행 중인 질문이 아닙니다."),
    ALREADY_ANSWERED(HttpStatus.CONFLICT, "이미 답변한 질문입니다."),
    ANSWER_MODE_MISMATCH(HttpStatus.BAD_REQUEST, "이 질문은 다른 방식(객관식/주관식)으로 답해야 합니다."),
    NO_QUESTIONS_AVAILABLE(HttpStatus.BAD_REQUEST, "선택한 분야에 출제할 질문이 없습니다."),
    NO_WRONG_ANSWERS(HttpStatus.BAD_REQUEST, "다시 풀 오답이 없습니다. 모의 면접에서 틀린 문제가 생기면 여기에 모입니다."),
    ANSWER_NOT_FOUND(HttpStatus.NOT_FOUND, "답변 기록을 찾을 수 없습니다."),

    TOO_MANY_REQUESTS(HttpStatus.TOO_MANY_REQUESTS, "요청이 너무 잦습니다. 잠시 후 다시 시도해 주세요."),
    AI_BUDGET_EXCEEDED(HttpStatus.TOO_MANY_REQUESTS, "이 계정에 배정된 AI 사용량을 모두 썼습니다. 키워드 분석과 해설은 계속 이용할 수 있습니다."),
    AI_SERVICE_BUDGET_EXCEEDED(HttpStatus.TOO_MANY_REQUESTS, "오늘 서비스 전체의 AI 사용량이 한도에 도달했습니다. 내일 다시 이용해 주세요."),
    AI_TEMPORARILY_UNAVAILABLE(HttpStatus.SERVICE_UNAVAILABLE, "AI 첨삭을 잠시 사용할 수 없습니다. 키워드 기반 분석 결과를 먼저 확인해 주세요."),

    COMPANY_RESEARCH_NOT_FOUND(HttpStatus.NOT_FOUND, "회사 분석 기록을 찾을 수 없습니다."),
    COMPANY_RESEARCH_IN_PROGRESS(HttpStatus.CONFLICT, "이미 분석 중인 회사가 있습니다. 끝난 뒤에 다시 요청해 주세요."),
    COMPANY_RESEARCH_DAILY_LIMIT_EXCEEDED(HttpStatus.TOO_MANY_REQUESTS, "회사 분석은 하루에 5번까지 할 수 있습니다. 내일 다시 이용해 주세요."),
    AI_NOT_CONFIGURED(HttpStatus.SERVICE_UNAVAILABLE, "AI 기능이 꺼져 있어 회사 분석을 할 수 없습니다."),

    EXECUTIVE_INTERVIEW_NOT_FOUND(HttpStatus.NOT_FOUND, "임원 면접 기록을 찾을 수 없습니다."),
    EXECUTIVE_INTERVIEW_FINISHED(HttpStatus.CONFLICT, "이미 끝난 임원 면접입니다."),
    EXECUTIVE_TURN_NOT_CURRENT(HttpStatus.CONFLICT, "지금 진행 중인 질문에만 답할 수 있습니다."),
    EXECUTIVE_RETRY_LIMIT(HttpStatus.CONFLICT, "이 질문에는 더 이상 다시 답할 수 없습니다. 다음 질문으로 넘어가 주세요."),
    EXECUTIVE_ANSWER_REQUIRED(HttpStatus.CONFLICT, "먼저 지금 질문에 답해 주세요."),
    EXECUTIVE_BUSY(HttpStatus.CONFLICT, "앞선 답변을 평가하고 있습니다. 잠시 후 다시 시도해 주세요."),
    EXECUTIVE_NOTHING_TO_FINISH(HttpStatus.BAD_REQUEST, "한 질문 이상 답한 뒤에 면접을 끝낼 수 있습니다."),
    EXECUTIVE_DAILY_LIMIT_EXCEEDED(HttpStatus.TOO_MANY_REQUESTS, "임원 면접은 하루에 5번까지 시작할 수 있습니다. 내일 다시 이용해 주세요."),
    EXECUTIVE_AI_FAILED(HttpStatus.SERVICE_UNAVAILABLE, "AI 면접관이 응답하지 못했습니다. 답변은 저장되지 않았으니 잠시 후 다시 제출해 주세요."),
    EXECUTIVE_AI_NOT_CONFIGURED(HttpStatus.SERVICE_UNAVAILABLE, "AI 기능이 꺼져 있어 임원 면접을 진행할 수 없습니다."),

    INTERNAL_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "일시적인 오류가 발생했습니다.");

    private final HttpStatus httpStatus;
    private final String message;
}
