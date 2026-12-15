package com.interviewcoach.global.config;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/** 무료 호스팅의 헬스체크·잠 깨우기용 가벼운 엔드포인트 (DB 를 건드리지 않는다) */
@RestController
public class HealthController {

    @GetMapping("/api/health")
    public Map<String, String> health() {
        return Map.of("status", "UP");
    }
}
