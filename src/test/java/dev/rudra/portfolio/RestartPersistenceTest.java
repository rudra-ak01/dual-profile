package dev.rudra.portfolio;

import dev.rudra.portfolio.entity.IdentityType;
import dev.rudra.portfolio.service.IdentityPublicationService;
import dev.rudra.portfolio.service.SiteSettingsService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;

import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The published identity lives in the database, so it must survive a full
 * application restart. Two separate contexts share one file-based database.
 */
class RestartPersistenceTest {

    @TempDir
    Path dir;

    private ConfigurableApplicationContext start() {
        String url = "jdbc:h2:file:" + dir.resolve("db").toAbsolutePath().toString().replace('\\', '/')
                + ";MODE=MySQL;DATABASE_TO_LOWER=TRUE;CASE_INSENSITIVE_IDENTIFIERS=TRUE";
        return new SpringApplicationBuilder(PortfolioApplication.class)
                .web(WebApplicationType.NONE)
                .profiles("test")
                // Command-line arguments outrank application-test.yml (builder properties would not).
                .run("--spring.datasource.url=" + url,
                        "--portfolio.media.storage-dir=" + dir.resolve("media").toAbsolutePath());
    }

    @Test
    void publishedIdentitySurvivesRestart() {
        try (ConfigurableApplicationContext first = start()) {
            assertThat(first.getBean(SiteSettingsService.class).activeIdentity()).isEqualTo(IdentityType.JAVA_BACKEND);
            first.getBean(IdentityPublicationService.class).publish(IdentityType.CYBERSECURITY, true, "restart-test");
        }
        try (ConfigurableApplicationContext second = start()) {
            assertThat(second.getBean(SiteSettingsService.class).activeIdentity()).isEqualTo(IdentityType.CYBERSECURITY);
        }
    }
}
