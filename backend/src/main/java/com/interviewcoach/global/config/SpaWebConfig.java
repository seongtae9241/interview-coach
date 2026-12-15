package com.interviewcoach.global.config;

import org.springframework.boot.autoconfigure.web.WebProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.Resource;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.web.servlet.resource.PathResourceResolver;

import java.io.IOException;

/**
 * React(SPA) 정적 파일 서빙.
 *
 * <p>/assets/app.js 처럼 실제 파일이 있으면 그 파일을 주고, /report 처럼 React 라우터가 처리하는 주소(파일 없음)는
 * index.html 을 돌려줘서 새로고침해도 화면이 뜨게 한다. /api/** 는 컨트롤러가 먼저 처리하며,
 * 없는 API 주소에는 index.html 대신 404 가 나가도록 제외한다.
 */
@Configuration
public class SpaWebConfig implements WebMvcConfigurer {

    private final String[] staticLocations;

    public SpaWebConfig(WebProperties webProperties) {
        this.staticLocations = webProperties.getResources().getStaticLocations();
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/**")
                .addResourceLocations(staticLocations)
                .resourceChain(true)
                .addResolver(new PathResourceResolver() {
                    @Override
                    protected Resource getResource(String resourcePath, Resource location) throws IOException {
                        Resource requestedFile = location.createRelative(resourcePath);
                        if (requestedFile.exists() && requestedFile.isReadable()) {
                            return requestedFile;
                        }
                        boolean isApiPath = resourcePath.startsWith("api/");
                        boolean looksLikeFile = resourcePath.substring(resourcePath.lastIndexOf('/') + 1).contains(".");
                        if (isApiPath || looksLikeFile) {
                            return null; // 없는 API·파일은 404
                        }
                        Resource indexPage = location.createRelative("index.html");
                        return indexPage.exists() ? indexPage : null;
                    }
                });
    }
}
