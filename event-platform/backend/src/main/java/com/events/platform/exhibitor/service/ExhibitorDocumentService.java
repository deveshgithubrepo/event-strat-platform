package com.events.platform.exhibitor.service;

import com.events.platform.common.exception.ResourceNotFoundException;
import com.events.platform.exhibitor.dto.ExhibitorDtos;
import com.events.platform.exhibitor.entity.DocumentStatus;
import com.events.platform.exhibitor.entity.Exhibitor;
import com.events.platform.exhibitor.entity.ExhibitorDocument;
import com.events.platform.exhibitor.repository.ExhibitorDocumentRepository;
import com.events.platform.user.entity.User;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ExhibitorDocumentService {

    private final ExhibitorDocumentRepository docRepository;
    private final ExhibitorService exhibitorService;

    @Transactional
    public ExhibitorDocument upload(Long exhibitorId, User uploader, ExhibitorDtos.DocumentCreate req) {
        Exhibitor exhibitor = exhibitorService.getById(exhibitorId);
        ExhibitorDocument doc = ExhibitorDocument.builder()
                .exhibitor(exhibitor)
                .name(req.name())
                .url(req.url())
                .docType(req.docType())
                .status(DocumentStatus.PENDING)
                .uploadedBy(uploader)
                .build();
        return docRepository.save(doc);
    }

    @Transactional(readOnly = true)
    public List<ExhibitorDocument> listFor(Long exhibitorId) {
        return docRepository.findByExhibitorIdOrderByUploadedAtDesc(exhibitorId);
    }

    @Transactional
    public ExhibitorDocument review(Long id, ExhibitorDtos.DocumentReview req) {
        ExhibitorDocument doc = docRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Document", id));
        if (req.status() != null) doc.setStatus(req.status());
        if (req.notes() != null) doc.setNotes(req.notes());
        return doc;
    }

    @Transactional
    public void delete(Long id) {
        ExhibitorDocument doc = docRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Document", id));
        docRepository.delete(doc);
    }
}
