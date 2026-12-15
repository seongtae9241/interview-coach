package com.interviewcoach.domain.feedback.dto;

/** 화면에서 "AI 첨삭 받기" 버튼을 보여 줄지, 오늘 몇 번 남았는지 알려 준다 */
public record AiStatusResponse(boolean available, int remainingToday, int dailyLimit) {
}
