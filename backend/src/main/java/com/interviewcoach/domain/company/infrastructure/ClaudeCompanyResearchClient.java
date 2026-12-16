package com.interviewcoach.domain.company.infrastructure;

import com.anthropic.client.AnthropicClient;
import com.anthropic.core.http.StreamResponse;
import com.anthropic.helpers.MessageAccumulator;
import com.anthropic.models.messages.RawContentBlockStartEvent;
import com.anthropic.models.messages.RawMessageStreamEvent;
import com.anthropic.models.messages.ServerToolUseBlock;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.MissingNode;
import com.anthropic.client.okhttp.AnthropicOkHttpClient;
import com.anthropic.errors.AnthropicIoException;
import com.anthropic.errors.AnthropicServiceException;
import com.anthropic.errors.RateLimitException;
import com.anthropic.errors.UnauthorizedException;
import com.anthropic.models.messages.Container;
import com.anthropic.models.messages.ContentBlock;
import com.anthropic.models.messages.Message;
import com.anthropic.models.messages.MessageCreateParams;
import com.anthropic.models.messages.MessageParam;
import com.anthropic.models.messages.StopReason;
import com.anthropic.models.messages.StructuredMessage;
import com.anthropic.models.messages.StructuredMessageCreateParams;
import com.anthropic.models.messages.TextBlock;
import com.anthropic.models.messages.UserLocation;
import com.anthropic.models.messages.WebFetchTool20260318;
import com.anthropic.models.messages.WebSearchTool20260318;
import com.interviewcoach.domain.aiusage.domain.AiUsageMeter;
import com.interviewcoach.domain.feedback.infrastructure.AiProperties;
import com.interviewcoach.domain.feedback.infrastructure.ClaudeUsageRecorder;
import lombok.extern.slf4j.Slf4j;

import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Claude API 로 회사를 조사한다.
 *
 * <ol>
 *   <li>조사: 서버 쪽 웹 검색·웹 페이지 읽기 도구를 켜고 조사 메모를 받는다. 출처 URL 은 모델이 쓴 글이 아니라
 *       응답의 인용(citation)·읽은 페이지 정보에서 꺼낸다 → 존재하지 않는 링크를 보여 줄 일이 없다.</li>
 *   <li>정리: 도구 없이 메모만 넘기고 구조화 출력(CompanyResearchOutput)으로 화면용 JSON 을 받는다.</li>
 * </ol>
 * 웹 도구는 서버 쪽에서 반복 실행되다가 횟수 한도에 닿으면 pause_turn 으로 멈추는데, 그 응답을 그대로 이어 붙여 다시 보내면 이어서 진행한다.
 */
@Slf4j
public class ClaudeCompanyResearchClient implements CompanyResearchClient {

    private static final long RESEARCH_MAX_TOKENS = 16_000L;
    private static final long SUMMARY_MAX_TOKENS = 20_000L;
    /** 웹 검색 최대 횟수 (진행 화면의 "n / 12회" 에도 쓴다) */
    public static final int MAX_WEB_SEARCHES = 12;
    private static final long MAX_WEB_FETCHES = 4L;
    private static final int MAX_PAUSE_RESUMES = 4;
    private static final int MAX_SOURCES = 15;
    /** 웹 검색이 여러 번 돌면 한 요청에 몇 분이 걸릴 수 있다 (백그라운드에서 돌므로 화면은 기다리지 않는다) */
    private static final Duration RESEARCH_REQUEST_TIMEOUT = Duration.ofMinutes(5);

    private static final ObjectMapper TOOL_INPUT_READER = new ObjectMapper();

    private final AnthropicClient anthropicClient;
    private final String modelName;

    public ClaudeCompanyResearchClient(AiProperties aiProperties) {
        this.anthropicClient = AnthropicOkHttpClient.builder()
                .apiKey(aiProperties.apiKey())   // 환경변수에서 읽은 키 (로그에 남기지 않음)
                .timeout(RESEARCH_REQUEST_TIMEOUT)
                .maxRetries(1)
                .build();
        this.modelName = aiProperties.model();
    }

    @Override
    public String modelName() {
        return modelName;
    }

