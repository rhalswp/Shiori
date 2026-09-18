package com.shiori.review.repository;

import com.shiori.review.entity.ReviewBookmark;
import com.shiori.review.entity.ReviewBookmarkId;
import org.springframework.data.jpa.repository.JpaRepository;

/** 사용자와 리뷰 번호를 함께 사용해 저장 기록을 읽고 쓴다. */
public interface ReviewBookmarkRepository
        extends JpaRepository<ReviewBookmark, ReviewBookmarkId> {
}
