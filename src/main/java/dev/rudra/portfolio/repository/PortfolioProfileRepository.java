package dev.rudra.portfolio.repository;

import dev.rudra.portfolio.entity.PortfolioProfile;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PortfolioProfileRepository extends JpaRepository<PortfolioProfile, Long> {

}