    @Override
    public CompanyResearchResult research(CompanyResearchInput researchInput, AiUsageMeter usageMeter, ResearchProgressListener progress) {
        try {
            progress.researchStarted();
            ResearchMemo researchMemo = collectResearchMemo(researchInput, usageMeter, progress);
            stopIfOverBudget(usageMeter);
            progress.summarizing();
            CompanyResearchOutput output = summarize(researchInput, researchMemo, usageMeter, progress);
            return new CompanyResearchResult(output, researchMemo.sources());
        } catch (UnauthorizedException invalidKey) {
            log.error("[회사 분석] Claude API 키가 거부되었습니다. ANTHROPIC_API_KEY 환경변수를 확인하세요.");
            throw new CompanyResearchFailedException("AI 설정 문제로 분석하지 못했습니다. 관리자에게 알려 주세요.", invalidKey);
        } catch (RateLimitException rateLimited) {
            log.warn("[회사 분석] Claude API 요청 한도 초과");
            throw new CompanyResearchFailedException("AI 요청이 몰려 분석하지 못했습니다. 잠시 후 다시 시도해 주세요.", rateLimited);
        } catch (AnthropicServiceException serviceError) {
            log.warn("[회사 분석] Claude API 오류 status={}", serviceError.statusCode());
            throw new CompanyResearchFailedException("AI 서버 오류로 분석하지 못했습니다. 잠시 후 다시 시도해 주세요.", serviceError);
        } catch (AnthropicIoException networkError) {
            log.warn("[회사 분석] Claude API 네트워크 오류: {}", networkError.getMessage());
            throw new CompanyResearchFailedException("네트워크 오류로 분석하지 못했습니다. 잠시 후 다시 시도해 주세요.", networkError);
        }
    }

    /** 남은 AI 예산을 다 썼으면 다음 API 호출을 하지 않고 멈춘다 */
    private static void stopIfOverBudget(AiUsageMeter usageMeter) {
        if (usageMeter.isOverLimit()) {
            throw new CompanyResearchFailedException("이 계정의 AI 사용량 한도에 도달해 분석을 멈췄습니다.");
        }
    }

    /** 1단계: 웹 검색으로 조사 메모 + 출처 목록 */
    private ResearchMemo collectResearchMemo(CompanyResearchInput researchInput, AiUsageMeter usageMeter, ResearchProgressListener progress) {
        List<MessageParam> conversation = new ArrayList<>();
        conversation.add(MessageParam.ofUser(CompanyResearchPrompts.buildResearchRequest(researchInput)));

        StringBuilder memoText = new StringBuilder();
        Map<String, ResearchSource> sourcesByUrl = new LinkedHashMap<>();       // 글이 인용했거나 직접 읽은 문서 (먼저 보여 줌)
        Map<String, ResearchSource> searchResultsByUrl = new LinkedHashMap<>(); // 검색 결과로 받은 문서 (출처가 적을 때 채움)
        String containerId = null;

        for (int resumeCount = 0; ; resumeCount++) {
            MessageCreateParams.Builder requestBuilder = MessageCreateParams.builder()
                    .model(modelName)
                    .maxTokens(RESEARCH_MAX_TOKENS)
                    .system(CompanyResearchPrompts.RESEARCH_SYSTEM_PROMPT)
                    .addTool(WebSearchTool20260318.builder()
                            .maxUses(MAX_WEB_SEARCHES)
                            .userLocation(UserLocation.builder().country("KR").timezone("Asia/Seoul").build())
                            .build())
                    .addTool(WebFetchTool20260318.builder().maxUses(MAX_WEB_FETCHES).build())
                    .messages(conversation);
            if (containerId != null) {
                requestBuilder.container(containerId); // 웹 도구의 결과 거르기 단계가 쓰는 컨테이너를 이어서 쓴다
            }
            Message response = streamResearchTurn(requestBuilder.build(), progress);
            ClaudeUsageRecorder.record(usageMeter, response.usage());
            containerId = response.container().map(Container::id).orElse(containerId);
            collectTextAndSources(response, memoText, sourcesByUrl, searchResultsByUrl);

            Optional<StopReason> stopReason = response.stopReason();
            if (stopReason.isPresent() && StopReason.REFUSAL.equals(stopReason.get())) {
                throw new CompanyResearchFailedException("AI 가 이 요청을 처리하지 않았습니다. 회사 이름을 확인해 주세요.");
            }
            if (stopReason.isPresent() && StopReason.PAUSE_TURN.equals(stopReason.get())) {
                if (resumeCount >= MAX_PAUSE_RESUMES) {
                    throw new CompanyResearchFailedException("조사가 너무 길어져 멈췄습니다. 잠시 후 다시 시도해 주세요.");
                }
                stopIfOverBudget(usageMeter);
                conversation.add(response.toParam()); // 멈춘 응답을 그대로 붙여 보내면 서버가 이어서 진행한다
                continue;
            }
            break; // END_TURN 또는 MAX_TOKENS: 지금까지 쓴 메모로 진행
        }

        if (memoText.toString().isBlank()) {
            throw new CompanyResearchFailedException("회사 정보를 찾지 못했습니다. 회사 이름을 정확히 입력하거나 채용 공고를 붙여 넣어 주세요.");
        }
        // 검색 결과에는 이름이 비슷한 다른 회사 문서도 섞여 오므로, 제목에 회사 이름이 들어간 것만 채운다
        String companyKeyword = toCompanyKeyword(researchInput.companyName());
        searchResultsByUrl.forEach((url, source) -> {
            if (toCompanyKeyword(source.title()).contains(companyKeyword)) {
                sourcesByUrl.putIfAbsent(url, source);
            }
        });
        List<ResearchSource> sources = sourcesByUrl.values().stream().limit(MAX_SOURCES).toList();
        log.info("[회사 분석] 조사 메모 {}자, 출처 {}개", memoText.length(), sources.size());
        return new ResearchMemo(memoText.toString(), sources);
    }

