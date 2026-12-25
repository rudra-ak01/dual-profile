package dev.rudra.portfolio;

import dev.rudra.portfolio.service.ContactService;
import dev.rudra.portfolio.support.IntegrationTestBase;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mock.web.MockMultipartFile;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class MediaAndContactIntegrationTest extends IntegrationTestBase {

    @Autowired
    ContactService contact;

    static byte[] png(int w, int h) throws IOException {
        BufferedImage image = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(image, "png", out);
        return out.toByteArray();
    }

    private String storedNameForProject(long projectId) {
        return jdbc.queryForObject("SELECT m.stored_filename FROM project_images i JOIN media_assets m "
                + "ON m.id = i.media_asset_id WHERE i.project_id = ?", String.class, projectId);
    }

    @Test
    void uploadedImagesAreServedOnlyWhenTheirProjectIsPublished() throws Exception {
        long id = insertProject("JAVA_BACKEND", "media-test", "Media Test", false);
        mvc.perform(multipart("/admin/projects/java/" + id + "/images")
                        .file(new MockMultipartFile("file", "diagram.png", "image/png", png(40, 30)))
                        .param("altText", "Architecture diagram").session(adminSession()).with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attributeExists("successMessage"));

        String name = storedNameForProject(id);
        assertThat(name).matches("[0-9a-f]{32}\\.png");
        mvc.perform(get("/media/" + name)).andExpect(status().isNotFound());
        mvc.perform(get("/media/" + name).session(adminSession())).andExpect(status().isOk());

        jdbc.update("UPDATE projects SET published = TRUE WHERE id = ?", id);
        mvc.perform(get("/media/" + name)).andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "image/png"))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"));
    }

    @Test
    void replacingAnImageSwapsTheStoredFile() throws Exception {
        long id = insertProject("JAVA_BACKEND", "replace-test", "Replace Test", true);
        mvc.perform(multipart("/admin/projects/java/" + id + "/images")
                .file(new MockMultipartFile("file", "a.png", "image/png", png(10, 10)))
                .param("altText", "First").session(adminSession()).with(csrf()));
        String first = storedNameForProject(id);
        long imageId = queryLong("SELECT id FROM project_images WHERE project_id = ?", id);

        mvc.perform(multipart("/admin/projects/java/" + id + "/images/" + imageId + "/replace")
                        .file(new MockMultipartFile("file", "b.png", "image/png", png(20, 20)))
                        .session(adminSession()).with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attributeExists("successMessage"));
        String second = storedNameForProject(id);
        assertThat(second).isNotEqualTo(first);
        mvc.perform(get("/media/" + first)).andExpect(status().isNotFound());
        mvc.perform(get("/media/" + second)).andExpect(status().isOk());
    }

    @Test
    void invalidUploadsAreRejected() throws Exception {
        long id = insertProject("JAVA_BACKEND", "bad-upload", "Bad Upload", true);
        MockMultipartFile[] bad = {
                new MockMultipartFile("file", "shell.png", "image/png", "<?php echo 1; ?>".getBytes()),
                new MockMultipartFile("file", "image.svg", "image/svg+xml", "<svg onload=alert(1)>".getBytes()),
                new MockMultipartFile("file", "photo.jpg", "image/jpeg", png(5, 5)),
                new MockMultipartFile("file", "x.php.png", "image/png", png(5, 5)),
                new MockMultipartFile("file", "empty.png", "image/png", new byte[0])};
        for (MockMultipartFile file : bad) {
            mvc.perform(multipart("/admin/projects/java/" + id + "/images").file(file).param("altText", "x")
                            .session(adminSession()).with(csrf()))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(flash().attributeExists("errorMessage"));
        }
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM media_assets", Integer.class)).isZero();
    }

    @Test
    void mediaNamesCannotTraverseTheFileSystem() throws Exception {
        mvc.perform(get("/media/..%2F..%2Fapplication.yml")).andExpect(status().is4xxClientError());
        mvc.perform(get("/media/0123456789abcdef0123456789abcdef.png")).andExpect(status().isNotFound());
    }

    @Test
    void contactFormStoresValidMessages() throws Exception {
        mvc.perform(post("/contact").with(csrf()).param("name", "A Visitor").param("email", "visitor@example.org")
                        .param("subject", "Hello").param("message", "I would like to talk about a role.")
                        .param("formToken", contact.issueToken()))
                .andExpect(status().is3xxRedirection());
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM contact_messages", Integer.class)).isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT client_fingerprint FROM contact_messages", String.class))
                .doesNotContain("127.0.0.1");
    }

    @Test
    void honeypotSubmissionsAreSilentlyDiscarded() throws Exception {
        mvc.perform(post("/contact").with(csrf()).param("name", "Bot").param("email", "bot@example.org")
                        .param("subject", "Buy").param("message", "Spam spam spam spam.")
                        .param("website", "https://spam.example").param("formToken", contact.issueToken()))
                .andExpect(status().is3xxRedirection());
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM contact_messages", Integer.class)).isZero();
    }

    @Test
    void forgedFormTokensAreRejected() throws Exception {
        mvc.perform(post("/contact").with(csrf()).param("name", "A Visitor").param("email", "visitor@example.org")
                        .param("subject", "Hello").param("message", "Forged token message here.")
                        .param("formToken", "1.deadbeef"))
                .andExpect(status().isUnprocessableEntity());
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM contact_messages", Integer.class)).isZero();
    }

    @Test
    void administratorCanReadAndDeleteMessages() throws Exception {
        jdbc.update("INSERT INTO contact_messages (sender_name, sender_email, subject, message, identity_type, "
                + "client_fingerprint, is_read, created_at) VALUES ('V', 'v@example.org', 'Subj', 'Body', "
                + "'JAVA_BACKEND', 'abc', FALSE, NOW())");
        long id = queryLong("SELECT id FROM contact_messages");
        mvc.perform(get("/admin/messages/" + id).session(adminSession())).andExpect(status().isOk());
        assertThat(jdbc.queryForObject("SELECT is_read FROM contact_messages", Boolean.class)).isTrue();
        mvc.perform(post("/admin/messages/" + id + "/delete").session(adminSession()).with(csrf()))
                .andExpect(status().is3xxRedirection());
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM contact_messages", Integer.class)).isZero();
    }
}
