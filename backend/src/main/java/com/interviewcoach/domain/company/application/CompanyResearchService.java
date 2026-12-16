package com.interviewcoach.domain.company.application;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.interviewcoach.domain.company.domain.CompanyResearch;
import com.interviewcoach.domain.company.domain.CompanyResearchRepository;
import com.interviewcoach.domain.company.domain.CompanyResearchStatus;
import com.interviewcoach.domain.company.dto.CompanyResearchListItemResponse;
import com.interviewcoach.domain.company.dto.CompanyResearchResponse;
import com.interviewcoach.domain.company.dto.StartCompanyResearchRequest;
import com.interviewcoach.domain.company.infrastructure.CompanyResearchClient;
import com.interviewcoach.domain.company.infrastructure.CompanyResearchClient.CompanyResearchResult;
import com.interviewcoach.domain.company.infrastructure.CompanyResearchFailedException;
import com.interviewcoach.domain.company.infrastructure.CompanyResearchInput;
import com.interviewcoach.domain.company.infrastructure.CompanyResearchOutput;
import com.interviewcoach.domain.company.infrastructure.ResearchSource;
import com.interviewcoach.domain.feedback.application.AiUsagePolicy;
import com.interviewcoach.domain.question.domain.QuestionCategory;
import com.interviewcoach.domain.question.domain.QuestionRepository;
import com.interviewcoach.global.error.BusinessException;
import com.interviewcoach.global.error.ErrorCode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.task.AsyncTaskExecutor;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * 회사 분석: 회사 이름을 받으면 AI 가 웹을 조사해 회사 정보·공고 요건·준비할 면접 분야·예상 질문을 정리한다.
 *
 * <p>웹 조사에 1~3분이 걸려, 요청은 바로 "조사 중" 기록만 만들고 돌려준다. 실제 조사는 백그라운드 스레드에서 하고,
 * 화면은 몇 초마다 결과를 다시 조회한다. (Render 앞단 Cloudflare 는 100초가 넘는 요청을 끊기 때문에 한 요청으로 기다릴 수 없다)
 *
 * <p>비용 보호: AI 하루 사용량(첨삭·학습 계획과 합산)에 1회로 세고, 회사 분석만 따로 하루 5회로 한 번 더 막는다.
 * 웹 검색이 여러 번 들어가 일반 첨삭보다 비싸기 때문이다.
 */
@Slf4j
@Service
public class CompanyResearchService {

    static final int DAILY_RESEARCH_LIMIT = 5;
    private static final Duration IN_PROGRESS_WINDOW = Duration.ofMinutes(15);

    private final CompanyResearchRepository companyResearchRepository;
    private final QuestionRepository questionRepository;
    private final AiUsagePolicy aiUsagePolicy;
    private final Optional<CompanyResearchClient> companyResearchClient;
    private final AsyncTaskExecutor backgroundExecutor;
    private final ObjectMapper objectMapper;
    private final Clock applicationClock;

    public CompanyResearchService(CompanyResearchRepository companyResearchRepository, QuestionRepository questionRepository,
                                  AiUsagePolicy aiUsagePolicy, Optional<CompanyResearchClient> companyResearchClient,
                                  @Qualifier("applicationTaskExecutor") AsyncTaskExecutor backgroundExecutor,
                                  ObjectMapper objectMapper, Clock applicationClock) {
        this.companyResearchRepository = companyResearchRepository;
        this.questionRepository = questionRepository;
        this.aiUsagePolicy = aiUsagePolicy;
        this.companyResearchClient = companyResearchClient;
        this.backgroundExecutor = backgroundExecutor;
        this.objectMapper = objectMapper;
        this.applicationClock = applicationClock;
    }

    /** 분석을 접수하고 백그라운드 조사를 시작한다. 결과는 findResearch 로 조회 */
    public CompanyResearchResponse startResearch(Long memberId, StartCompanyResearchRequest request) {
        CompanyResearchClient researchClient = companyResearchClient
                .orElseThrow(() -> new BusinessException(ErrorCode.AI_NOT_CONFIGURED));
        LocalDateTime now = LocalDateTime.now(applicationClock);
        if (companyResearchRepository.existsByMemberIdAndStatusAndCreatedAtAfter(memberId, CompanyResearchStatus.PENDING, now.minus(IN_PROGRESS_WINDOW))) {
            throw new BusinessException(ErrorCode.COMPANY_RESEARCH_IN_PROGRESS);
        }
        if (companyResearchRepository.countByMemberIdAndCreatedAtGreaterThanEqual(memberId, LocalDate.now(applicationClock).atStartOfDay()) >= DAILY_RESEARCH_LIMIT) {
            throw new BusinessException(ErrorCode.COMPANY_RESEARCH_DAILY_LIMIT_EXCEEDED);
        }
        aiUsagePolicy.checkDailyLimit(memberId);

        CompanyResearch savedResearch = companyResearchRepository.save(CompanyResearch.request(memberId,
                request.companyName().strip(), blankToNull(request.positionName()), blankToNull(request.jobPosting()), blankToNull(request.myExperience())));
        CompanyResearchInput researchInput = new CompanyResearchInput(savedResearch.getCompanyName(), savedResearch.getPositionName(),
                savedResearch.getJobPosting(), savedResearch.getMyExperience(), categoryCatalog(), LocalDate.now(applicationClock).toString());
        Long researchId = savedResearch.getId();
        backgroundExecutor.execute(() -> runResearch(researchId, researchClient, researchInput));
        return toResponse(savedResearch);
    }

