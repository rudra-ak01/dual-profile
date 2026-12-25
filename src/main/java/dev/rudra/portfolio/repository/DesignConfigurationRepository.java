package dev.rudra.portfolio.repository;

import dev.rudra.portfolio.entity.DesignConfiguration;
import dev.rudra.portfolio.entity.DesignStatus;
import dev.rudra.portfolio.entity.IdentityType;
import org.springframework.data.jpa.repository.Query;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DesignConfigurationRepository extends JpaRepository<DesignConfiguration, Long> {

    Optional<DesignConfiguration> findFirstByIdentityTypeAndStatusOrderByVersionNumberDesc(IdentityType identityType, DesignStatus status);

    List<DesignConfiguration> findByIdentityTypeOrderByVersionNumberDesc(IdentityType identityType);

    @Query("select coalesce(max(d.versionNumber), 0) from DesignConfiguration d where d.identityType = :identityType")
    int maxVersion(IdentityType identityType);
}
