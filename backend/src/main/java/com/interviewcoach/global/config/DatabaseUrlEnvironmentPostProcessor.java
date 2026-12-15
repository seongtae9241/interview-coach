package com.interviewcoach.global.config;

import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.env.EnvironmentPostProcessor;
import org.springframework.core.Ordered;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.MapPropertySource;
import org.springframework.util.StringUtils;

/**
 * DB_URL 환경변수를 Spring 이 쓰는 JDBC 형식으로 맞춰 주는 전처리기.
 *
 * <p>Neon·Render·Heroku 같은 호스팅은 접속 정보를 {@code postgresql://아이디:비밀번호@호스트/DB?sslmode=require}
 * 한 줄로 준다. 이걸 손으로 jdbc URL·아이디·비밀번호로 나누다 실수하는 일이 잦아서,
 * 서버가 기동할 때 직접 나눠 {@code spring.datasource.url/username/password} 로 넣는다.
 *
 * <ul>
 *   <li>{@code jdbc:} 로 시작하면 그대로 둔다 (기존 방식).</li>
 *   <li>{@code postgres://} / {@code postgresql://} 이면 변환한다. 주소 안에 아이디·비밀번호가 있으면 그것을 쓴다.</li>
 *   <li>그 밖의 값이면 기동을 멈춘다. 이때 오류 메시지에 값 자체는 절대 넣지 않는다 (비밀번호가 로그에 남지 않도록).</li>
 * </ul>
 * 변환한 JDBC URL 에는 아이디·비밀번호를 넣지 않는다. 그래서 DB 연결 오류가 나서 URL 이 로그에 찍혀도 비밀번호는 드러나지 않는다.
 */
public class DatabaseUrlEnvironmentPostProcessor implements EnvironmentPostProcessor, Ordered {

    private static final String DATABASE_URL_VARIABLE = "DB_URL";
    private static final String PROPERTY_SOURCE_NAME = "normalizedDatabaseUrl";
    private static final String INVALID_FORMAT_MESSAGE =
            "DB_URL 형식이 올바르지 않습니다. Neon 에서 복사한 'postgresql://...' 한 줄을 그대로 한 번만 붙여 넣거나, "
                    + "'jdbc:postgresql://호스트/DB?sslmode=require' 형식으로 넣어 주세요. (보안을 위해 값은 출력하지 않습니다)";

    @Override
    public void postProcessEnvironment(ConfigurableEnvironment environment, SpringApplication application) {
        String rawDatabaseUrl = environment.getProperty(DATABASE_URL_VARIABLE);
        if (!StringUtils.hasText(rawDatabaseUrl)) {
            return; // 로컬(H2) 등 DB_URL 을 쓰지 않는 실행
        }
        Map<String, Object> normalizedProperties = toDataSourceProperties(rawDatabaseUrl);
        environment.getPropertySources().addFirst(new MapPropertySource(PROPERTY_SOURCE_NAME, normalizedProperties));
    }

    /**
     * DB_URL 값을 spring.datasource.* 속성으로 바꾼다. 단위 테스트를 위해 static 으로 둔다.
     */
    static Map<String, Object> toDataSourceProperties(String rawDatabaseUrl) {
        String trimmedUrl = rawDatabaseUrl.trim();
        Map<String, Object> dataSourceProperties = new HashMap<>();

        if (trimmedUrl.startsWith("jdbc:")) {
            // 아이디·비밀번호가 URL 안에 섞였거나(@) 여러 값이 뒤섞이면, 드라이버 오류 메시지에 값 전체가 찍히므로 미리 막는다
            if (!trimmedUrl.startsWith("jdbc:postgresql://") || countOccurrences(trimmedUrl, "://") != 1
                    || trimmedUrl.contains("@") || trimmedUrl.contains(" ")) {
                throw new IllegalStateException(INVALID_FORMAT_MESSAGE);
            }
            dataSourceProperties.put("spring.datasource.url", trimmedUrl);
            return dataSourceProperties;
        }

        boolean isPostgresUri = trimmedUrl.startsWith("postgresql://") || trimmedUrl.startsWith("postgres://");
        if (!isPostgresUri || countOccurrences(trimmedUrl, "://") != 1 || trimmedUrl.contains(" ")) {
            throw new IllegalStateException(INVALID_FORMAT_MESSAGE);
        }

        URI databaseUri = URI.create(trimmedUrl);
        if (!StringUtils.hasText(databaseUri.getHost()) || !StringUtils.hasText(databaseUri.getPath())
                || "/".equals(databaseUri.getPath())) {
            throw new IllegalStateException("DB_URL 에 호스트나 데이터베이스 이름이 없습니다. (보안을 위해 값은 출력하지 않습니다)");
        }

        String hostWithPort = databaseUri.getPort() > 0
                ? databaseUri.getHost() + ":" + databaseUri.getPort()
                : databaseUri.getHost();
        // channel_binding 같은 libpq 전용 옵션은 JDBC 드라이버가 모르므로 버리고, SSL 은 항상 켠다.
        String jdbcUrl = "jdbc:postgresql://" + hostWithPort + databaseUri.getPath() + "?sslmode=require";
        dataSourceProperties.put("spring.datasource.url", jdbcUrl);

        String userInfo = databaseUri.getRawUserInfo();
        if (StringUtils.hasText(userInfo)) {
            int separatorIndex = userInfo.indexOf(':');
            String username = separatorIndex >= 0 ? userInfo.substring(0, separatorIndex) : userInfo;
            dataSourceProperties.put("spring.datasource.username", decode(username));
            if (separatorIndex >= 0) {
                dataSourceProperties.put("spring.datasource.password", decode(userInfo.substring(separatorIndex + 1)));
            }
        }
        return dataSourceProperties;
    }

    private static String decode(String urlEncodedText) {
        return URLDecoder.decode(urlEncodedText, StandardCharsets.UTF_8);
    }

    private static int countOccurrences(String text, String token) {
        int count = 0;
        for (int index = text.indexOf(token); index >= 0; index = text.indexOf(token, index + token.length())) {
            count++;
        }
        return count;
    }

    /** application-prod.yml 등 설정 파일을 다 읽은 뒤에 실행되도록 가장 늦게 둔다. */
    @Override
    public int getOrder() {
        return Ordered.LOWEST_PRECEDENCE;
    }
}
