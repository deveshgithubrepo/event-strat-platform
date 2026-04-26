package com.events.platform.conference.repository;

import com.events.platform.conference.entity.Review;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ReviewRepository extends JpaRepository<Review, Long> {

    @EntityGraph(attributePaths = {"reviewer", "abstractSubmission"})
    List<Review> findByAbstractSubmissionId(Long abstractId);

    Optional<Review> findByAbstractSubmissionIdAndReviewerId(Long abstractId, Long reviewerId);

    @EntityGraph(attributePaths = {"reviewer", "abstractSubmission"})
    List<Review> findByReviewerId(Long reviewerId);
}
