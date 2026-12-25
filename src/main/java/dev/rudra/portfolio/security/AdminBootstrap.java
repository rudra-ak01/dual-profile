package dev.rudra.portfolio.security;

import dev.rudra.portfolio.config.PortfolioProperties;
import dev.rudra.portfolio.entity.AdminUser;
import dev.rudra.portfolio.entity.Role;
import dev.rudra.portfolio.repository.AdminUserRepository;
import dev.rudra.portfolio.repository.RoleRepository;
import dev.rudra.portfolio.validation.PasswordPolicy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/**
 * Secure first-administrator provisioning. When no administrator exists and
 * both PORTFOLIO_ADMIN_USERNAME and PORTFOLIO_ADMIN_PASSWORD are set, a single
 * administrator is created with a BCrypt hash. Existing accounts are never
 * modified, no default credentials exist, and the password is never logged.
 * Remove the variables after the first start.
 */
@Component
public class AdminBootstrap implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminBootstrap.class);

    private final AdminUserRepository adminUsers;
    private final RoleRepository roles;
    private final PasswordEncoder passwordEncoder;
    private final PortfolioProperties.AdminBootstrap settings;

    public AdminBootstrap(AdminUserRepository adminUsers, RoleRepository roles, PasswordEncoder passwordEncoder,
                          PortfolioProperties properties) {
        this.adminUsers = adminUsers;
        this.roles = roles;
        this.passwordEncoder = passwordEncoder;
        this.settings = properties.adminBootstrap();
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        boolean configured = !settings.username().isBlank() && !settings.password().isBlank();
        if (adminUsers.count() > 0) {
            if (configured) {
                log.info("Administrator already provisioned; PORTFOLIO_ADMIN_* variables are ignored and can be removed.");
            }
            return;
        }
        if (!configured) {
            log.warn("No administrator account exists. Set PORTFOLIO_ADMIN_USERNAME and PORTFOLIO_ADMIN_PASSWORD "
                    + "and restart once to provision it.");
            return;
        }
        String username = settings.username().trim();
        if (!username.matches("[A-Za-z0-9._-]{3,60}")) {
            log.error("PORTFOLIO_ADMIN_USERNAME must be 3-60 characters of letters, digits, '.', '_' or '-'.");
            return;
        }
        Optional<String> problem = PasswordPolicy.check(settings.password());
        if (problem.isPresent()) {
            log.error("PORTFOLIO_ADMIN_PASSWORD rejected: {}", problem.get());
            return;
        }
        Role adminRole = roles.findByName(Role.ADMIN)
                .orElseGet(() -> roles.save(new Role(Role.ADMIN)));
        AdminUser admin = new AdminUser(username, passwordEncoder.encode(settings.password()));
        admin.getRoles().add(adminRole);
        adminUsers.save(admin);
        log.info("Provisioned administrator account '{}'.", username);
    }
}
