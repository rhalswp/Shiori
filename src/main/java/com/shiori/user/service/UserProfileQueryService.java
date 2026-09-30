package com.shiori.user.service;

import com.shiori.global.exception.BusinessException;
import com.shiori.global.exception.ErrorCode;
import com.shiori.review.entity.ReviewStatus;
import com.shiori.review.repository.ReviewRepository;
import com.shiori.user.dto.response.UserProfileResponse;
import com.shiori.user.entity.User;
import com.shiori.user.repository.FollowRepository;
import com.shiori.user.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

@Service
@Transactional(readOnly = true)
public class UserProfileQueryService {

    private final UserRepository userRepository;
    private final ReviewRepository reviewRepository;
    private final FollowRepository followRepository;

    public UserProfileQueryService(
            UserRepository userRepository,
            ReviewRepository reviewRepository,
            FollowRepository followRepository
    ) {
        this.userRepository = userRepository;
        this.reviewRepository = reviewRepository;
        this.followRepository = followRepository;
    }

    public UserProfileResponse getProfile(
            Long profileUserId,
            Long viewerId
    ) {
        User profileUser = userRepository
                .findByIdAndDeletedAtIsNull(profileUserId)
                .orElseThrow(
                        () -> new BusinessException(
                                ErrorCode.USER_NOT_FOUND
                        )
                );

        long reviewCount =
                reviewRepository
                        .countByUser_IdAndStatusAndDeletedAtIsNull(
                                profileUserId,
                                ReviewStatus.PUBLISHED
                        );

        boolean mine = Objects.equals(
                profileUserId,
                viewerId
        );

        boolean following =
                viewerId != null
                        && !mine
                        && followRepository
                        .existsByFollowerIdAndFollowingId(
                                viewerId,
                                profileUserId
                        );

        return UserProfileResponse.from(
                profileUser,
                reviewCount,
                following,
                mine
        );
    }
}