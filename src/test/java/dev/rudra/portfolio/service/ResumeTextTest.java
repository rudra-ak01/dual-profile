package dev.rudra.portfolio.service;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ResumeTextTest {

    @Test
    void keepsTextTheStandardPdfFontCanShow() {
        assertThat(ResumeText.line("Java – Spring Boot • 40% “faster”")).isEqualTo("Java – Spring Boot • 40% “faster”");
        assertThat(ResumeText.line("Café résumé naïve")).isEqualTo("Café résumé naïve");
    }

    @Test
    void replacesOrDropsWhatItCannot() {
        assertThat(ResumeText.line("Request → response")).isEqualTo("Request -> response");
        assertThat(ResumeText.line("Shipped 🚀 on time")).isEqualTo("Shipped on time");
        assertThat(ResumeText.line("Łódź")).isEqualTo("Lódz");   // ó is in the font, ź is not
        assertThat(ResumeText.line("a​b  c\n d")).isEqualTo("ab c d");
    }

    @Test
    void blankBecomesNull() {
        assertThat(ResumeText.line("  ​ ")).isNull();
        assertThat(ResumeText.line(null)).isNull();
    }

    @Test
    void urlsArePrintedShortAndReadable() {
        assertThat(ResumeService.displayUrl("https://www.linkedin.com/in/example/")).isEqualTo("linkedin.com/in/example");
        assertThat(ResumeService.displayUrl("http://github.com/example")).isEqualTo("github.com/example");
    }

    @Test
    void nearDuplicateBulletsAreRecognised() {
        assertThat(ResumeService.sameIdea(
                "Promotes secure software development practices across Java, MERN and Python teams throughout the "
                        + "development lifecycle.",
                "Promote secure software development practices throughout the development lifecycle.")).isTrue();
        assertThat(ResumeService.sameIdea("Coordinate software development activities with cross-functional teams.",
                "Support technical documentation and project delivery.")).isFalse();
    }

    @Test
    void localAddressesAreNeverPrintedAsThePortfolioLink() {
        assertThat(ResumeService.isPublicAddress("https://rudra.dev")).isTrue();
        assertThat(ResumeService.isPublicAddress("http://localhost:8080")).isFalse();
        assertThat(ResumeService.isPublicAddress("http://192.168.1.20")).isFalse();
        assertThat(ResumeService.isPublicAddress("http://127.0.0.1:8080")).isFalse();
        assertThat(ResumeService.isPublicAddress("not a url")).isFalse();
    }

    @Test
    void linesBreakOnlyAtSpacesSoHyphenatedKeywordsStayWhole() {
        var breaker = new ResumeService.SpaceOnlyBreaker();
        breaker.setText("role-based access");
        assertThat(breaker.next()).isEqualTo("role-based ".length());
        assertThat(breaker.next()).isEqualTo("role-based access".length());
        assertThat(breaker.next()).isEqualTo(java.text.BreakIterator.DONE);
    }
}
