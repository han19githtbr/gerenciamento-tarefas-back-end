package com.desafio.common.config;

import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringApplication;
import org.springframework.mock.env.MockEnvironment;

import static org.assertj.core.api.Assertions.assertThat;

class DatabaseUrlEnvironmentPostProcessorTest {

    @Test
    void normalizesPostgresqlDatabaseUrlWithCredentials() {
        MockEnvironment env = new MockEnvironment();
        env.setProperty("DATABASE_URL", "postgresql://user:pass%21@db.render.com:5432/desafio");

        new DatabaseUrlEnvironmentPostProcessor().postProcessEnvironment(env, new SpringApplication());

        assertThat(env.getProperty("spring.datasource.url"))
                .isEqualTo("jdbc:postgresql://db.render.com:5432/desafio?sslmode=require");
        assertThat(env.getProperty("spring.datasource.username")).isEqualTo("user");
        assertThat(env.getProperty("spring.datasource.password")).isEqualTo("pass!");
    }
}
