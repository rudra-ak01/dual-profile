package dev.rudra.portfolio.repository;

import dev.rudra.portfolio.entity.SiteSettings;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SiteSettingsRepository extends JpaRepository<SiteSettings, Long> {

    /** Row lock so concurrent publications are serialised. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from SiteSettings s where s.id = :id")
    Optional<SiteSettings> findForUpdate(Long id);
}
