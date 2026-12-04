package com.campus.lostfound.config;

import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringApplication;
import org.springframework.core.env.MapPropertySource;
import org.springframework.mock.env.MockEnvironment;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DatabaseUrlEnvironmentPostProcessorTest {

    private final DatabaseUrlEnvironmentPostProcessor processor = new DatabaseUrlEnvironmentPostProcessor();

    @Test
    void postProcessEnvironment_convertsRenderPostgresUrlWithoutPort() {
        MockEnvironment env = new MockEnvironment()
                .withProperty("DATABASE_URL", "postgres://lostfound:secret123@dpg-xyz.oregon-postgres.render.com/lostfound");

        processor.postProcessEnvironment(env, new SpringApplication());

        assertThat(env.getProperty("spring.datasource.url"))
                .isEqualTo("jdbc:postgresql://dpg-xyz.oregon-postgres.render.com:5432/lostfound");
        assertThat(env.getProperty("spring.datasource.username")).isEqualTo("lostfound");
        assertThat(env.getProperty("spring.datasource.password")).isEqualTo("secret123");
        assertThat(env.getProperty("spring.datasource.driver-class-name")).isEqualTo("org.postgresql.Driver");
    }

    @Test
    void postProcessEnvironment_decodesCredentialsAndPreservesQuery() {
        MockEnvironment env = new MockEnvironment()
                .withProperty("DATABASE_URL", "postgresql://admin:p%40ss%21@db.example.com:5433/campus?sslmode=require");

        processor.postProcessEnvironment(env, new SpringApplication());

        assertThat(env.getProperty("spring.datasource.url"))
                .isEqualTo("jdbc:postgresql://db.example.com:5433/campus?sslmode=require");
        assertThat(env.getProperty("spring.datasource.username")).isEqualTo("admin");
        assertThat(env.getProperty("spring.datasource.password")).isEqualTo("p@ss!");
    }

    @Test
    void postProcessEnvironment_skipsWhenExplicitDbUrlIsSet() {
        MockEnvironment env = new MockEnvironment();
        env.getPropertySources().addFirst(new MapPropertySource("custom", Map.of(
                "DB_URL", "jdbc:h2:mem:custom",
                "DATABASE_URL", "postgres://user:pass@host/db"
        )));

        processor.postProcessEnvironment(env, new SpringApplication());

        assertThat(env.getProperty("spring.datasource.url")).isNull();
    }

    @Test
    void postProcessEnvironment_handlesUnencodedSpecialCharsInPassword() {
        MockEnvironment env = new MockEnvironment()
                .withProperty("DATABASE_URL", "postgresql://postgres.abc:MyP@ss#123!@aws-0-ap-south-1.pooler.supabase.com:5432/postgres");

        processor.postProcessEnvironment(env, new SpringApplication());

        assertThat(env.getProperty("spring.datasource.url"))
                .isEqualTo("jdbc:postgresql://aws-0-ap-south-1.pooler.supabase.com:5432/postgres");
        assertThat(env.getProperty("spring.datasource.username")).isEqualTo("postgres.abc");
        assertThat(env.getProperty("spring.datasource.password")).isEqualTo("MyP@ss#123!");
    }

    @Test
    void postProcessEnvironment_rejectsSupabasePasswordPlaceholder() {
        MockEnvironment env = new MockEnvironment()
                .withProperty("DATABASE_URL", "postgresql://postgres:[YOUR-DATABASE-PASSWORD]@db.xyz.supabase.co:5432/postgres");

        assertThatThrownBy(() -> processor.postProcessEnvironment(env, new SpringApplication()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("[YOUR-DATABASE-PASSWORD]");
    }
}
