package dev.rudra.portfolio.validation;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

class ValidationUtilitiesTest {

    @ParameterizedTest
    @ValueSource(strings = {"https://github.com/rudra", "http://example.org/path?q=1", "https://sub.example.co.uk"})
    void acceptsHttpUrls(String url) {
        assertThat(HttpUrlValidator.isSafeHttpUrl(url, false)).isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = {"javascript:alert(1)", "data:text/html,x", "ftp://example.org", "//example.org",
            "https://", "https://exa mple.org", "https://user:pw@example.org", "JaVaScRiPt:alert(1)"})
    void rejectsUnsafeUrls(String url) {
        assertThat(HttpUrlValidator.isSafeHttpUrl(url, false)).isFalse();
    }

    @Test
    void httpsOnlyRejectsPlainHttp() {
        assertThat(HttpUrlValidator.isSafeHttpUrl("http://example.org", true)).isFalse();
        assertThat(HttpUrlValidator.isSafeHttpUrl("https://example.org", true)).isTrue();
    }

    @Test
    void passwordPolicy() {
        assertThat(PasswordPolicy.check("short1!")).isPresent();
        assertThat(PasswordPolicy.check("onlylettersbutlong")).isPresent();
        assertThat(PasswordPolicy.check("x".repeat(73) + "1")).isPresent();
        assertThat(PasswordPolicy.check("Correct-Horse-42")).isEmpty();
    }

    @Test
    void textBlocks() {
        assertThat(TextBlocks.paragraphs("First para\nstill first\n\n\nSecond")).hasSize(2);
        assertThat(TextBlocks.lines(" a \n\n b\r\nc ")).containsExactly("a", "b", "c");
        assertThat(TextBlocks.paragraphs(null)).isEmpty();
        assertThat(TextBlocks.truncate("abcdefghij", 5)).hasSizeLessThanOrEqualTo(5);
    }
}
