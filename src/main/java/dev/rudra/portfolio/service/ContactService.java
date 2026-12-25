package dev.rudra.portfolio.service;

import dev.rudra.portfolio.config.PortfolioProperties;
import dev.rudra.portfolio.dto.publicform.ContactForm;
import dev.rudra.portfolio.entity.ContactMessage;
import dev.rudra.portfolio.entity.IdentityType;
import dev.rudra.portfolio.exception.NotFoundException;
import dev.rudra.portfolio.repository.ContactMessageRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.HexFormat;
import java.util.List;

/**
 * Public contact form handling with layered spam protection:
 * a hidden honeypot field, a signed timestamp token (rejects instant bot
 * submissions and replays of very old pages), and per-client rate limiting.
 * Client addresses are stored only as salted hashes.
 */
@Service
public class ContactService {

    private static final Logger log = LoggerFactory.getLogger(ContactService.class);

    public enum Outcome { ACCEPTED, SPAM_DISCARDED, RATE_LIMITED, EXPIRED, DISABLED }

    private final ContactMessageRepository repository;
    private final SiteSettingsService siteSettings;
    private final PortfolioProperties.Contact settings;
    private final Clock clock;
    private final SlidingWindowRateLimiter rateLimiter;
    private final byte[] secret = new byte[32];

    public ContactService(ContactMessageRepository repository, SiteSettingsService siteSettings,
                          PortfolioProperties properties, Clock clock) {
        this.repository = repository;
        this.siteSettings = siteSettings;
        this.settings = properties.contact();
        this.clock = clock;
        this.rateLimiter = new SlidingWindowRateLimiter(settings.maxMessagesPerHour(), Duration.ofHours(1), clock);
        new SecureRandom().nextBytes(secret);
    }

    /** Token embedded in the form: issue time plus an HMAC over it. */
    public String issueToken() {
        String issued = Long.toString(clock.instant().getEpochSecond());
        return issued + "." + sign(issued);
    }

    boolean isTokenAcceptable(String token) {
        if (token == null) {
            return false;
        }
        int dot = token.indexOf('.');
        if (dot <= 0) {
            return false;
        }
        String issued = token.substring(0, dot);
        String signature = token.substring(dot + 1);
        if (!MessageDigest.isEqual(sign(issued).getBytes(StandardCharsets.US_ASCII),
                signature.getBytes(StandardCharsets.US_ASCII))) {
            return false;
        }
        try {
            Instant issuedAt = Instant.ofEpochSecond(Long.parseLong(issued));
            Duration age = Duration.between(issuedAt, clock.instant());
            return age.getSeconds() >= settings.minSecondsBeforeSubmit()
                    && age.compareTo(Duration.ofMinutes(settings.maxTokenAgeMinutes())) <= 0;
        } catch (NumberFormatException ex) {
            return false;
        }
    }

    @Transactional
    public Outcome submit(ContactForm form, IdentityType identity, String clientAddress) {
        if (!siteSettings.get().isContactFormEnabled()) {
            return Outcome.DISABLED;
        }
        if (form.getWebsite() != null && !form.getWebsite().isBlank()) {
            log.info("Contact submission discarded by honeypot");
            return Outcome.SPAM_DISCARDED;
        }
        if (!isTokenAcceptable(form.getFormToken())) {
            return Outcome.EXPIRED;
        }
        String fingerprint = fingerprint(clientAddress);
        if (!rateLimiter.tryAcquire(fingerprint)) {
            return Outcome.RATE_LIMITED;
        }
        repository.save(new ContactMessage(form.getName().strip(), form.getEmail().strip(), form.getSubject().strip(),
                form.getMessage().strip(), identity, fingerprint));
        return Outcome.ACCEPTED;
    }

    @Transactional(readOnly = true)
    public Page<ContactMessage> page(int page, int size) {
        return repository.findAllByOrderByCreatedAtDesc(PageRequest.of(Math.max(page, 0), size));
    }

    @Transactional(readOnly = true)
    public List<ContactMessage> latest() {
        return repository.findTop5ByOrderByCreatedAtDesc();
    }

    @Transactional(readOnly = true)
    public long unreadCount() {
        return repository.countByReadFalse();
    }

    @Transactional
    public ContactMessage open(long id) {
        ContactMessage message = repository.findById(id).orElseThrow(() -> new NotFoundException("Message not found"));
        message.setRead(true);
        return message;
    }

    @Transactional
    public void delete(long id) {
        repository.delete(repository.findById(id).orElseThrow(() -> new NotFoundException("Message not found")));
    }

    private String fingerprint(String address) {
        return sign("addr:" + (address == null ? "unknown" : address));
    }

    private String sign(String value) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret, "HmacSHA256"));
            return HexFormat.of().formatHex(mac.doFinal(value.getBytes(StandardCharsets.UTF_8)));
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException(ex);
        }
    }
}
