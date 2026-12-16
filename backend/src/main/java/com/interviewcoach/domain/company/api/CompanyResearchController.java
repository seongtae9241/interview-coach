package com.interviewcoach.domain.company.api;

import com.interviewcoach.domain.company.application.CompanyResearchService;
import com.interviewcoach.domain.company.dto.CompanyResearchListItemResponse;
import com.interviewcoach.domain.company.dto.CompanyResearchResponse;
import com.interviewcoach.domain.company.dto.StartCompanyResearchRequest;
import com.interviewcoach.global.security.LoginMember;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 회사 분석 API.
 * POST /api/company-research          : 분석 요청 (바로 "조사 중" 상태로 응답, 202)
 * GET  /api/company-research          : 내 분석 목록 (최근 20건)
 * GET  /api/company-research/{id}     : 분석 결과 (조사 중이면 status=PENDING)
 */
@RestController
@RequestMapping("/api/company-research")
@RequiredArgsConstructor
public class CompanyResearchController {

    private final CompanyResearchService companyResearchService;

    @PostMapping
    @ResponseStatus(HttpStatus.ACCEPTED)
    public CompanyResearchResponse start(@AuthenticationPrincipal LoginMember loginMember,
                                         @Valid @RequestBody StartCompanyResearchRequest request) {
        return companyResearchService.startResearch(loginMember.memberId(), request);
    }

    @GetMapping
    public List<CompanyResearchListItemResponse> list(@AuthenticationPrincipal LoginMember loginMember) {
        return companyResearchService.listResearches(loginMember.memberId());
    }

    @GetMapping("/{researchId}")
    public CompanyResearchResponse detail(@AuthenticationPrincipal LoginMember loginMember, @PathVariable Long researchId) {
        return companyResearchService.findResearch(loginMember.memberId(), researchId);
    }
}
