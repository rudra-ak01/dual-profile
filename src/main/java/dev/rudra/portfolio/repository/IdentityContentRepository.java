package dev.rudra.portfolio.repository;

import dev.rudra.portfolio.entity.IdentityContent;
import dev.rudra.portfolio.entity.IdentityType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface IdentityContentRepository extends JpaRepository<IdentityContent, Long> {

    Optional<IdentityContent> findByIdentityType(IdentityType identityType);
}