    /**
     * 조사 요청 한 번을 스트리밍으로 받는다.
     *
     * <p>결과는 한 번에 받는 것과 똑같이 MessageAccumulator 로 모아 Message 로 돌려준다.
     * 스트리밍으로 받는 이유는 오직 진행 상황 때문이다: 응답 조각이 도착하는 순간 "검색어 ○○로 검색",
     * "페이지 읽음", "메모 작성 중" 을 알 수 있어, 1~3분 동안 화면이 멈춘 것처럼 보이지 않게 한다.
     * 검색어·주소 같은 도구 입력은 input_json 조각으로 나눠 오므로, 블록이 끝날 때 모아서 읽는다.
     */
    private Message streamResearchTurn(MessageCreateParams researchRequest, ResearchProgressListener progress) {
        MessageAccumulator accumulator = MessageAccumulator.create();
        Map<Long, ServerToolUseBlock.Name> toolNameByIndex = new HashMap<>();
        Map<Long, StringBuilder> toolInputByIndex = new HashMap<>();
        boolean[] writingAnnounced = {false};
        try (StreamResponse<RawMessageStreamEvent> eventStream = anthropicClient.messages().createStreaming(researchRequest)) {
            eventStream.stream().forEach(event -> {
                accumulator.accumulate(event);
                event.contentBlockStart().ifPresent(blockStart -> {
                    RawContentBlockStartEvent.ContentBlock block = blockStart.contentBlock();
                    block.serverToolUse().ifPresent(toolUse -> {
                        toolNameByIndex.put(blockStart.index(), toolUse.name());
                        toolInputByIndex.put(blockStart.index(), new StringBuilder());
                        writingAnnounced[0] = false; // 다시 검색하러 가면, 그다음 글쓰기도 새로 알린다
                    });
                    block.webSearchToolResult().ifPresent(searchResult -> progress.searchFinished(
                            searchResult.content().resultBlocks().map(List::size).orElse(0)));
                    block.webFetchToolResult().ifPresent(fetchResult -> fetchResult.content().webFetchBlock()
                            .ifPresent(fetchedPage -> progress.pageRead(fetchedPage.content().title().orElse(fetchedPage.url()))));
                    if (block.isText() && !writingAnnounced[0]) {
                        writingAnnounced[0] = true;
                        progress.writingNotes();
                    }
                });
                event.contentBlockDelta().ifPresent(blockDelta -> blockDelta.delta().inputJson().ifPresent(inputJson -> {
                    StringBuilder toolInput = toolInputByIndex.get(blockDelta.index());
                    if (toolInput != null) {
                        toolInput.append(inputJson.partialJson());
                    }
                }));
                event.contentBlockStop().ifPresent(blockStop -> {
                    ServerToolUseBlock.Name toolName = toolNameByIndex.remove(blockStop.index());
                    StringBuilder toolInput = toolInputByIndex.remove(blockStop.index());
                    if (toolName != null) {
                        reportToolCall(toolName, toolInput == null ? "" : toolInput.toString(), progress);
                    }
                });
            });
        }
        return accumulator.message();
    }

    /** 서버 도구 호출(검색어·주소)이 다 도착하면 진행 상황으로 알린다 */
    private void reportToolCall(ServerToolUseBlock.Name toolName, String inputJson, ResearchProgressListener progress) {
        JsonNode toolInput = readToolInput(inputJson);
        if (ServerToolUseBlock.Name.WEB_SEARCH.equals(toolName)) {
            progress.searching(toolInput.path("query").asText(""));
        } else if (ServerToolUseBlock.Name.WEB_FETCH.equals(toolName)) {
            progress.readingPage(toolInput.path("url").asText(""));
        }
    }

    private static JsonNode readToolInput(String inputJson) {
        if (inputJson == null || inputJson.isBlank()) {
            return MissingNode.getInstance();
        }
        try {
            return TOOL_INPUT_READER.readTree(inputJson);
        } catch (JsonProcessingException brokenInput) {
            return MissingNode.getInstance(); // 진행 안내용일 뿐이라 못 읽어도 조사는 계속한다
        }
    }

