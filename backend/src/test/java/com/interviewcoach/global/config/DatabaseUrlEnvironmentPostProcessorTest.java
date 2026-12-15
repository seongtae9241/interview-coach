package com.interviewcoach.global.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Map;

import org.junit.jupiter.api.Test;

class DatabaseUrlEnvironmentPostProcessorTest {

    @Test
    void Neon_접속_문자열을_JDBC_URL과_아이디_비밀번호로_나눈다() {
        Map<String, Object> properties = DatabaseUrlEnvironmentPostProcessor.toDataSourceProperties(
                "postgresql://neondb_owner:p%40ss@ep-sample-123.ap-southeast-1.aws.neon.tech/neondb?sslmode=require&channel_binding=require");

        assertThat(properties)
                .containsEntry("spring.datasource.url",
                        "jdbc:postgresql://ep-sample-123.ap-southeast-1.aws.neon.tech/neondb?sslmode=require")
                .containsEntry("spring.datasource.username", "neondb_owner")
                .containsEntry("spring.datasource.password", "p@ss");
        // JDBC URL 에는 비밀번호가 들어가지 않는다
        assertThat((String) properties.get("spring.datasource.url")).doesNotContain("p%40ss").doesNotContain("neondb_owner");
    }

    @Test
    void jdbc_형식은_그대로_둔다() {
        Map<String, Object> properties = DatabaseUrlEnvironmentPostProcessor.toDataSourceProperties(
                "  jdbc:postgresql://localhost:5432/coach  ");

        assertThat(properties).containsOnlyKeys("spring.datasource.url")
                .containsEntry("spring.datasource.url", "jdbc:postgresql://localhost:5432/coach");
    }

    @Test
    void 여러_번_붙여넣어_뒤섞인_값은_값을_노출하지_않고_거절한다() {
        String garbledValue = "jdbc:ep-host/neondb?jdbc:postgresql://postgresql://user:secret-password@ep-host/neondb";
        assertThatThrownBy(() -> DatabaseUrlEnvironmentPostProcessor.toDataSourceProperties(garbledValue))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageNotContaining("secret-password");
        assertThatThrownBy(() -> DatabaseUrlEnvironmentPostProcessor.toDataSourceProperties(
                "postgresql://user:secret-password@ep-host/neondb?x=postgresql://again"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageNotContaining("secret-password");
    }
}
