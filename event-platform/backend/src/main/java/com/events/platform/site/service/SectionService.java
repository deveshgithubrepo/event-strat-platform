package com.events.platform.site.service;

import com.events.platform.common.exception.BadRequestException;
import com.events.platform.common.exception.ResourceNotFoundException;
import com.events.platform.site.dto.SectionRequests;
import com.events.platform.site.entity.Page;
import com.events.platform.site.entity.Section;
import com.events.platform.site.repository.SectionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class SectionService {

    private final SectionRepository sectionRepository;
    private final PageService pageService;

    @Transactional(readOnly = true)
    public List<Section> listForPage(Long pageId) {
        return sectionRepository.findByPageIdOrderByOrdAsc(pageId);
    }

    @Transactional(readOnly = true)
    public Section getById(Long id) {
        return sectionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Section", id));
    }

    @Transactional
    public Section create(Long pageId, SectionRequests.CreateSection req) {
        Page page = pageService.getById(pageId);
        int nextOrd = sectionRepository.findByPageIdOrderByOrdAsc(pageId).size();
        Section section = Section.builder()
                .page(page)
                .type(req.type())
                .ord(nextOrd)
                .props(req.props() == null ? new HashMap<>() : req.props())
                .visible(req.visible() == null || req.visible())
                .build();
        Section saved = sectionRepository.save(section);
        log.info("Created section id={} page={} type={}", saved.getId(), pageId, saved.getType());
        return saved;
    }

    @Transactional
    public Section update(Long id, SectionRequests.UpdateSection req) {
        Section section = getById(id);
        if (req.type() != null) section.setType(req.type());
        if (req.props() != null) section.setProps(req.props());
        if (req.visible() != null) section.setVisible(req.visible());
        return section;
    }

    @Transactional
    public void delete(Long id) {
        sectionRepository.delete(getById(id));
    }

    @Transactional
    public void reorder(Long pageId, List<Long> sectionIds) {
        List<Section> sections = sectionRepository.findByPageIdOrderByOrdAsc(pageId);
        if (sections.size() != sectionIds.size()) {
            throw new BadRequestException("Reorder list must contain every section on the page.");
        }
        var byId = sections.stream().collect(Collectors.toMap(Section::getId, s -> s));
        for (int i = 0; i < sectionIds.size(); i++) {
            Section s = byId.get(sectionIds.get(i));
            if (s == null) throw new BadRequestException("Unknown section id: " + sectionIds.get(i));
            s.setOrd(i);
        }
    }
}
