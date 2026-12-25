package dev.rudra.portfolio.repository;

import dev.rudra.portfolio.entity.MediaAsset;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MediaAssetRepository extends JpaRepository<MediaAsset, Long> {

    Optional<MediaAsset> findByStoredFilename(String storedFilename);
}
