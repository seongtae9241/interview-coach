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
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;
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

    @Override
    @Transactional
    public void run(ApplicationArguments applicationArguments) throws IOException {
        Resource[] seedFiles = new PathMatchingResourcePatternResolver().getResources(SEED_FILE_PATTERN);
        int insertedCount = 0;
        int updatedCount = 0;

        for (Resource seedFile : seedFiles) {
            for (SeedQuestion seedQuestion : readSeedFile(seedFile)) {
                validateSeedQuestion(seedQuestion, seedFile.getFilename());
                String seedContentHash = hashSeedContent(seedQuestion);
                Question question = questionRepository.findByCode(seedQuestion.code()).orElse(null);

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
        }
        log.info("질문 시드 동기화 완료: 파일 {}개, 새 질문 {}개, 갱신 {}개", seedFiles.length, insertedCount, updatedCount);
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
