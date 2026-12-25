package dev.rudra.portfolio;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SmokeRenderTest {

    @Autowired
    MockMvc mvc;

    @Test
    void publicPagesRender() throws Exception {
        for (String p : new String[]{"/", "/about", "/experience", "/work", "/technical-profile", "/education", "/contact",
                "/robots.txt", "/sitemap.xml", "/api/public/portfolio"}) {
            mvc.perform(get(p)).andExpect(status().isOk());
        }
    }

    @Test
    @WithMockUser(roles = "ADMIN", username = "test-admin")
    void adminPagesRender() throws Exception {
        for (String p : new String[]{"/admin", "/admin/identity", "/admin/appearance/java", "/admin/appearance/cybersecurity",
                "/admin/content/profile", "/admin/content/java", "/admin/content/cybersecurity",
                "/admin/projects/java", "/admin/projects/java/new", "/admin/experience", "/admin/experience/new",
                "/admin/education", "/admin/education/new", "/admin/skills/java", "/admin/settings",
                "/admin/settings/social", "/admin/messages"}) {
            mvc.perform(get(p)).andDo(r -> { if (r.getResponse().getStatus() != 200) print().handle(r); })
                    .andExpect(status().isOk());
        }
    }
}
