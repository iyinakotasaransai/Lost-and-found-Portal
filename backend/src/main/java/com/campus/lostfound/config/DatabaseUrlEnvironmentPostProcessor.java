package com.campus.lostfound.config;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.env.EnvironmentPostProcessor;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.MapPropertySource;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/**
 * Translates Render/Heroku-style DATABASE_URL (postgres:// or postgresql://) into Spring JDBC properties
 * when DB_URL is not explicitly configured.
 */
public class DatabaseUrlEnvironmentPostProcessor implements EnvironmentPostProcessor {

    private static final String PROPERTY_SOURCE_NAME = "databaseUrlDerivedProperties";

    @Override
    public void postProcessEnvironment(ConfigurableEnvironment environment, SpringApplication application) {
        String explicitDbUrl = environment.getProperty("DB_URL");
        if (explicitDbUrl != null && !explicitDbUrl.isBlank()) {
            return;
        }

        String databaseUrl = environment.getProperty("DATABASE_URL");
        if (databaseUrl == null || databaseUrl.isBlank()) {
            return;
        }

        String trimmed = databaseUrl.trim();
        String remainder;
        if (trimmed.startsWith("postgresql://")) {
            remainder = trimmed.substring("postgresql://".length());
        } else if (trimmed.startsWith("postgres://")) {
            remainder = trimmed.substring("postgres://".length());
        } else {
            return;
        }

        if (trimmed.contains("[YOUR-DATABASE-PASSWORD]")) {
            throw new IllegalStateException(
                    "DATABASE_URL still contains the placeholder '[YOUR-DATABASE-PASSWORD]'. "
                            + "Replace it in Render Environment Variables with your real database password "
                            + "(and on Supabase, use the IPv4 Session Pooler URL on port 5432)."
            );
        }

        int slashIdx = remainder.indexOf('/');
        if (slashIdx <= 0 || slashIdx == remainder.length() - 1) {
            return;
        }

        String authority = remainder.substring(0, slashIdx);
        String pathAndQuery = remainder.substring(slashIdx + 1);

        String userInfo = null;
        String hostPort = authority;
        int atIdx = authority.lastIndexOf('@');
        if (atIdx >= 0) {
            userInfo = authority.substring(0, atIdx);
            hostPort = authority.substring(atIdx + 1);
        }

        String host = hostPort;
        int port = 5432;
        int colonIdx = hostPort.lastIndexOf(':');
        if (colonIdx > 0) {
            host = hostPort.substring(0, colonIdx);
            port = Integer.parseInt(hostPort.substring(colonIdx + 1));
        }

        if (host.isBlank() || pathAndQuery.isBlank()) {
            return;
        }

        StringBuilder jdbcUrl = new StringBuilder("jdbc:postgresql://")
                .append(host)
                .append(':')
                .append(port)
                .append('/')
                .append(pathAndQuery);

        Map<String, Object> derived = new HashMap<>();
        derived.put("spring.datasource.url", jdbcUrl.toString());
        derived.put("spring.datasource.driver-class-name", "org.postgresql.Driver");

        if (userInfo != null && !userInfo.isBlank()) {
            String[] parts = userInfo.split(":", 2);
            derived.put("spring.datasource.username", decodeIfEncoded(parts[0]));
            if (parts.length > 1) {
                derived.put("spring.datasource.password", decodeIfEncoded(parts[1]));
            }
        }

        environment.getPropertySources().addFirst(new MapPropertySource(PROPERTY_SOURCE_NAME, derived));
    }

    private String decodeIfEncoded(String value) {
        try {
            return URLDecoder.decode(value, StandardCharsets.UTF_8);
        } catch (IllegalArgumentException ex) {
            return value;
        }
    }
}
