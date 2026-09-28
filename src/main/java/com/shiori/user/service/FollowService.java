package com.shiori.user.service;

import com.shiori.global.exception.BusinessException;
import com.shiori.global.exception.ErrorCode;
import com.shiori.notification.service.NotificationEventService;
import com.shiori.search.entity.SearchDocumentType;
import com.shiori.search.event.SearchIndexTaskRequestedEvent;
import com.shiori.search.service.SearchIndexTaskEnqueueService;
import com.shiori.user.dto.response.FollowResponse;
import com.shiori.user.entity.User;
import com.shiori.user.repository.FollowRepository;
import com.shiori.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class FollowService {

    private final UserRepository userRepository;
    private final FollowRepository followRepository;
    private final NotificationEventService notificationEventService;
    private final SearchIndexTaskEnqueueService searchIndexTaskEnqueueService;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional
    public FollowResponse follow(
            Long followerId,
            Long followingId
    ) {
        validateDifferentUsers(
                followerId,
                followingId
        );

        lockActiveUsers(
                followerId,
                followingId
        );

        int inserted = followRepository.insertIfAbsent(
                followerId,
                followingId
        );

        if (inserted == 1) {
            userRepository.incrementFollowingCount(followerId);
            userRepository.incrementFollowerCount(followingId);

            notificationEventService.createFollowNotification(
                    followingId,
                    followerId
            );

            requestUserIndex(followingId);
        }

        return response(
                followingId,
                true
        );
    }

    @Transactional
    public FollowResponse unfollow(
            Long followerId,
            Long followingId
    ) {
        validateDifferentUsers(
                followerId,
                followingId
        );

        lockActiveUsers(
                followerId,
                followingId
        );

        int deleted = followRepository.deleteByUserIds(
                followerId,
                followingId
        );

        if (deleted == 1) {
            userRepository.decrementFollowingCount(followerId);
            userRepository.decrementFollowerCount(followingId);

            requestUserIndex(followingId);
        }

        return response(
                followingId,
                false
        );
    }

    private void validateDifferentUsers(
            Long followerId,
            Long followingId
    ) {
        if (followerId.equals(followingId)) {
            throw new BusinessException(
                    ErrorCode.CANNOT_FOLLOW_SELF
            );
        }
    }

    private void lockActiveUsers(
            Long followerId,
            Long followingId
    ) {
        List<User> users = userRepository.findAllByIdForUpdate(
                List.of(
                        followerId,
                        followingId
                )
        );

        if (users.size() != 2
                || users.stream()
                .anyMatch(user ->
                        user.getDeletedAt() != null
                )) {
            throw new BusinessException(
                    ErrorCode.USER_NOT_FOUND
            );
        }
    }

    private void requestUserIndex(Long userId) {
        searchIndexTaskEnqueueService.enqueue(
                SearchDocumentType.USER,
                userId
        );

        eventPublisher.publishEvent(
                new SearchIndexTaskRequestedEvent(
                        SearchDocumentType.USER,
                        userId
                )
        );
    }

    private FollowResponse response(
            Long followingId,
            boolean following
    ) {
        int followerCount =
                userRepository.findFollowerCount(followingId)
                        .orElseThrow(
                                () -> new BusinessException(
                                        ErrorCode.USER_NOT_FOUND
                                )
                        );

        return new FollowResponse(
                following,
                followerCount
        );
    }
}