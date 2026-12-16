package com.interviewcoach.domain.question.application;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.interviewcoach.domain.question.domain.Question;
import com.interviewcoach.domain.question.domain.QuestionCategory;
import com.interviewcoach.domain.question.domain.QuestionRepository;
import com.interviewcoach.domain.question.dto.SeedQuestion;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.Locale;

/**
 * 서버가 뜰 때 seed/questions/*.json 을 읽어 질문 은행을 DB 와 맞춘다.
 *
 * <ul>
 *   <li>처음 보는 code → 새 질문으로 저장</li>
 *   <li>이미 있는 code 인데 내용이 바뀜(해시 다름) → 내용 갱신</li>
 *   <li>내용이 같음 → 아무것도 하지 않음 (재시작해도 빠름)</li>
 * </ul>
 * 질문을 추가·수정하고 싶으면 JSON 만 고치고 다시 배포하면 된다.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class QuestionSeeder implements ApplicationRunner {

    private static final String SEED_FILE_PATTERN = "classpath:seed/questions/*.json";
    private static final int REQUIRED_CHOICE_COUNT = 4;

    private final QuestionRepository questionRepository;
    private final ObjectMapper objectMapper;
    private final TransactionTemplate transactionTemplate;

    /**
     * 파일 하나를 트랜잭션 하나로 처리한다. 중간에 실패해도 앞에서 끝난 파일은 저장된 채로 남고,
     * 다음 기동 때는 해시가 같은 질문을 건너뛰므로 이어서 진행된다.
     */
    @Override
    public void run(ApplicationArguments applicationArguments) throws IOException {
        long startedAtMillis = System.currentTimeMillis();
        Resource[] seedFiles = new PathMatchingResourcePatternResolver().getResources(SEED_FILE_PATTERN);
        int insertedCount = 0;
        int updatedCount = 0;

        for (Resource seedFile : seedFiles) {
            List<SeedQuestion> seedQuestions = readSeedFile(seedFile);
            seedQuestions.forEach(seedQuestion -> validateSeedQuestion(seedQuestion, seedFile.getFilename()));
            int[] fileResult = transactionTemplate.execute(status -> syncSeedFile(seedQuestions));
            insertedCount += fileResult[0];
            updatedCount += fileResult[1];
        }
        log.info("질문 시드 동기화 완료: 파일 {}개, 새 질문 {}개, 갱신 {}개 ({}ms)",
                seedFiles.length, insertedCount, updatedCount, System.currentTimeMillis() - startedAtMillis);
    }

    /** 파일 하나의 질문들을 DB 와 맞춘다. 반환값은 {새로 넣은 수, 갱신한 수} */
    private int[] syncSeedFile(List<SeedQuestion> seedQuestions) {
        // 질문마다 findByCode 를 부르면 DB 왕복이 문항 수만큼 생기므로, 이 파일의 코드들을 한 번에 조회한다
        List<String> seedCodes = seedQuestions.stream().map(SeedQuestion::code).toList();
        Map<String, Question> existingQuestionsByCode = questionRepository.findByCodeIn(seedCodes).stream()
                .collect(Collectors.toMap(Question::getCode, Function.identity()));
        int insertedCount = 0;
        int updatedCount = 0;

        for (SeedQuestion seedQuestion : seedQuestions) {
            String seedContentHash = hashSeedContent(seedQuestion);
            Question question = existingQuestionsByCode.get(seedQuestion.code());

            if (question == null) {
                question = Question.withCode(seedQuestion.code());
                applySeed(question, seedQuestion, seedContentHash);
                questionRepository.save(question);
                insertedCount++;
            } else if (!seedContentHash.equals(question.getContentHash())) {
                applySeed(question, seedQuestion, seedContentHash);
                updatedCount++;
            }
        }
        return new int[] {insertedCount, updatedCount};
    }

    private List<SeedQuestion> readSeedFile(Resource seedFile) throws IOException {
        try (InputStream seedInputStream = seedFile.getInputStream()) {
            return objectMapper.readValue(seedInputStream, new TypeReference<List<SeedQuestion>>() { });
        }
    }

    /** 잘못된 시드는 조용히 넘어가지 않고 서버 기동을 멈춘다 (틀린 문제가 출제되는 것보다 낫다) */
    private void validateSeedQuestion(SeedQuestion seedQuestion, String seedFileName) {
        long correctChoiceCount = seedQuestion.choices().stream().filter(SeedQuestion.SeedChoiceItem::correct).count();
        if (seedQuestion.choices().size() != REQUIRED_CHOICE_COUNT || correctChoiceCount != 1) {
            throw new IllegalStateException("%s 의 %s: 보기는 4개, 정답은 1개여야 합니다".formatted(seedFileName, seedQuestion.code()));
        }
        QuestionCategory.valueOf(seedQuestion.category()); // 없는 분야면 여기서 예외
        if (seedQuestion.difficulty() < 1 || seedQuestion.difficulty() > 3) {
            throw new IllegalStateException("%s 의 %s: 난이도는 1~3이어야 합니다".formatted(seedFileName, seedQuestion.code()));
        }
        if (seedQuestion.importanceBasis() != null
                && !List.of("PUBLIC_SOURCES", "AI_ESTIMATE").contains(seedQuestion.importanceBasis())) {
            throw new IllegalStateException("%s 의 %s: importanceBasis 는 PUBLIC_SOURCES 또는 AI_ESTIMATE 여야 합니다".formatted(seedFileName, seedQuestion.code()));
        }
        if (seedQuestion.importance() != null && (seedQuestion.importance() < 1 || seedQuestion.importance() > 3)) {
            throw new IllegalStateException("%s 의 %s: 중요도는 1~3이어야 합니다".formatted(seedFileName, seedQuestion.code()));
        }
    }

    private void applySeed(Question question, SeedQuestion seedQuestion, String seedContentHash) {
        List<Question.SeedChoice> seedChoices = seedQuestion.choices().stream()
                .map(choiceItem -> new Question.SeedChoice(choiceItem.text(), choiceItem.correct()))
                .toList();
        List<List<String>> normalizedKeywordGroups = seedQuestion.keywordGroups().stream()
                .map(keywordGroup -> keywordGroup.stream().map(keyword -> keyword.toLowerCase(Locale.ROOT).strip()).toList())
                .toList();
        question.applySeedContent(
                QuestionCategory.valueOf(seedQuestion.category()),
                seedQuestion.topic(),
                seedQuestion.difficulty(),
                seedQuestion.importance() == null ? 2 : seedQuestion.importance(),
                seedQuestion.importanceBasis() == null ? "AI_ESTIMATE" : seedQuestion.importanceBasis(),
                seedQuestion.frequencySources() == null ? List.of() : seedQuestion.frequencySources(),
                seedQuestion.interviewerQuestion(),
                seedQuestion.choiceExplanation(),
                seedQuestion.modelAnswer(),
                normalizedKeywordGroups,
                seedQuestion.followUps() == null ? List.of() : seedQuestion.followUps(),
                seedQuestion.source(),
                seedChoices,
                seedContentHash);
    }

    private String hashSeedContent(SeedQuestion seedQuestion) {
        try {
            byte[] seedJsonBytes = objectMapper.writeValueAsString(seedQuestion).getBytes(StandardCharsets.UTF_8);
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(seedJsonBytes));
        } catch (IOException | NoSuchAlgorithmException hashFailure) {
            throw new IllegalStateException("시드 해시 계산 실패: " + seedQuestion.code(), hashFailure);
        }
    }
}
