package dev.rudra.portfolio;

import dev.rudra.portfolio.entity.IdentityType;
import dev.rudra.portfolio.service.ResumeAudit;
import dev.rudra.portfolio.support.IntegrationTestBase;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.MvcResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ResumeIntegrationTest extends IntegrationTestBase {

    @Autowired
    ResumeAudit audit;

    @Test
    void publicResumeIsAnAtsReadablePdfOfThePublishedIdentity() throws Exception {
        seedJavaContent();

        MvcResult result = mvc.perform(get("/resume.pdf"))
                .andExpect(status().isOk())
                .andExpect(content().contentType("application/pdf"))
                .andExpect(header().string("Content-Disposition", containsString("attachment")))
                .andExpect(header().string("Content-Disposition", containsString("-Resume.pdf")))
                .andExpect(header().string("X-Robots-Tag", containsString("noindex")))
                .andReturn();
        byte[] pdf = result.getResponse().getContentAsByteArray();

        try (PDDocument doc = Loader.loadPDF(pdf)) {
            String text = new PDFTextStripper().getText(doc);
            String name = jdbc.queryForObject("SELECT full_name FROM portfolio_profile", String.class);
            assertThat(text).contains(name)
                    .contains("Backend Developer")
                    .contains("+91 98765 43210")
                    .contains("PROFESSIONAL SUMMARY", "TECHNICAL SKILLS", "PROJECTS")
                    // the arrow is not in the standard font, so it is written as plain text
                    .contains("Languages: Java, SQL")
                    .contains("Reduced checkout latency by 40% -> 120 ms")
                    .contains("Order Service")
                    .doesNotContain("Kubernetes");               // "Currently learning" is left out
            assertThat(doc.getDocumentInformation().getTitle()).contains("Resume");
            assertThat(doc.getDocumentInformation().getAuthor()).isEqualTo(name);
            assertThat(doc.getNumberOfPages()).isEqualTo(1);
        }

        mvc.perform(get("/")).andExpect(content().string(containsString("href=\"/resume.pdf\"")));
    }

    @Test
    void phoneNumberAppearsOnlyInTheResumeNeverOnTheWebsite() throws Exception {
        seedJavaContent();
        for (String path : new String[]{"/", "/about", "/contact", "/api/public/portfolio"}) {
            mvc.perform(get(path)).andExpect(content().string(not(containsString("98765 43210"))));
        }
    }

    @Test
    void downloadCanBeTurnedOffButAdminsCanStillReviewBothIdentities() throws Exception {
        jdbc.update("UPDATE site_settings SET resume_enabled = FALSE");
        mvc.perform(get("/resume.pdf")).andExpect(status().isNotFound());
        mvc.perform(get("/")).andExpect(content().string(not(containsString("/resume.pdf"))));

        mvc.perform(get("/admin/resume/cybersecurity.pdf")).andExpect(status().is3xxRedirection());
        mvc.perform(get("/admin/resume/cybersecurity.pdf").session(adminSession()))
                .andExpect(status().isOk())
                .andExpect(content().contentType("application/pdf"))
                .andExpect(header().string("Cache-Control", "no-store"));
        mvc.perform(get("/admin/resume").session(adminSession()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Red flag")))
                .andExpect(content().string(containsString("No phone number")));
    }

    @Test
    void auditFlagsHobbyHeadlinesAndPassesCompleteContent() {
        seedJavaContent();
        var java = audit.review(IdentityType.JAVA_BACKEND);
        assertThat(java.redFlags()).as(java.findings().toString()).isZero();

        jdbc.update("UPDATE identity_content SET resume_headline = 'Cybersecurity Enthusiast' "
                + "WHERE identity_type = 'CYBERSECURITY'");
        var cyber = audit.review(IdentityType.CYBERSECURITY);
        assertThat(cyber.findings()).anySatisfy(f -> {
            assertThat(f.redFlag()).isTrue();
            assertThat(f.message()).contains("Cybersecurity Enthusiast");
        });
    }

    @Test
    void resultsReplaceDutiesAndDatesAreReadInOrder() throws Exception {
        seedJavaContent();
        jdbc.update("INSERT INTO experiences (organization, position_title, location, employment_type, start_date, "
                + "end_date, is_current, summary, responsibilities, accomplishments, show_in_java, show_in_security, "
                + "display_order, published, created_at, updated_at, version) VALUES ('Example Labs', "
                + "'Backend Developer Intern', 'Remote', 'Internship', '2025-01-01', '2025-06-30', FALSE, 'Built APIs.', "
                + "'Assisted the team with daily tasks', ?, TRUE, FALSE, 0, TRUE, NOW(), NOW(), 0)",
                "Built 12 REST endpoints for the billing module\nWrote 80 JUnit tests, raising coverage to 85%\n"
                        + "Cut report generation from 9 s to 1.5 s");

        byte[] pdf = mvc.perform(get("/resume.pdf")).andReturn().getResponse().getContentAsByteArray();
        try (PDDocument doc = Loader.loadPDF(pdf)) {
            String text = new PDFTextStripper().getText(doc);
            String name = jdbc.queryForObject("SELECT full_name FROM portfolio_profile", String.class);
            assertThat(text.strip()).startsWith(name);                        // nothing stored ahead of the header
            assertThat(text).contains("Built 12 REST endpoints", "Cut report generation")
                    .doesNotContain("Assisted the team");                     // enough results: duties left out
            int role = text.indexOf("Backend Developer Intern");
            int period = text.indexOf("Jan 2025");
            assertThat(role).isNotNegative();
            assertThat(period).isGreaterThan(role).isLessThan(text.indexOf("Built 12 REST endpoints"));
        }
    }

    private void seedJavaContent() {
        jdbc.update("UPDATE portfolio_profile SET phone = '+91 98765 43210', public_email = 'hello@portfolio.test', "
                + "location = 'Bhubaneswar, India'");
        jdbc.update("UPDATE identity_content SET resume_headline = 'Backend Developer (Java, Spring Boot)', "
                + "resume_summary = 'Backend developer building secure, well-tested REST services with Java 25, "
                + "Spring Boot and MySQL. Designed a portfolio platform with role-based administration, Flyway "
                + "migrations and 66 automated tests, deployed on AWS with zero-downtime rollbacks.' "
                + "WHERE identity_type = 'JAVA_BACKEND'");
        jdbc.update("INSERT INTO social_profiles (platform, label, url, display_order, visible, created_at, updated_at, version) "
                + "VALUES ('LINKEDIN', 'LinkedIn', 'https://www.linkedin.com/in/example', 0, TRUE, NOW(), NOW(), 0), "
                + "('GITHUB', 'GitHub', 'https://github.com/example', 1, TRUE, NOW(), NOW(), 0)");
        jdbc.update("INSERT INTO skill_categories (identity_type, name, display_order, created_at, updated_at, version) "
                + "VALUES ('JAVA_BACKEND', 'Languages', 0, NOW(), NOW(), 0), "
                + "('JAVA_BACKEND', 'Frameworks', 1, NOW(), NOW(), 0), ('JAVA_BACKEND', 'Tools', 2, NOW(), NOW(), 0)");
        long languages = queryLong("SELECT id FROM skill_categories WHERE name = 'Languages'");
        long frameworks = queryLong("SELECT id FROM skill_categories WHERE name = 'Frameworks'");
        long tools = queryLong("SELECT id FROM skill_categories WHERE name = 'Tools'");
        insertSkill(languages, "Java", "PRACTICAL", 0);
        insertSkill(languages, "SQL", "ACADEMIC", 1);
        insertSkill(frameworks, "Spring Boot", "PRACTICAL", 0);
        insertSkill(frameworks, "Hibernate", "PRACTICAL", 1);
        insertSkill(tools, "Git", "PRACTICAL", 0);
        insertSkill(tools, "Maven", "PRACTICAL", 1);
        insertSkill(tools, "Kubernetes", "LEARNING", 2);
        long project = insertProject("JAVA_BACKEND", "order-service", "Order Service", true);
        jdbc.update("UPDATE projects SET summary = ?, technologies = 'Java, Spring Boot, MySQL' WHERE id = ?",
                "Reduced checkout latency by 40% → 120 ms with caching and query tuning.", project);
        jdbc.update("INSERT INTO education (qualification, institution, start_year, end_year, show_in_java, "
                + "show_in_security, published, display_order, created_at, updated_at, version) VALUES "
                + "('Bachelor of Technology', 'Example Institute of Technology', 2021, 2025, TRUE, TRUE, TRUE, 0, "
                + "NOW(), NOW(), 0)");
    }

    private void insertSkill(long category, String name, String evidence, int order) {
        jdbc.update("INSERT INTO technical_skills (category_id, name, evidence_level, display_order, created_at, "
                + "updated_at, version) VALUES (?, ?, ?, ?, NOW(), NOW(), 0)", category, name, evidence, order);
    }
}
