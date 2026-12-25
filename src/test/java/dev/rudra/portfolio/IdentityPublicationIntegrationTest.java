package dev.rudra.portfolio;

import dev.rudra.portfolio.entity.IdentityType;
import dev.rudra.portfolio.exception.BusinessRuleException;
import dev.rudra.portfolio.service.IdentityPublicationService;
import dev.rudra.portfolio.support.IntegrationTestBase;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mock.web.MockHttpSession;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class IdentityPublicationIntegrationTest extends IntegrationTestBase {

    @Autowired
    IdentityPublicationService publication;

    @Test
    void javaBackendIsTheDefaultPublishedIdentity() throws Exception {
        assertThat(activeIdentity()).isEqualTo("JAVA_BACKEND");
        mvc.perform(get("/")).andExpect(status().isOk())
                .andExpect(content().string(containsString("class=\"java-site\"")))
                .andExpect(content().string(not(containsString("sec-site"))));
    }

    @Test
    void homeTerminalHasItsOwnMountHookSeparateFromTheBodyThemeToken() throws Exception {
        String html = mvc.perform(get("/")).andReturn().getResponse().getContentAsString();
        // The body carries data-terminal="<theme>"; the widget must mount on its own element.
        assertThat(html.split("data-terminal-root", -1)).hasSize(2);
        assertThat(html).contains("data-prompt-user=\"rudra\"").contains("rudra@backend:~$");
    }

    @Test
    void publishingCybersecurityChangesThePublicSiteAndRecordsHistory() throws Exception {
        mvc.perform(post("/admin/identity/publish").session(adminSession()).with(csrf())
                        .param("identity", "CYBERSECURITY").param("confirm", "true"))
                .andExpect(status().is3xxRedirection());

        assertThat(activeIdentity()).isEqualTo("CYBERSECURITY");
        mvc.perform(get("/")).andExpect(content().string(containsString("class=\"sec-site\"")));
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM published_identity_history WHERE "
                + "previous_identity = 'JAVA_BACKEND' AND new_identity = 'CYBERSECURITY' AND published_by = ?",
                Integer.class, ADMIN)).isEqualTo(1);
    }

    @Test
    void publishingJavaBackAfterCybersecurityWorks() {
        publication.publish(IdentityType.CYBERSECURITY, true, ADMIN);
        publication.publish(IdentityType.JAVA_BACKEND, true, ADMIN);
        assertThat(activeIdentity()).isEqualTo("JAVA_BACKEND");
    }

    @Test
    void publicationRequiresExplicitConfirmation() throws Exception {
        mvc.perform(post("/admin/identity/publish").session(adminSession()).with(csrf())
                        .param("identity", "CYBERSECURITY"))
                .andExpect(status().is3xxRedirection());
        assertThat(activeIdentity()).isEqualTo("JAVA_BACKEND");
        assertThatThrownBy(() -> publication.publish(IdentityType.CYBERSECURITY, false, ADMIN))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void exactlyOneIdentityIsActiveAtAnyTime() {
        publication.publish(IdentityType.CYBERSECURITY, true, ADMIN);
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM site_settings", Integer.class)).isEqualTo(1);
        assertThatThrownBy(() -> jdbc.update("INSERT INTO site_settings (id, active_identity, config_version, "
                + "contact_form_enabled, updated_at, version) VALUES (2, 'JAVA_BACKEND', 1, TRUE, NOW(), 0)"))
                .isInstanceOf(Exception.class);
    }

    @Test
    void selectingDoesNotPublish() {
        publication.select(IdentityType.CYBERSECURITY, ADMIN);
        assertThat(activeIdentity()).isEqualTo("JAVA_BACKEND");
        assertThat(jdbc.queryForObject("SELECT selected_identity FROM site_settings", String.class))
                .isEqualTo("CYBERSECURITY");
    }

    @Test
    void previewIsVisibleOnlyToTheAdministratorAndPublishesNothing() throws Exception {
        MockHttpSession session = adminSession();
        mvc.perform(post("/admin/identity/preview").session(session).with(csrf()).param("identity", "CYBERSECURITY"))
                .andExpect(status().is3xxRedirection());

        mvc.perform(get("/").session(session))
                .andExpect(content().string(containsString("class=\"sec-site\"")))
                .andExpect(content().string(containsString("Admin preview")))
                .andExpect(header().string("X-Robots-Tag", containsString("noindex")))
                .andExpect(header().string("Cache-Control", containsString("no-store")));

        mvc.perform(get("/")).andExpect(content().string(containsString("class=\"java-site\"")))
                .andExpect(content().string(not(containsString("Admin preview"))));
        assertThat(activeIdentity()).isEqualTo("JAVA_BACKEND");

        mvc.perform(post("/admin/identity/preview/cancel").session(session).with(csrf()))
                .andExpect(status().is3xxRedirection());
        mvc.perform(get("/").session(session)).andExpect(content().string(containsString("class=\"java-site\"")));
    }

    @Test
    void restorePreviousRollsBackTheLastSwitch() throws Exception {
        publication.publish(IdentityType.CYBERSECURITY, true, ADMIN);
        mvc.perform(post("/admin/identity/restore-previous").session(adminSession()).with(csrf())
                        .param("confirm", "true"))
                .andExpect(status().is3xxRedirection());
        assertThat(activeIdentity()).isEqualTo("JAVA_BACKEND");
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM published_identity_history WHERE action = 'RESTORE'",
                Integer.class)).isEqualTo(1);
    }

    @Test
    void restoreFromHistoryRepublishesThatEntry() {
        var entry = publication.publish(IdentityType.CYBERSECURITY, true, ADMIN);
        publication.publish(IdentityType.JAVA_BACKEND, true, ADMIN);
        publication.restoreFromHistory(entry.getId(), ADMIN);
        assertThat(activeIdentity()).isEqualTo("CYBERSECURITY");
    }

    @Test
    void publishingTheAlreadyActiveIdentityIsRejected() {
        assertThatThrownBy(() -> publication.publish(IdentityType.JAVA_BACKEND, true, ADMIN))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void publicPagesNeverExposeAnIdentitySwitch() throws Exception {
        for (IdentityType identity : IdentityType.values()) {
            if (!identity.name().equals(activeIdentity())) {
                publication.publish(identity, true, ADMIN);
            }
            for (String path : new String[]{"/", "/about", "/experience", "/work", "/technical-profile", "/education",
                    "/contact"}) {
                String html = mvc.perform(get(path)).andExpect(status().isOk())
                        .andReturn().getResponse().getContentAsString();
                assertThat(html).doesNotContain("/admin").doesNotContain("identity=")
                        .doesNotContain("Admin preview").contains("name=\"viewport\"")
                        .contains("class=\"skip-link\"");
                String other = identity == IdentityType.JAVA_BACKEND ? "sec-site" : "java-site";
                assertThat(html).doesNotContain(other);
            }
        }
    }
}
