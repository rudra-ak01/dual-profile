package dev.rudra.portfolio.service;

import dev.rudra.portfolio.config.PortfolioProperties;
import dev.rudra.portfolio.dto.publicform.ContactForm;
import dev.rudra.portfolio.entity.IdentityType;
import dev.rudra.portfolio.entity.SiteSettings;
import dev.rudra.portfolio.repository.ContactMessageRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ContactServiceTest {

    /** A clock the test can move forward. */
    static final class MutableClock extends Clock {
        Instant now = Instant.parse("2026-01-01T10:00:00Z");
        @Override public java.time.ZoneId getZone() { return ZoneOffset.UTC; }
        @Override public Clock withZone(java.time.ZoneId zone) { return this; }
        @Override public Instant instant() { return now; }
        void advance(Duration d) { now = now.plus(d); }
    }

    ContactMessageRepository repository = mock(ContactMessageRepository.class);
    SiteSettingsService siteSettings = mock(SiteSettingsService.class);
    MutableClock clock = new MutableClock();
    ContactService service;
    SiteSettings settings = new SiteSettings();

    @BeforeEach
    void setUp() {
        PortfolioProperties props = new PortfolioProperties(new PortfolioProperties.Site(""),
                new PortfolioProperties.Media("./x", 1024, 100), new PortfolioProperties.Contact(3, 120, 2),
                new PortfolioProperties.Security(5, 15, 20), new PortfolioProperties.AdminBootstrap("", ""));
        when(siteSettings.get()).thenReturn(settings);
        service = new ContactService(repository, siteSettings, props, clock);
    }

    private ContactForm form(String token) {
        ContactForm f = new ContactForm();
        f.setName("Visitor");
        f.setEmail("v@example.org");
        f.setSubject("Hi");
        f.setMessage("Hello there");
        f.setFormToken(token);
        return f;
    }

    @Test
    void tokensAreRejectedWhenTooFastTooOldOrForged() {
        String token = service.issueToken();
        assertThat(service.isTokenAcceptable(token)).isFalse(); // submitted instantly
        clock.advance(Duration.ofSeconds(5));
        assertThat(service.isTokenAcceptable(token)).isTrue();
        String forgedToken = token.substring(0, token.length() - 1) + (token.endsWith("0") ? "1" : "0");
        assertThat(service.isTokenAcceptable(forgedToken)).isFalse();
        assertThat(service.isTokenAcceptable("garbage")).isFalse();
        assertThat(service.isTokenAcceptable(null)).isFalse();
        clock.advance(Duration.ofMinutes(121));
        assertThat(service.isTokenAcceptable(token)).isFalse();
    }

    @Test
    void honeypotAndRateLimitAreEnforced() {
        String token = service.issueToken();
        clock.advance(Duration.ofSeconds(10));
        ContactForm spam = form(token);
        spam.setWebsite("https://spam.example");
        assertThat(service.submit(spam, IdentityType.JAVA_BACKEND, "1.2.3.4")).isEqualTo(ContactService.Outcome.SPAM_DISCARDED);
        verify(repository, never()).save(any());

        assertThat(service.submit(form(token), IdentityType.JAVA_BACKEND, "1.2.3.4")).isEqualTo(ContactService.Outcome.ACCEPTED);
        assertThat(service.submit(form(token), IdentityType.JAVA_BACKEND, "1.2.3.4")).isEqualTo(ContactService.Outcome.ACCEPTED);
        assertThat(service.submit(form(token), IdentityType.JAVA_BACKEND, "1.2.3.4")).isEqualTo(ContactService.Outcome.RATE_LIMITED);
        assertThat(service.submit(form(token), IdentityType.JAVA_BACKEND, "5.6.7.8")).isEqualTo(ContactService.Outcome.ACCEPTED);
        verify(repository, times(3)).save(any());
    }

    @Test
    void disabledFormAcceptsNothing() {
        settings.setContactFormEnabled(false);
        clock.advance(Duration.ofSeconds(10));
        assertThat(service.submit(form(service.issueToken()), IdentityType.CYBERSECURITY, "1.1.1.1"))
                .isEqualTo(ContactService.Outcome.DISABLED);
    }
}
