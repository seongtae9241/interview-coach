package com.interviewcoach.domain.company;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.interviewcoach.domain.company.infrastructure.CompanyResearchClient;
import com.interviewcoach.domain.company.infrastructure.CompanyResearchFailedException;
import com.interviewcoach.domain.company.infrastructure.CompanyResearchOutput;
import com.interviewcoach.domain.company.infrastructure.CompanyResearchOutput.CategoryRecommendation;
import com.interviewcoach.domain.company.infrastructure.ResearchSource;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 회사 분석 흐름 검증. 실제 Claude 대신 정해진 결과를 돌려주는 가짜 클라이언트를 끼운다
 * (테스트가 돈·네트워크를 쓰지 않고, 결과 가공·권한·상태 전이만 확인).
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("local")
class CompanyResearchIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @TestConfiguration
    static class FakeResearchClientConfig {
        @Bean
        CompanyResearchClient fakeCompanyResearchClient() {
            return new CompanyResearchClient() {
                @Override
                public CompanyResearchResult research(com.interviewcoach.domain.company.infrastructure.CompanyResearchInput researchInput,
                                                      com.interviewcoach.domain.aiusage.domain.AiUsageMeter usageMeter,
                                                      com.interviewcoach.domain.company.infrastructure.ResearchProgressListener progressListener) {
                    progressListener.researchStarted();
                    progressListener.searching(researchInput.companyName() + " 채용");
                    if (researchInput.companyName().equals("실패회사")) {
                        throw new CompanyResearchFailedException("회사 정보를 찾지 못했습니다.");
                    }
                    CompanyResearchOutput output = new CompanyResearchOutput(researchInput.companyName(), "스마트오피스 플랫폼 회사",
                            List.of(new CompanyResearchOutput.Fact("설립", "2011년")), List.of(), List.of(), List.of(), List.of(), List.of(),
                            List.of("Java", "Spring Boot"), List.of(), "공개 후기 없음",
                            List.of(new CategoryRecommendation("DATABASE", 3, "SQL 개선", List.of("인덱스")),
                                    new CategoryRecommendation("VUE", 1, "목록에 없는 코드", List.of()),
                                    new CategoryRecommendation("spring", 1, "REST API", List.of("트랜잭션")),
                                    new CategoryRecommendation("SPRING", 2, "중복", List.of())),
                            List.of(), List.of(), List.of(), List.of(), List.of());
                    return new CompanyResearchResult(output, List.of(new ResearchSource("회사 홈페이지", "https://example.com")));
                }

                @Override
                public String modelName() {
                    return "fake-model";
                }
            };
        }
    }

    private Cookie signUp(String loginId) throws Exception {
        return mockMvc.perform(post("/api/auth/signup").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"loginId\":\"" + loginId + "\",\"password\":\"password123!\",\"nickname\":\"회사\",\"agreePrivacy\":true}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getCookie("IC_SESSION");
    }

    private JsonNode startResearch(Cookie loginCookie, String companyName) throws Exception {
        String body = mockMvc.perform(post("/api/company-research").with(csrf()).cookie(loginCookie).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"companyName\":\"" + companyName + "\",\"positionName\":\"백엔드\"}"))
                .andExpect(status().isAccepted())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(body);
    }

    /** 백그라운드 조사가 끝날 때까지 화면처럼 다시 조회한다 */
    private JsonNode waitUntilFinished(Cookie loginCookie, long researchId) throws Exception {
        for (int attempt = 0; attempt < 50; attempt++) {
            String body = mockMvc.perform(get("/api/company-research/" + researchId).cookie(loginCookie))
                    .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
            JsonNode research = objectMapper.readTree(body);
            if (!research.get("status").asText().equals("PENDING")) {
                return research;
            }
            Thread.sleep(100);
        }
        throw new AssertionError("분석이 끝나지 않았습니다");
    }

    @Test
    @DisplayName("분석을 요청하면 조사 중으로 접수되고, 끝나면 질문 은행 분야와 맞춘 추천 분야·출처를 돌려준다")
    void researchCompletesWithValidatedCategories() throws Exception {
        Cookie loginCookie = signUp("company_user1");

        JsonNode accepted = startResearch(loginCookie, "에이텐시스템");
        assertThat(accepted.get("status").asText()).isEqualTo("PENDING");

        JsonNode finished = waitUntilFinished(loginCookie, accepted.get("researchId").asLong());
        assertThat(finished.get("status").asText()).isEqualTo("DONE");
        assertThat(finished.get("result").get("oneLineSummary").asText()).isEqualTo("스마트오피스 플랫폼 회사");
        // 목록에 없는 코드(VUE)와 중복(SPRING)은 빠지고, 우선순위 순으로 정렬된다
        assertThat(finished.get("recommendedCategories").findValuesAsText("category")).containsExactly("SPRING", "DATABASE");
        assertThat(finished.get("recommendedCategories").get(0).get("questionCount").asLong()).isPositive();
        assertThat(finished.get("sources").get(0).get("url").asText()).isEqualTo("https://example.com");

        String listBody = mockMvc.perform(get("/api/company-research").cookie(loginCookie))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertThat(objectMapper.readTree(listBody).findValuesAsText("companyName")).contains("에이텐시스템");
    }

    @Test
    @DisplayName("조사가 실패하면 FAILED 와 사용자에게 보여 줄 이유가 남는다")
    void failedResearchKeepsReason() throws Exception {
        Cookie loginCookie = signUp("company_user2");

        JsonNode accepted = startResearch(loginCookie, "실패회사");
        JsonNode finished = waitUntilFinished(loginCookie, accepted.get("researchId").asLong());

        assertThat(finished.get("status").asText()).isEqualTo("FAILED");
        assertThat(finished.get("failureReason").asText()).isEqualTo("회사 정보를 찾지 못했습니다.");
    }

    @Test
    @DisplayName("다른 사람의 분석 결과는 볼 수 없다 (404)")
    void cannotReadOthersResearch() throws Exception {
        Cookie ownerCookie = signUp("company_owner");
        Cookie otherCookie = signUp("company_other");
        JsonNode accepted = startResearch(ownerCookie, "남의회사");
        waitUntilFinished(ownerCookie, accepted.get("researchId").asLong());

        mockMvc.perform(get("/api/company-research/" + accepted.get("researchId").asLong()).cookie(otherCookie))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("회사 이름 없이 요청하면 400")
    void companyNameIsRequired() throws Exception {
        Cookie loginCookie = signUp("company_user3");
        mockMvc.perform(post("/api/company-research").with(csrf()).cookie(loginCookie).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"companyName\":\" \"}"))
                .andExpect(status().isBadRequest());
    }
}
