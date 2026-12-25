package dev.rudra.portfolio.repository;

import dev.rudra.portfolio.entity.IdentityType;
import dev.rudra.portfolio.entity.PortfolioIdentity;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PortfolioIdentityRepository extends JpaRepository<PortfolioIdentity, Long> {

    Optional<PortfolioIdentity> findByIdentityType(IdentityType identityType);
}
