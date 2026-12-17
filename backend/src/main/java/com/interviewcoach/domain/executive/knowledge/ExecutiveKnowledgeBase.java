package com.interviewcoach.domain.executive.knowledge;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.core.type.TypeReference;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 임원 면접 지식 베이스: 평가 프레임워크, 질문 데이터베이스, 꼬리 질문 규칙, 회사 프로필.
 *
 * <p>왜 프롬프트 한 덩어리가 아니라 파일 여러 개인가?
 * 질문·규칙·채점 기준마다 근거 자료(sourceIds)를 달아 두고, 서버가 질문 선택·횟수 제한·점수 계산을 직접 하기 위해서다.
 * AI 에게는 그때그때 필요한 부분만 보낸다.
 *
 * <p>서버 시작 시 한 번 읽고 검증한다. 형식이 잘못됐으면 기동을 멈춘다 (잘못된 데이터로 면접을 진행하지 않도록).
 */
@Slf4j
@Component
public class ExecutiveKnowledgeBase {

    public static final String OPENER_TYPE = "SELF_INTRO";
    public static final String CLOSING_TYPE = "CLOSING";

    private final EvaluationFramework framework;
    private final Map<String, Competency> competenciesByCode;
    private final List<KnowledgeQuestion> questions;
    private final Map<String, KnowledgeQuestion> questionsById;
    private final List<FollowUpRule> followUpRules;
    private final List<CompanyProfile> companyProfiles;

    public ExecutiveKnowledgeBase() {
        ObjectMapper objectMapper = new ObjectMapper().configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
        this.framework = read(objectMapper, "executive/framework.json", null, EvaluationFramework.class);
        this.questions = readList(objectMapper, "executive/questions.json", "questions", new TypeReference<>() { });
        this.followUpRules = readList(objectMapper, "executive/follow_up_rules.json", "rules", new TypeReference<>() { });
        this.companyProfiles = readList(objectMapper, "executive/company_profiles.json", "profiles", new TypeReference<>() { });
        this.competenciesByCode = framework.competencies().stream()
                .collect(Collectors.toMap(Competency::code, Function.identity(), (first, second) -> first, LinkedHashMap::new));
        this.questionsById = questions.stream()
                .collect(Collectors.toMap(KnowledgeQuestion::id, Function.identity(), (first, second) -> {
                    throw new IllegalStateException("임원 면접 질문 ID 중복: " + first.id());
                }, LinkedHashMap::new));
        validate();
        log.info("임원 면접 지식 베이스: 역량 {}개, 질문 {}개, 꼬리 질문 규칙 {}개, 회사 프로필 {}개",
                competenciesByCode.size(), questions.size(), followUpRules.size(), companyProfiles.size());
    }

    public EvaluationFramework framework() {
        return framework;
    }

    public List<Competency> competencies() {
        return framework.competencies();
    }

    public List<EvaluationArea> evaluationAreas() {
        return framework.evaluationAreas();
    }

    public boolean isEvaluationArea(String code) {
        return code != null && framework.evaluationAreas().stream().anyMatch(area -> area.code().equals(code));
    }

    public Optional<EvaluationArea> evaluationArea(String code) {
        return framework.evaluationAreas().stream().filter(area -> area.code().equals(code)).findFirst();
    }

    public boolean isCompetency(String code) {
        return code != null && competenciesByCode.containsKey(code);
    }

    public Optional<Competency> competency(String code) {
        return Optional.ofNullable(competenciesByCode.get(code));
    }

    public List<KnowledgeQuestion> questions() {
        return questions;
    }

    public Optional<KnowledgeQuestion> question(String id) {
        return Optional.ofNullable(questionsById.get(id));
    }

    public List<FollowUpRule> followUpRules() {
        return followUpRules;
    }

    public boolean isFollowUpRule(String ruleId) {
        return ruleId != null && followUpRules.stream().anyMatch(rule -> rule.id().equals(ruleId));
    }

    /** 첫 질문(자기소개). AI 를 부르지 않고 바로 낸다 */
    public KnowledgeQuestion opener() {
        return questions.stream().filter(question -> OPENER_TYPE.equals(question.type()))
                .min(Comparator.comparing(KnowledgeQuestion::id))
                .orElseThrow();
    }

