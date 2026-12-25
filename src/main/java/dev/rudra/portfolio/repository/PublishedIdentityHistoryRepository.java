package dev.rudra.portfolio.repository;

import dev.rudra.portfolio.entity.PublishedIdentityHistory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PublishedIdentityHistoryRepository extends JpaRepository<PublishedIdentityHistory, Long> {

    Page<PublishedIdentityHistory> findAllByOrderByPublishedAtDescIdDesc(Pageable pageable);
}
