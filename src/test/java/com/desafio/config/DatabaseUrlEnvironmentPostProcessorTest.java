package com.desafio.config;

import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringApplication;
import org.springframework.mock.env.MockEnvironment;

import static org.assertj.core.api.Assertions.assertThat;

class DatabaseUrlEnvironmentPostProcessorTest {

    private final DatabaseUrlEnvironmentPostProcessor processor = new DatabaseUrlEnvironmentPostProcessor();

    @Test
    void convertsRenderDatabaseUrlWithCredentialsToJdbcAndAddsSsl() {
        MockEnvironment env = new MockEnvironment();
        env.setProperty("spring.datasource.url", "${JDBC_DATABASE_URL:}");
        env.setProperty("DATABASE_URL", "postgresql://myuser:s3cr%40t@dpg-123.oregon-postgres.render.com:5432/mydb");

        processor.postProcessEnvironment(env, new SpringApplication());

        assertThat(env.getProperty("spring.datasource.url"))
                .isEqualTo("jdbc:postgresql://dpg-123.oregon-postgres.render.com:5432/mydb?sslmode=require");
        assertThat(env.getProperty("spring.datasource.username")).isEqualTo("myuser");
        assertThat(env.getProperty("spring.datasource.password")).isEqualTo("s3cr@t");
    }

    @Test
    void preservesExistingJdbcUrl() {
        MockEnvironment env = new MockEnvironment();
        env.setProperty("spring.datasource.url", "jdbc:h2:mem:testdb");
        env.setProperty("DATABASE_URL", "postgresql://user:pass@remote:5432/db");

        processor.postProcessEnvironment(env, new SpringApplication());

        assertThat(env.getProperty("spring.datasource.url")).isEqualTo("jdbc:h2:mem:testdb");
    }
}
