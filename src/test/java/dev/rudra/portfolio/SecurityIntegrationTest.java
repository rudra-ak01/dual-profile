package dev.rudra.portfolio;

import dev.rudra.portfolio.support.IntegrationTestBase;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.logout;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class SecurityIntegrationTest extends IntegrationTestBase {

    private static RequestPostProcessor from(String address) {
        return request -> {
            request.setRemoteAddr(address);
            return request;
        };
    }

    private org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder login(String user, String password,
                                                                                         String address) {
        return post("/admin/login").param("username", user).param("password", password).with(csrf()).with(from(address));
    }

    @Test
    void adminPagesRequireAuthentication() throws Exception {
        for (String path : new String[]{"/admin", "/admin/identity", "/admin/appearance/java", "/admin/messages"}) {
            mvc.perform(get(path)).andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrlPattern("**/admin/login"));
        }
    }

    @Test
    void unauthenticatedPublishIsDenied() throws Exception {
        mvc.perform(post("/admin/identity/publish").with(csrf()).param("identity", "CYBERSECURITY")
                        .param("confirm", "true"))
                .andExpect(status().is3xxRedirection());
        assertThat(activeIdentity()).isEqualTo("JAVA_BACKEND");
    }

    @Test
    void stateChangingRequestsWithoutCsrfTokenAreRejected() throws Exception {
        mvc.perform(post("/admin/identity/publish").session(adminSession()).param("identity", "CYBERSECURITY")
                        .param("confirm", "true"))
                .andExpect(status().isForbidden());
        assertThat(activeIdentity()).isEqualTo("JAVA_BACKEND");
        mvc.perform(post("/contact").param("name", "x")).andExpect(status().isForbidden());
    }

    @Test
    void publicApiIsReadOnly() throws Exception {
        mvc.perform(post("/api/public/portfolio").with(csrf())).andExpect(status().isUnauthorized());
        mvc.perform(delete("/api/public/portfolio/projects").with(csrf())).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/internal")).andExpect(status().isUnauthorized());
        // Even an administrator cannot write through the public API.
        mvc.perform(post("/api/public/portfolio").session(adminSession()).with(csrf())).andExpect(status().isForbidden());
    }

    @Test
    void provisionedAdministratorCanLogInAndOut() throws Exception {
        mvc.perform(login(ADMIN, ADMIN_PASSWORD, "10.1.0.1"))
                .andExpect(authenticated().withRoles("ADMIN"))
                .andExpect(redirectedUrl("/admin"));
        mvc.perform(logout("/admin/logout")).andExpect(unauthenticated());
        String hash = jdbc.queryForObject("SELECT password_hash FROM admin_users WHERE username = ?", String.class, ADMIN);
        assertThat(hash).startsWith("$2").doesNotContain(ADMIN_PASSWORD);
    }

    @Test
    void wrongPasswordFailsWithGenericMessage() throws Exception {
        mvc.perform(login(ADMIN, "not-the-password", "10.1.0.2"))
                .andExpect(unauthenticated())
                .andExpect(redirectedUrl("/admin/login?error"));
    }

    @Test
    void accountLocksAfterRepeatedFailures() throws Exception {
        for (int i = 0; i < 5; i++) {
            mvc.perform(login(ADMIN, "wrong-" + i, "10.1.0.3"))
                    .andExpect(unauthenticated());
        }
        assertThat(jdbc.queryForObject("SELECT locked_until FROM admin_users WHERE username = ?", Object.class, ADMIN))
                .isNotNull();
        // Even the correct password is refused while locked.
        mvc.perform(login(ADMIN, ADMIN_PASSWORD, "10.1.0.4"))
                .andExpect(unauthenticated());
    }

    @Test
    void repeatedFailuresFromOneAddressAreThrottled() throws Exception {
        for (int i = 0; i < 20; i++) {
            mvc.perform(login("nobody-" + i, "x", "10.1.0.5"));
        }
        mvc.perform(login(ADMIN, ADMIN_PASSWORD, "10.1.0.5"))
                .andExpect(unauthenticated())
                .andExpect(redirectedUrl("/admin/login?blocked"));
    }

    @Test
    void securityHeadersArePresent() throws Exception {
        mvc.perform(get("/"))
                .andExpect(header().string("Content-Security-Policy", containsString("script-src 'self'")))
                .andExpect(header().string("Content-Security-Policy", containsString("frame-ancestors 'none'")))
                .andExpect(header().string("X-Frame-Options", "DENY"))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(header().exists("Referrer-Policy"))
                .andExpect(header().exists("Permissions-Policy"));
    }

    @Test
    void loginPageIsNotIndexed() throws Exception {
        String robots = mvc.perform(get("/robots.txt")).andReturn().getResponse().getContentAsString();
        assertThat(robots).contains("Disallow: /admin");
    }
}
