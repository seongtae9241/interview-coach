package com.interviewcoach.domain.executive.infrastructure;

import com.interviewcoach.domain.aiusage.domain.AiUsageMeter;

/**
 * 임원 면접관 AI. 구현은 Claude(ClaudeExecutiveInterviewClient), 테스트에서는 가짜 구현을 쓴다.
 * 실패하면 AiReviewUnavailableException 을 던진다.
 */
public interface ExecutiveInterviewClient {

    /** 방금 한 답변을 평가하고, 다음에 무엇을 물을지 제안한다 */
    AnswerEvaluationOutput evaluateAnswer(AnswerEvaluationInput input, AiUsageMeter usageMeter);

    /**
     * 방금 평가에서 만든 추천 답변을 "그대로 답했다"고 보고 같은 기준표로 다시 채점한다.
     * 추천 답변이 실제 채점에서도 그 점수를 받는지, 지어낸 사실이 없는지 확인하는 용도.
     */
    ExampleCheckOutput checkExample(AnswerEvaluationInput input, AnswerEvaluationOutput evaluation, AiUsageMeter usageMeter);

    /** 끝난 면접 전체를 읽고 종합 평가를 쓴다 (점수는 서버가 계산해 넘겨 준다) */
    FinalReportOutput writeFinalReport(FinalReportInput input, AiUsageMeter usageMeter);

    String modelName();
}
