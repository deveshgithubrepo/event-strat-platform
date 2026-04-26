package com.events.platform.exhibitor.repository;

import com.events.platform.exhibitor.entity.ExhibitorDocument;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ExhibitorDocumentRepository extends JpaRepository<ExhibitorDocument, Long> {
    List<ExhibitorDocument> findByExhibitorIdOrderByUploadedAtDesc(Long exhibitorId);
}
