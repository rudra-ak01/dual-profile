package dev.rudra.portfolio.repository;

import dev.rudra.portfolio.entity.IdentityType;
import dev.rudra.portfolio.entity.Project;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProjectRepository extends JpaRepository<Project, Long> {

    List<Project> findByIdentityTypeOrderByDisplayOrderAscIdAsc(IdentityType identityType);

    List<Project> findByIdentityTypeAndPublishedTrueOrderByFeaturedDescDisplayOrderAscIdAsc(IdentityType identityType);

    Optional<Project> findByIdentityTypeAndSlug(IdentityType identityType, String slug);

    Optional<Project> findByIdentityTypeAndSlugAndPublishedTrue(IdentityType identityType, String slug);

    boolean existsByIdentityTypeAndSlug(IdentityType identityType, String slug);

    long countByIdentityType(IdentityType identityType);
}
