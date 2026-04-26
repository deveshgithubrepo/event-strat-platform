package com.events.platform.conference.service;

import com.events.platform.common.exception.ResourceNotFoundException;
import com.events.platform.conference.dto.ConferenceDtos;
import com.events.platform.conference.entity.AbstractStatus;
import com.events.platform.conference.entity.AbstractSubmission;
import com.events.platform.conference.entity.Review;
import com.events.platform.conference.repository.ReviewRepository;
import com.events.platform.user.entity.User;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class ReviewService {

    private final ReviewRepository reviewRepository;
    private final AbstractService abstractService;

    @Transactional(readOnly = true)
    public List<Review> listForAbstract(Long abstractId) {
        return reviewRepository.findByAbstractSubmissionId(abstractId);
    }

    @Transactional(readOnly = true)
    public List<Review> listForReviewer(Long reviewerId) {
        return reviewRepository.findByReviewerId(reviewerId);
    }

    @Transactional
    public Review upsert(Long abstractId, User reviewer, ConferenceDtos.ReviewUpsert req) {
        AbstractSubmission abstr = abstractService.getById(abstractId);
        Review review = reviewRepository.findByAbstractSubmissionIdAndReviewerId(abstractId, reviewer.getId())
                .orElseGet(() -> Review.builder()
                        .abstractSubmission(abstr)
                        .reviewer(reviewer)
                        .build());

        if (req.score() != null) review.setScore(req.score());
        if (req.recommendation() != null) review.setRecommendation(req.recommendation());
        if (req.comments() != null) review.setComments(req.comments());
        review.setSubmittedAt(Instant.now());

        // First review on an abstract moves it to UNDER_REVIEW
        if (abstr.getStatus() == AbstractStatus.SUBMITTED) {
            abstr.setStatus(AbstractStatus.UNDER_REVIEW);
        }

        Review saved = reviewRepository.save(review);
        log.info("Review upserted abstract={} reviewer={} score={}", abstractId, reviewer.getId(), req.score());
        return saved;
    }

    @Transactional
    public void delete(Long id) {
        Review r = reviewRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Review", id));
        reviewRepository.delete(r);
    }
}
