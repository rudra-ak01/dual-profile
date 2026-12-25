package dev.rudra.portfolio.repository;

import dev.rudra.portfolio.entity.ContactMessage;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ContactMessageRepository extends JpaRepository<ContactMessage, Long> {

    Page<ContactMessage> findAllByOrderByCreatedAtDesc(Pageable pageable);

    List<ContactMessage> findTop5ByOrderByCreatedAtDesc();

    long countByReadFalse();
}
