package dev.rudra.portfolio.repository;

import dev.rudra.portfolio.entity.IdentityType;
import dev.rudra.portfolio.entity.SkillCategory;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SkillCategoryRepository extends JpaRepository<SkillCategory, Long> {

    List<SkillCategory> findByIdentityTypeOrderByDisplayOrderAscNameAsc(IdentityType identityType);

    boolean existsByIdentityTypeAndNameIgnoreCase(IdentityType identityType, String name);
}
