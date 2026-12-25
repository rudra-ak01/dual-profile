package dev.rudra.portfolio.repository;

import dev.rudra.portfolio.entity.ProjectImage;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProjectImageRepository extends JpaRepository<ProjectImage, Long> {

    @Query("select count(pi) > 0 from ProjectImage pi where pi.mediaAsset.id = :assetId and pi.project.published = true")
    boolean isUsedByPublishedProject(Long assetId);
}
