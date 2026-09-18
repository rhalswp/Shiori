package com.shiori.review.repository;

import com.shiori.review.entity.ReviewImage;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ReviewImageRepository extends JpaRepository<ReviewImage, Long> {

    /** 리뷰에 연결된 사진만 화면 표시 순서대로 조회한다. */
    List<ReviewImage> findByReview_IdOrderByDisplayOrderAscIdAsc(Long reviewId);
}
