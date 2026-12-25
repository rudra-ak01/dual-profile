package dev.rudra.portfolio.service;

import dev.rudra.portfolio.entity.AdminUser;
import dev.rudra.portfolio.exception.BusinessRuleException;
import dev.rudra.portfolio.repository.AdminUserRepository;
import dev.rudra.portfolio.validation.PasswordPolicy;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AdminAccountService {

    private final AdminUserRepository adminUsers;
    private final PasswordEncoder passwordEncoder;

    public AdminAccountService(AdminUserRepository adminUsers, PasswordEncoder passwordEncoder) {
        this.adminUsers = adminUsers;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public void changePassword(String username, String currentPassword, String newPassword) {
        AdminUser admin = adminUsers.findByUsername(username)
                .orElseThrow(() -> new BusinessRuleException("Account not found."));
        if (!passwordEncoder.matches(currentPassword, admin.getPasswordHash())) {
            throw new BusinessRuleException("The current password is not correct.");
        }
        PasswordPolicy.check(newPassword).ifPresent(problem -> {
            throw new BusinessRuleException("The new password " + problem + ".");
        });
        if (passwordEncoder.matches(newPassword, admin.getPasswordHash())) {
            throw new BusinessRuleException("Choose a password different from the current one.");
        }
        admin.setPasswordHash(passwordEncoder.encode(newPassword));
    }
}
