package dev.rudra.portfolio.repository;

import dev.rudra.portfolio.entity.Education;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EducationRepository extends JpaRepository<Education, Long> {

    List<Education> findAllByOrderByDisplayOrderAscEndYearDesc();

    List<Education> findByPublishedTrueOrderByDisplayOrderAscEndYearDesc();
}