    /** 회사 이름(또는 별칭)이 일치하는 프로필. 공백·대소문자·(주) 표기는 무시한다 */
    public Optional<CompanyProfile> findCompanyProfile(String companyName) {
        String wanted = normalizeCompanyName(companyName);
        if (wanted.isEmpty()) {
            return Optional.empty();
        }
        return companyProfiles.stream()
                .filter(profile -> normalizeCompanyName(profile.company()).equals(wanted)
                        || (profile.aliases() != null && profile.aliases().stream().map(ExecutiveKnowledgeBase::normalizeCompanyName).anyMatch(wanted::equals)))
                .findFirst();
    }

    static String normalizeCompanyName(String companyName) {
        if (companyName == null) {
            return "";
        }
        return companyName.replace("(주)", "").replace("㈜", "").replace("주식회사", "")
                .replaceAll("\\s+", "").toLowerCase(Locale.ROOT);
    }

    /** 파일끼리 서로 가리키는 코드가 맞는지 확인한다 */
    private void validate() {
        if (competenciesByCode.isEmpty()) {
            throw new IllegalStateException("임원 면접 역량이 비어 있습니다");
        }
        for (Competency competency : framework.competencies()) {
            if (competency.weight() <= 0) {
                throw new IllegalStateException("역량 가중치는 양수여야 합니다: " + competency.code());
            }
            for (String level : List.of("1", "3", "5")) {
                if (competency.anchors() == null || !competency.anchors().containsKey(level)) {
                    throw new IllegalStateException("역량 " + competency.code() + " 에 " + level + "점 기준이 없습니다");
                }
            }
        }
        if (framework.evaluationAreas() == null || framework.evaluationAreas().isEmpty()) {
            throw new IllegalStateException("임원 면접 평가 영역이 비어 있습니다");
        }
        for (EvaluationArea area : framework.evaluationAreas()) {
            if (area.competencies() == null || area.competencies().isEmpty() || !area.competencies().stream().allMatch(competenciesByCode::containsKey)) {
                throw new IllegalStateException("평가 영역 " + area.code() + " 의 역량 코드가 프레임워크에 없습니다");
            }
        }
        Set<String> seenTypes = new HashSet<>();
        for (KnowledgeQuestion question : questions) {
            if (question.question() == null || question.question().isBlank() || question.type() == null) {
                throw new IllegalStateException("질문 내용 또는 유형이 비었습니다: " + question.id());
            }
            if (question.pressure() < 1 || question.pressure() > 3) {
                throw new IllegalStateException("질문 압박 단계는 1~3 이어야 합니다: " + question.id());
            }
            if (question.competencies() == null || question.competencies().isEmpty()
                    || !question.competencies().stream().allMatch(competenciesByCode::containsKey)) {
                throw new IllegalStateException("질문 " + question.id() + " 의 역량 코드가 프레임워크에 없습니다: " + question.competencies());
            }
            seenTypes.add(question.type());
        }
        for (EvaluationArea area : framework.evaluationAreas()) {
            if (area.questionTypes() != null && !seenTypes.containsAll(area.questionTypes())) {
                throw new IllegalStateException("평가 영역 " + area.code() + " 의 질문 유형이 질문 데이터베이스에 없습니다: " + area.questionTypes());
            }
        }
        if (!seenTypes.contains(OPENER_TYPE)) {
            throw new IllegalStateException("자기소개(SELF_INTRO) 질문이 하나는 있어야 합니다");
        }
        for (FollowUpRule rule : followUpRules) {
            if (rule.competencies() != null && !rule.competencies().stream().allMatch(competenciesByCode::containsKey)) {
                throw new IllegalStateException("꼬리 질문 규칙 " + rule.id() + " 의 역량 코드가 프레임워크에 없습니다");
            }
        }
    }

    private static <T> T read(ObjectMapper objectMapper, String path, String unused, Class<T> type) {
        try (InputStream inputStream = new ClassPathResource(path).getInputStream()) {
            return objectMapper.readValue(inputStream, type);
        } catch (IOException readFailure) {
            throw new IllegalStateException("임원 면접 지식 파일을 읽지 못했습니다: " + path, readFailure);
        }
    }

    private static <T> List<T> readList(ObjectMapper objectMapper, String path, String field, TypeReference<List<T>> type) {
        try (InputStream inputStream = new ClassPathResource(path).getInputStream()) {
            JsonNode root = objectMapper.readTree(inputStream);
            JsonNode listNode = root.get(field);
            if (listNode == null || !listNode.isArray()) {
                throw new IllegalStateException(path + " 에 " + field + " 배열이 없습니다");
            }
            return List.copyOf(objectMapper.convertValue(listNode, type));
        } catch (IOException readFailure) {
            throw new IllegalStateException("임원 면접 지식 파일을 읽지 못했습니다: " + path, readFailure);
        }
    }
}
