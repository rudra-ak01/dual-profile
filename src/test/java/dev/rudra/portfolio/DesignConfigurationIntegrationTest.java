package dev.rudra.portfolio;

import dev.rudra.portfolio.support.IntegrationTestBase;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpSession;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class DesignConfigurationIntegrationTest extends IntegrationTestBase {

    private static MockHttpServletRequestBuilder withTokens(MockHttpServletRequestBuilder request, String theme) {
        return request.param("theme", theme).param("layoutWidth", "STANDARD")
                .param("motion", "SUBTLE").param("navIndicator", "UNDERLINE")
                .param("imageTreatment", "NATURAL").param("navSticky", "true").param("note", "Test draft");
    }

    @Test
    void draftIsPrivateUntilPublishedAndCanBeRolledBack() throws Exception {
        MockHttpSession session = adminSession();
        mvc.perform(withTokens(post("/admin/appearance/java").session(session).with(csrf()), "ENGINEERING"))
                .andExpect(status().is3xxRedirection());
        assertThat(jdbc.queryForObject("SELECT status FROM design_configurations WHERE identity_type = 'JAVA_BACKEND' "
                + "AND version_number = 2", String.class)).isEqualTo("DRAFT");

        // Visitors still see the published design.
        mvc.perform(get("/")).andExpect(content().string(containsString("data-theme=\"signature\"")));

        // The administrator can preview the draft.
        mvc.perform(post("/admin/appearance/java/preview").session(session).with(csrf()))
                .andExpect(status().is3xxRedirection());
        mvc.perform(get("/").session(session)).andExpect(content().string(containsString("data-theme=\"engineering\"")));

        mvc.perform(post("/admin/appearance/java/publish").session(session).with(csrf()))
                .andExpect(status().is3xxRedirection());
        mvc.perform(get("/")).andExpect(content().string(containsString("data-theme=\"engineering\"")));

        long v1 = queryLong("SELECT id FROM design_configurations WHERE identity_type = 'JAVA_BACKEND' "
                + "AND version_number = 1");
        mvc.perform(post("/admin/appearance/java/rollback/" + v1).session(session).with(csrf()))
                .andExpect(status().is3xxRedirection());
        mvc.perform(get("/")).andExpect(content().string(containsString("data-theme=\"signature\"")))
                .andExpect(content().string(not(containsString("data-theme=\"engineering\""))));
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM design_configurations WHERE identity_type = 'JAVA_BACKEND' "
                + "AND status = 'PUBLISHED'", Integer.class)).isEqualTo(1);
    }

    @Test
    void unknownTokenValuesAreRejected() throws Exception {
        mvc.perform(withTokens(post("/admin/appearance/java").session(adminSession()).with(csrf()),
                        "red;}body{display:none"))
                .andExpect(status().isOk()); // re-renders the form with a binding error
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM design_configurations WHERE status = 'DRAFT'",
                Integer.class)).isZero();
    }

    @Test
    void designsAreIndependentPerIdentity() throws Exception {
        MockHttpSession session = adminSession();
        mvc.perform(withTokens(post("/admin/appearance/java").session(session).with(csrf()), "VIOLET"))
                .andExpect(status().is3xxRedirection());
        mvc.perform(post("/admin/appearance/java/publish").session(session).with(csrf()));
        assertThat(jdbc.queryForObject("SELECT theme FROM design_configurations WHERE identity_type = 'CYBERSECURITY' "
                + "AND status = 'PUBLISHED'", String.class)).isEqualTo("SIGNATURE");
    }
}
