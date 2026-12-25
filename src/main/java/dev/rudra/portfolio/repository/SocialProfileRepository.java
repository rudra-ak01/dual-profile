package dev.rudra.portfolio.repository;

import dev.rudra.portfolio.entity.SocialProfile;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SocialProfileRepository extends JpaRepository<SocialProfile, Long> {

    List<SocialProfile> findAllByOrderByDisplayOrderAscIdAsc();

    List<SocialProfile> findByVisibleTrueOrderByDisplayOrderAscIdAsc();
}