    /** 회사 이름 비교용: (주)·㈜·주식회사 와 공백을 빼고 소문자로 맞춘다 */
    private static String toCompanyKeyword(String name) {
        if (name == null) {
            return "";
        }
        return name.replace("(주)", "").replace("㈜", "").replace("주식회사", "")
                .replaceAll("\\s+", "").toLowerCase(java.util.Locale.ROOT);
    }

    /** 응답의 글과, 글이 인용한 웹 문서·직접 읽은 페이지·검색 결과 주소를 모은다 (http/https 만) */
    private void collectTextAndSources(Message response, StringBuilder memoText, Map<String, ResearchSource> sourcesByUrl,
                                       Map<String, ResearchSource> searchResultsByUrl) {
        for (ContentBlock contentBlock : response.content()) {
            contentBlock.text().ifPresent((TextBlock textBlock) -> {
                memoText.append(textBlock.text());
                textBlock.citations().ifPresent(citations -> citations.forEach(citation ->
                        citation.webSearchResultLocation().ifPresent(location ->
                                addSource(sourcesByUrl, location.title().orElse(location.url()), location.url()))));
            });
            contentBlock.webFetchToolResult().ifPresent(fetchResult ->
                    fetchResult.content().webFetchBlock().ifPresent(fetchedPage ->
                            addSource(sourcesByUrl, fetchedPage.content().title().orElse(fetchedPage.url()), fetchedPage.url())));
            contentBlock.webSearchToolResult().ifPresent(searchResult ->
                    searchResult.content().resultBlocks().ifPresent(resultBlocks -> resultBlocks.forEach(resultBlock ->
                            addSource(searchResultsByUrl, resultBlock.title(), resultBlock.url()))));
        }
    }

    private void addSource(Map<String, ResearchSource> sourcesByUrl, String title, String url) {
        if (url == null || !(url.startsWith("https://") || url.startsWith("http://"))) {
            return; // 화면에서 링크로 보여 주므로 javascript: 같은 주소는 받지 않는다
        }
        sourcesByUrl.putIfAbsent(url, new ResearchSource(title == null || title.isBlank() ? url : title.strip(), url));
    }

    /** 2단계: 메모를 화면용 구조로 정리 */
    private CompanyResearchOutput summarize(CompanyResearchInput researchInput, ResearchMemo researchMemo, AiUsageMeter usageMeter,
                                            ResearchProgressListener progress) {
        StructuredMessageCreateParams<CompanyResearchOutput> summaryRequest = MessageCreateParams.builder()
                .model(modelName)
                .maxTokens(SUMMARY_MAX_TOKENS)
                .system(CompanyResearchPrompts.SUMMARY_SYSTEM_PROMPT)
                .outputConfig(CompanyResearchOutput.class)
                .addUserMessage(CompanyResearchPrompts.buildSummaryRequest(researchInput, researchMemo.text(), researchMemo.sources()))
                .build();
        // 정리도 스트리밍으로 받아 "몇 자까지 썼는지"를 알린다. 결과는 끝까지 모은 뒤 한 번에 구조화해 읽는다
        MessageAccumulator accumulator = MessageAccumulator.create();
        int[] writtenChars = {0};
        try (StreamResponse<RawMessageStreamEvent> eventStream = anthropicClient.messages().createStreaming(summaryRequest)) {
            eventStream.stream().forEach(event -> {
                accumulator.accumulate(event);
                event.contentBlockDelta().flatMap(blockDelta -> blockDelta.delta().text()).ifPresent(textDelta -> {
                    writtenChars[0] += textDelta.text().length();
                    progress.summaryProgress(writtenChars[0]);
                });
            });
        }
        StructuredMessage<CompanyResearchOutput> summaryResponse = accumulator.message(CompanyResearchOutput.class);
        ClaudeUsageRecorder.record(usageMeter, summaryResponse.usage());
        Optional<StopReason> stopReason = summaryResponse.stopReason();
        if (stopReason.isPresent() && StopReason.REFUSAL.equals(stopReason.get())) {
            throw new CompanyResearchFailedException("AI 가 이 요청을 처리하지 않았습니다. 입력 내용을 확인해 주세요.");
        }
        if (stopReason.isPresent() && StopReason.MAX_TOKENS.equals(stopReason.get())) {
            throw new CompanyResearchFailedException("정리 결과가 너무 길어 잘렸습니다. 공고·경험 입력을 줄여 다시 시도해 주세요.");
        }
        return summaryResponse.content().stream()
                .flatMap(contentBlock -> contentBlock.text().stream())
                .map(typedTextBlock -> typedTextBlock.text())
                .findFirst()
                .orElseThrow(() -> new CompanyResearchFailedException("AI 응답에 결과가 없습니다. 다시 시도해 주세요."));
    }

    private record ResearchMemo(String text, List<ResearchSource> sources) {
    }
}
