package dev.rudra.portfolio.security;

import dev.rudra.portfolio.config.PortfolioProperties;
import dev.rudra.portfolio.repository.AdminUserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Brute-force protection on two axes: per account (persisted lockout after
 * repeated failures) and per client address (in-memory sliding window), so an
 * attacker can neither hammer one account nor spray many usernames.
 */
@Service
public class LoginAttemptService {

    private static final Logger log = LoggerFactory.getLogger(LoginAttemptService.class);
    private static final int MAX_TRACKED_ADDRESSES = 10_000;

    private final AdminUserRepository adminUsers;
    private final PortfolioProperties.Security settings;
    private final Clock clock;
    private final Map<String, Window> failuresByAddress = new ConcurrentHashMap<>();

    public LoginAttemptService(AdminUserRepository adminUsers, PortfolioProperties properties, Clock clock) {
        this.adminUsers = adminUsers;
        this.settings = properties.security();
        this.clock = clock;
    }

    private record Window(int count, Instant startedAt) {
    }

    private Duration lockDuration() {
        return Duration.ofMinutes(settings.lockMinutes());
    }

    public boolean isAddressBlocked(String address) {
        Window window = failuresByAddress.get(address);
        if (window == null) {
            return false;
        }
        if (window.startedAt().plus(lockDuration()).isBefore(clock.instant())) {
            failuresByAddress.remove(address);
            return false;
        }
        return window.count() >= settings.maxFailedLoginsPerIp();
    }

    public void recordAddressFailure(String address) {
        if (failuresByAddress.size() > MAX_TRACKED_ADDRESSES) {
            Instant cutoff = clock.instant().minus(lockDuration());
            failuresByAddress.entrySet().removeIf(e -> e.getValue().startedAt().isBefore(cutoff));
        }
        Instant now = clock.instant();
        failuresByAddress.compute(address, (key, current) -> {
            if (current == null || current.startedAt().plus(lockDuration()).isBefore(now)) {
                return new Window(1, now);
            }
            return new Window(current.count() + 1, current.startedAt());
        });
    }

    @Transactional
    public void recordAccountFailure(String username) {
        adminUsers.findByUsername(username).ifPresent(admin -> {
            int attempts = admin.getFailedAttempts() + 1;
            if (attempts >= settings.maxFailedLogins()) {
                admin.setLockedUntil(clock.instant().plus(lockDuration()));
                admin.setFailedAttempts(0);
                log.warn("Administrator account temporarily locked after {} failed sign-in attempts", attempts);
            } else {
                admin.setFailedAttempts(attempts);
            }
        });
    }

    @Transactional
    public void recordSuccess(String username, String address) {
        failuresByAddress.remove(address);
        adminUsers.findByUsername(username).ifPresent(admin -> {
            admin.setFailedAttempts(0);
            admin.setLockedUntil(null);
            admin.setLastLoginAt(clock.instant());
        });
    }
}
