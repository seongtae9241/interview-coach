package com.interviewcoach.domain.practice.dto;

import jakarta.validation.constraints.NotNull;

public record MultipleChoiceAnswerRequest(@NotNull(message = "보기를 골라 주세요.") Long choiceId) {
}
