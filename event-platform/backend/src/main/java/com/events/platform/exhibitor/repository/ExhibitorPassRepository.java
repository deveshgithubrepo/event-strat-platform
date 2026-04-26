package com.events.platform.exhibitor.repository;

import com.events.platform.exhibitor.entity.ExhibitorPass;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ExhibitorPassRepository extends JpaRepository<ExhibitorPass, Long> {
    List<ExhibitorPass> findByExhibitorIdOrderByCreatedAtDesc(Long exhibitorId);
    Optional<ExhibitorPass> findByQrToken(String qrToken);
}
