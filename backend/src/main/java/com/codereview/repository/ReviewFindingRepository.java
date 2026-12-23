package com.codereview.repository;

import com.codereview.entity.ReviewFinding;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ReviewFindingRepository extends JpaRepository<ReviewFinding, String> {
    List<ReviewFinding> findByReviewIdOrderByLineNumberAsc(String reviewId);
    void deleteByReviewId(String reviewId);
}
