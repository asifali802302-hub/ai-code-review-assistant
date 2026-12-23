package com.codereview.repository;

import com.codereview.entity.Review;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ReviewRepository extends JpaRepository<Review, String> {
    List<Review> findByUserIdOrderByCreatedAtDesc(String userId);
    List<Review> findAllByOrderByCreatedAtDesc();
}
