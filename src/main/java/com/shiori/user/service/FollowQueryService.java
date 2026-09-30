package com.shiori.user.service;

import com.shiori.global.exception.BusinessException;
import com.shiori.global.exception.ErrorCode;
import com.shiori.user.dto.response.FollowListResponse;
import com.shiori.user.dto.response.FollowUserResponse;
import com.shiori.user.entity.Follow;
import com.shiori.user.entity.User;
import com.shiori.user.repository.FollowRepository;
import com.shiori.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class FollowQueryService {

    private final UserRepository userRepository;
    private final FollowRepository followRepository;

    @Transactional(readOnly = true)
    public FollowListResponse getFollowers(
            Long userId,
            Long viewerId,
            Pageable pageable
    ) {
        validateUser(userId);

        Page<Follow> page =
                followRepository.findFollowers(
                        userId,
                        pageable
                );

        List<User> users = page.getContent()
                .stream()
                .map(Follow::getFollower)
                .toList();

        return response(
                users,
                viewerId,
                page
        );
    }

    @Transactional(readOnly = true)
    public FollowListResponse getFollowings(
            Long userId,
            Long viewerId,
            Pageable pageable
    ) {
        validateUser(userId);

        Page<Follow> page =
                followRepository.findFollowings(
                        userId,
                        pageable
                );

        List<User> users = page.getContent()
                .stream()
                .map(Follow::getFollowing)
                .toList();

        return response(
                users,
                viewerId,
                page
        );
    }

    private void validateUser(Long userId) {
        userRepository.findByIdAndDeletedAtIsNull(userId)
                .orElseThrow(
                        () -> new BusinessException(
                                ErrorCode.USER_NOT_FOUND
                        )
                );
    }

    private FollowListResponse response(
            List<User> users,
            Long viewerId,
            Page<Follow> page
    ) {
        Set<Long> followingIds =
                findFollowingIds(viewerId, users);

        List<FollowUserResponse> content = users.stream()
                .map(user -> new FollowUserResponse(
                        user.getId(),
                        user.getNickname(),
                        user.getProfileImageUrl(),
                        followingIds.contains(user.getId())
                ))
                .toList();

        return new FollowListResponse(
                content,
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages(),
                page.isFirst(),
                page.isLast()
        );
    }

    private Set<Long> findFollowingIds(
            Long viewerId,
            List<User> users
    ) {
        if (viewerId == null || users.isEmpty()) {
            return Set.of();
        }

        List<Long> userIds = users.stream()
                .map(User::getId)
                .toList();

        return new HashSet<>(
                followRepository.findFollowingIds(
                        viewerId,
                        userIds
                )
        );
    }
}