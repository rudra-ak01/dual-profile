package dev.rudra.portfolio;

import dev.rudra.portfolio.entity.IdentityType;
import dev.rudra.portfolio.service.IdentityPublicationService;
import dev.rudra.portfolio.support.IntegrationTestBase;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ContentAndApiIntegrationTest extends IntegrationTestBase {

    @Autowired
    IdentityPublicationService publication;

    @Test
    void projectsAreScopedToTheirIdentityAndOnlyPublishedOnesAreVisible() throws Exception {
        insertProject("JAVA_BACKEND", "order-service", "Order Service", true);
        insertProject("JAVA_BACKEND", "draft-thing", "Unfinished Draft", false);
        insertProject("CYBERSECURITY", "threat-model", "Threat Model Review", true);

        mvc.perform(get("/work")).andExpect(content().string(containsString("Order Service")))
                .andExpect(content().string(not(containsString("Unfinished Draft"))))
                .andExpect(content().string(not(containsString("Threat Model Review"))));
        mvc.perform(get("/work/order-service")).andExpect(status().isOk());
        mvc.perform(get("/work/draft-thing")).andExpect(status().isNotFound());
        mvc.perform(get("/work/threat-model")).andExpect(status().isNotFound());
        mvc.perform(get("/api/public/portfolio/projects")).andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].slug").value("order-service"));

        publication.publish(IdentityType.CYBERSECURITY, true, ADMIN);
        mvc.perform(get("/work")).andExpect(content().string(containsString("Threat Model Review")))
                .andExpect(content().string(not(containsString("Order Service"))));
        mvc.perform(get("/work/order-service")).andExpect(status().isNotFound());
        mvc.perform(get("/sitemap.xml")).andExpect(content().string(containsString("/work/threat-model")))
                .andExpect(content().string(not(containsString("order-service"))));
    }

    @Test
    void editingOneIdentityLeavesTheOtherUntouched() throws Exception {
        String cyberBefore = jdbc.queryForObject("SELECT hero_introduction FROM identity_content "
                + "WHERE identity_type = 'CYBERSECURITY'", String.class);
        long version = queryLong("SELECT version FROM identity_content WHERE identity_type = 'JAVA_BACKEND'");
        mvc.perform(post("/admin/content/java/text").session(adminSession()).with(csrf())
                        .param("heroIntroduction", "A new Java introduction written by the administrator.")
                        .param("version", Long.toString(version)))
                .andExpect(status().is3xxRedirection());

        assertThat(jdbc.queryForObject("SELECT hero_introduction FROM identity_content WHERE identity_type = "
                + "'JAVA_BACKEND'", String.class)).isEqualTo("A new Java introduction written by the administrator.");
        assertThat(jdbc.queryForObject("SELECT hero_introduction FROM identity_content WHERE identity_type = "
                + "'CYBERSECURITY'", String.class)).isEqualTo(cyberBefore);
        mvc.perform(get("/")).andExpect(content().string(containsString("A new Java introduction")));
    }

    @Test
    void staleEditsAreRejected() throws Exception {
        mvc.perform(post("/admin/content/java/text").session(adminSession()).with(csrf())
                        .param("heroIntroduction", "Overwrite attempt").param("version", "-5"))
                .andExpect(status().is3xxRedirection());
        assertThat(jdbc.queryForObject("SELECT hero_introduction FROM identity_content WHERE identity_type = "
                + "'JAVA_BACKEND'", String.class)).isNotEqualTo("Overwrite attempt");
    }

    @Test
    void publicApiExposesNoSensitiveFields() throws Exception {
        jdbc.update("INSERT INTO contact_messages (sender_name, sender_email, subject, message, identity_type, "
                + "client_fingerprint, is_read, created_at) VALUES ('Visitor', 'visitor@private.test', 'Hi', 'Body', "
                + "'JAVA_BACKEND', 'abc', FALSE, NOW())");
        for (String path : new String[]{"", "/about", "/skills", "/projects", "/experience", "/education", "/contact",
                "/profiles"}) {
            String json = mvc.perform(get("/api/public/portfolio" + path)).andExpect(status().isOk())
                    .andReturn().getResponse().getContentAsString();
            assertThat(json.toLowerCase())
                    .doesNotContain("password").doesNotContain("hash").doesNotContain(ADMIN)
                    .doesNotContain("visitor@private.test").doesNotContain("fingerprint")
                    .doesNotContain("cybersecurity").doesNotContain("\"version\"").doesNotContain("jdbc");
        }
        mvc.perform(get("/api/public/portfolio")).andExpect(jsonPath("$.name").value("Rudra Prasad Acharya"));
    }

    @Test
    void emptySectionsShowEmptyStatesInsteadOfInventedContent() throws Exception {
        String html = mvc.perform(get("/experience")).andReturn().getResponse().getContentAsString();
        assertThat(html).doesNotContain("Lorem").doesNotContain("Acme");
        mvc.perform(get("/api/public/portfolio/experience")).andExpect(jsonPath("$.length()").value(0));
        mvc.perform(get("/api/public/portfolio/projects")).andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void seoMetadataIsRendered() throws Exception {
        String html = mvc.perform(get("/about")).andReturn().getResponse().getContentAsString();
        assertThat(html).contains("<link rel=\"canonical\" href=\"https://portfolio.test/about\"")
                .contains("property=\"og:title\"").contains("name=\"twitter:card\"")
                .contains("application/ld+json").contains("<meta name=\"description\"");
    }
}
