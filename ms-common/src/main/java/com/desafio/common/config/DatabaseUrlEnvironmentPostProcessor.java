package com.desafio.common.config;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.env.EnvironmentPostProcessor;
import org.springframework.core.Ordered;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.MapPropertySource;

import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/**
 * Normalizes Render/Heroku PostgreSQL URLs (DATABASE_URL or JDBC_DATABASE_URL)
 * into a valid JDBC URL before HikariCP initializes.
 */
public class DatabaseUrlEnvironmentPostProcessor implements EnvironmentPostProcessor, Ordered {

    private static final String PROPERTY_SOURCE_NAME = "normalizedDatabaseUrl";

    @Override
    public void postProcessEnvironment(ConfigurableEnvironment environment, SpringApplication application) {
        String configuredUrl = environment.getProperty("spring.datasource.url");
        String externalDatabaseUrl = firstNonBlank(
                environment.getProperty("JDBC_DATABASE_URL"),
                environment.getProperty("DATABASE_URL"));
        if (isConcreteJdbcUrl(configuredUrl)
                && !(isLocalJdbcUrl(configuredUrl) && externalDatabaseUrl != null)) {
            return;
        }

        String rawUrl = firstNonBlank(
                externalDatabaseUrl,
                configuredUrl);

        if (rawUrl == null || rawUrl.isBlank() || isUnresolvedPlaceholder(rawUrl)) {
            return;
        }

        Map<String, Object> overrides = buildDatasourceProperties(rawUrl.trim(), environment);
        if (!overrides.isEmpty()) {
            environment.getPropertySources().addFirst(new MapPropertySource(PROPERTY_SOURCE_NAME, overrides));
        }
    }

    private Map<String, Object> buildDatasourceProperties(String rawUrl, ConfigurableEnvironment environment) {
        Map<String, Object> props = new HashMap<>();

        if (rawUrl.startsWith("jdbc:")) {
            props.put("spring.datasource.url", rawUrl);
            return props;
        }

        if (!rawUrl.startsWith("postgres://") && !rawUrl.startsWith("postgresql://")) {
            return props;
        }

        URI uri = URI.create(rawUrl);
        String host = uri.getHost();
        if (host == null || host.isBlank()) {
            return props;
        }

        int port = uri.getPort();
        String path = uri.getRawPath() != null ? uri.getRawPath() : "";
        String query = uri.getRawQuery();

        StringBuilder jdbcUrl = new StringBuilder("jdbc:postgresql://").append(host);
        if (port > 0) {
            jdbcUrl.append(":").append(port);
        }
        jdbcUrl.append(path);

        boolean isLocal = "localhost".equalsIgnoreCase(host) || "127.0.0.1".equals(host);
        if (query != null && !query.isBlank()) {
            jdbcUrl.append("?").append(query);
            if (!isLocal && !query.contains("sslmode=")) {
                jdbcUrl.append("&sslmode=require");
            }
        } else if (!isLocal) {
            jdbcUrl.append("?sslmode=require");
        }

        props.put("spring.datasource.url", jdbcUrl.toString());

        String userInfo = uri.getRawUserInfo();
        if (userInfo != null && !userInfo.isBlank()) {
            int colonIdx = userInfo.indexOf(':');
            String username = colonIdx >= 0 ? userInfo.substring(0, colonIdx) : userInfo;
            String password = colonIdx >= 0 ? userInfo.substring(colonIdx + 1) : "";

            if (isMissing(environment.getProperty("DB_USER"))
                    && isMissing(environment.getProperty("SPRING_DATASOURCE_USERNAME"))) {
                props.put("spring.datasource.username", URLDecoder.decode(username, StandardCharsets.UTF_8));
            }
            if (colonIdx >= 0
                    && isMissing(environment.getProperty("DB_PASSWORD"))
                    && isMissing(environment.getProperty("SPRING_DATASOURCE_PASSWORD"))) {
                props.put("spring.datasource.password", URLDecoder.decode(password, StandardCharsets.UTF_8));
            }
        }

        return props;
    }

    private boolean isConcreteJdbcUrl(String url) {
        return url != null && url.startsWith("jdbc:") && !isUnresolvedPlaceholder(url);
    }

    private boolean isLocalJdbcUrl(String url) {
        String prefix = "jdbc:postgresql://";
        if (url == null || !url.startsWith(prefix)) {
            return false;
        }

        String authority = url.substring(prefix.length()).split("[/:?]", 2)[0];
        return "localhost".equalsIgnoreCase(authority) || "127.0.0.1".equals(authority);
    }

    private boolean isUnresolvedPlaceholder(String value) {
        return value.contains("${") && value.contains("}");
    }

    private boolean isMissing(String value) {
        return value == null || value.isBlank() || isUnresolvedPlaceholder(value);
    }

    private String firstNonBlank(String... candidates) {
        for (String candidate : candidates) {
            if (candidate != null && !candidate.isBlank() && !isUnresolvedPlaceholder(candidate)) {
                return candidate;
            }
        }
        return null;
    }

    @Override
    public int getOrder() {
        return Ordered.LOWEST_PRECEDENCE;
    }
}
