package com.interviewcoach.domain.feedback.dto;

import com.interviewcoach.domain.aiusage.dto.AiBudgetStatus;

/** 화면에서 "AI 첨삭 받기" 버튼을 보여 줄지, 이 계정의 AI 예산이 얼마나 남았는지 알려 준다 */
public record AiStatusResponse(boolean available, AiBudgetStatus budget) {
}
