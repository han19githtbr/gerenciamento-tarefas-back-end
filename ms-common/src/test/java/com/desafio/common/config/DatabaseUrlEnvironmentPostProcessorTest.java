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

    @Test
    void prefersRenderDatabaseUrlAndCredentialsOverLocalDefaults() {
        MockEnvironment env = new MockEnvironment()
                .withProperty("spring.datasource.url", "jdbc:postgresql://localhost:5432/db_tarefas")
                .withProperty("spring.datasource.username", "postgres")
                .withProperty("spring.datasource.password", "postgres")
                .withProperty("DATABASE_URL", "postgres://render-user:render-pass@db.render.com:5432/db_tarefas");

        new DatabaseUrlEnvironmentPostProcessor().postProcessEnvironment(env, new SpringApplication());

        assertThat(env.getProperty("spring.datasource.url"))
                .isEqualTo("jdbc:postgresql://db.render.com:5432/db_tarefas?sslmode=require");
        assertThat(env.getProperty("spring.datasource.username")).isEqualTo("render-user");
        assertThat(env.getProperty("spring.datasource.password")).isEqualTo("render-pass");
    }

    @Test
    void preservesExplicitDatabaseCredentials() {
        MockEnvironment env = new MockEnvironment()
                .withProperty("spring.datasource.url", "jdbc:postgresql://localhost:5432/db_tarefas")
                .withProperty("spring.datasource.username", "custom-user")
                .withProperty("spring.datasource.password", "custom-pass")
                .withProperty("DB_USER", "custom-user")
                .withProperty("DB_PASSWORD", "custom-pass")
                .withProperty("DATABASE_URL", "postgres://render-user:render-pass@db.render.com:5432/db_tarefas");

        new DatabaseUrlEnvironmentPostProcessor().postProcessEnvironment(env, new SpringApplication());

        assertThat(env.getProperty("spring.datasource.username")).isEqualTo("custom-user");
        assertThat(env.getProperty("spring.datasource.password")).isEqualTo("custom-pass");
    }
}
