package dev.rudra.portfolio.repository;

import dev.rudra.portfolio.entity.IdentityType;
import dev.rudra.portfolio.entity.TerminalConfiguration;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TerminalConfigurationRepository extends JpaRepository<TerminalConfiguration, Long> {

    Optional<TerminalConfiguration> findByIdentityType(IdentityType identityType);
}