    /** 백그라운드: 조사 → 결과 저장. 어떤 실패든 기록을 FAILED 로 바꿔 화면이 무한히 기다리지 않게 한다 */
    void runResearch(Long researchId, CompanyResearchClient researchClient, CompanyResearchInput researchInput) {
        try {
            CompanyResearchResult researchResult = researchClient.research(researchInput);
            String resultJson = objectMapper.writeValueAsString(researchResult.output());
            String sourcesJson = objectMapper.writeValueAsString(researchResult.sources());
            updateResearch(researchId, research -> research.complete(resultJson, sourcesJson, researchClient.modelName(), LocalDateTime.now(applicationClock)));
        } catch (CompanyResearchFailedException researchFailure) {
            log.warn("회사 분석 실패 researchId={}: {}", researchId, researchFailure.getMessage());
            updateResearch(researchId, research -> research.fail(researchFailure.getMessage(), LocalDateTime.now(applicationClock)));
        } catch (Exception unexpectedFailure) {
            log.error("회사 분석 중 예상하지 못한 오류 researchId={}", researchId, unexpectedFailure);
            updateResearch(researchId, research -> research.fail("일시적인 오류로 분석하지 못했습니다. 다시 시도해 주세요.", LocalDateTime.now(applicationClock)));
        }
    }

    private void updateResearch(Long researchId, java.util.function.Consumer<CompanyResearch> change) {
        companyResearchRepository.findById(researchId).ifPresent(research -> {
            change.accept(research);
            companyResearchRepository.save(research);
        });
    }

    public CompanyResearchResponse findResearch(Long memberId, Long researchId) {
        CompanyResearch research = companyResearchRepository.findById(researchId)
                .filter(foundResearch -> foundResearch.isOwnedBy(memberId)) // 남의 분석은 "없음"으로 응답 (존재 여부도 숨김)
                .orElseThrow(() -> new BusinessException(ErrorCode.COMPANY_RESEARCH_NOT_FOUND));
        LocalDateTime now = LocalDateTime.now(applicationClock);
        if (research.isStale(now)) {
            research.fail("서버가 다시 시작되어 분석이 중단되었습니다. 다시 요청해 주세요.", now);
            companyResearchRepository.save(research);
        }
        return toResponse(research);
    }

    public List<CompanyResearchListItemResponse> listResearches(Long memberId) {
        return companyResearchRepository.findTop20ByMemberIdOrderByCreatedAtDesc(memberId).stream()
                .map(CompanyResearchListItemResponse::from)
                .toList();
    }

    private CompanyResearchResponse toResponse(CompanyResearch research) {
        CompanyResearchOutput output = readJson(research.getResultJson(), new TypeReference<CompanyResearchOutput>() { });
        List<ResearchSource> sources = Optional.ofNullable(readJson(research.getSourcesJson(), new TypeReference<List<ResearchSource>>() { }))
                .orElse(List.of());
        return new CompanyResearchResponse(research.getId(), research.getCompanyName(), research.getPositionName(), research.getStatus(),
                research.getFailureReason(), output, toRecommendedCategories(output), sources, research.getModelName(),
                research.getCreatedAt(), research.getCompletedAt());
    }

    /** AI 가 고른 분야 코드를 질문 은행 분야와 맞춰 본다. 목록에 없는 코드·중복은 버린다 */
    private List<CompanyResearchResponse.RecommendedCategory> toRecommendedCategories(CompanyResearchOutput output) {
        if (output == null || output.recommendedCategories() == null) {
            return List.of();
        }
        Map<QuestionCategory, Long> questionCountByCategory = questionRepository.countByCategory().stream()
                .collect(Collectors.toMap(QuestionRepository.CategoryQuestionCount::getCategory, QuestionRepository.CategoryQuestionCount::getQuestionCount));
        return output.recommendedCategories().stream()
                .filter(recommendation -> recommendation.category() != null)
                .flatMap(recommendation -> Arrays.stream(QuestionCategory.values())
                        .filter(category -> category.name().equalsIgnoreCase(recommendation.category().strip()))
                        .findFirst()
                        .map(category -> new CompanyResearchResponse.RecommendedCategory(category.name(), category.getDisplayName(),
                                Math.max(1, Math.min(3, recommendation.priority())), recommendation.reason(),
                                recommendation.focusTopics() == null ? List.of() : recommendation.focusTopics(),
                                questionCountByCategory.getOrDefault(category, 0L)))
                        .stream())
                .collect(Collectors.toMap(CompanyResearchResponse.RecommendedCategory::category, recommended -> recommended,
                        (first, duplicate) -> first, java.util.LinkedHashMap::new))
                .values().stream()
                .sorted(Comparator.comparingInt(CompanyResearchResponse.RecommendedCategory::priority))
                .toList();
    }

    private List<String> categoryCatalog() {
        return Arrays.stream(QuestionCategory.values())
                .map(category -> category.name() + ": " + category.getDisplayName() + " (" + category.getGroupName() + ")")
                .toList();
    }

    private <T> T readJson(String json, TypeReference<T> type) {
        if (json == null || json.isBlank()) {
            return null;
        }
        try {
            return objectMapper.readValue(json, type);
        } catch (JsonProcessingException brokenJson) {
            log.warn("회사 분석 결과 JSON 을 읽지 못했습니다: {}", brokenJson.getOriginalMessage());
            return null;
        }
    }

    private static String blankToNull(String text) {
        return text == null || text.isBlank() ? null : text.strip();
    }
}
