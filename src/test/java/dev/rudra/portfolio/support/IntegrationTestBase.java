package dev.rudra.portfolio.support;

import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cache.CacheManager;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContextImpl;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Objects;

/**
 * Shared Spring context (H2 in MySQL mode, real Flyway migrations) with a
 * per-test reset of mutable state, so tests stay order-independent.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public abstract class IntegrationTestBase {

    public static final String ADMIN = "test-admin";
    public static final String ADMIN_PASSWORD = "Correct-Horse-42";

    @Autowired
    protected MockMvc mvc;

    @Autowired
    protected JdbcTemplate jdbc;

    @Autowired
    private CacheManager cacheManager;

    @BeforeEach
    void resetState() {
        for (String sql : new String[]{
                "DELETE FROM project_images",
                "DELETE FROM projects",
                "DELETE FROM technical_skills",
                "DELETE FROM skill_categories",
                "DELETE FROM experiences",
                "DELETE FROM education",
                "DELETE FROM social_profiles",
                "DELETE FROM contact_messages",
                "DELETE FROM published_identity_history",
                "UPDATE portfolio_profile SET profile_image_id = NULL, phone = NULL",
                "UPDATE identity_content SET resume_headline = NULL, resume_summary = NULL",
                "DELETE FROM media_assets",
                "DELETE FROM design_configurations WHERE version_number > 1",
                "UPDATE design_configurations SET status = 'PUBLISHED'",
                "UPDATE site_settings SET active_identity = 'JAVA_BACKEND', previous_identity = NULL, "
                        + "selected_identity = NULL, contact_form_enabled = TRUE, resume_enabled = TRUE",
                "UPDATE admin_users SET failed_attempts = 0, locked_until = NULL"}) {
            jdbc.update(sql);
        }
        cacheManager.getCacheNames().forEach(name -> {
            var cache = cacheManager.getCache(name);
            if (cache != null) {
                cache.clear();
            }
        });
    }

    /** A session that is authenticated as the test administrator (for preview flows). */
    protected MockHttpSession adminSession() {
        var auth = new UsernamePasswordAuthenticationToken(ADMIN, null,
                AuthorityUtils.createAuthorityList("ROLE_ADMIN"));
        MockHttpSession session = new MockHttpSession();
        session.setAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY,
                new SecurityContextImpl(auth));
        return session;
    }

    protected String activeIdentity() {
        return jdbc.queryForObject("SELECT active_identity FROM site_settings", String.class);
    }

    protected long insertProject(String identity, String slug, String title, boolean published) {
        jdbc.update("INSERT INTO projects (identity_type, slug, title, summary, featured, display_order, published, "
                        + "created_at, updated_at, version) VALUES (?, ?, ?, ?, FALSE, 0, ?, NOW(), NOW(), 0)",
                identity, slug, title, "Summary of " + title, published);
        return queryLong("SELECT id FROM projects WHERE identity_type = ? AND slug = ?",
                identity, slug);
    }

    /** Runs a single-value numeric query; fails loudly instead of unboxing a null. */
    protected long queryLong(String sql, Object... args) {
        return Objects.requireNonNull(jdbc.queryForObject(sql, Long.class, args), sql);
    }
}
