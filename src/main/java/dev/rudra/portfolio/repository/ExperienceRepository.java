package dev.rudra.portfolio.repository;

import dev.rudra.portfolio.entity.Experience;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ExperienceRepository extends JpaRepository<Experience, Long> {

    List<Experience> findAllByOrderByDisplayOrderAscStartDateDesc();

    List<Experience> findByPublishedTrueOrderByDisplayOrderAscStartDateDesc();
}
