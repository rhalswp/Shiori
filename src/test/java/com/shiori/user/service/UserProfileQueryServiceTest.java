package com.shiori.user.service;

import com.shiori.global.exception.BusinessException;
import com.shiori.review.entity.ReviewStatus;
import com.shiori.review.repository.ReviewRepository;
import com.shiori.user.dto.response.UserProfileResponse;
import com.shiori.user.entity.User;
import com.shiori.user.repository.FollowRepository;
import com.shiori.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserProfileQueryServiceTest {

    private static final Long PROFILE_USER_ID = 10L;
    private static final Long VIEWER_ID = 20L;

    @Mock
    private UserRepository userRepository;

    @Mock
    private ReviewRepository reviewRepository;

    @Mock
    private FollowRepository followRepository;

    @Mock
    private User profileUser;

    private UserProfileQueryService service;

    @BeforeEach
    void setUp() {
        service = new UserProfileQueryService(
                userRepository,
                reviewRepository,
                followRepository
        );
    }

    @Test
    void returnsGuestProfile() {
        givenProfile();

        UserProfileResponse response =
                service.getProfile(
                        PROFILE_USER_ID,
                        null
                );

        assertEquals(PROFILE_USER_ID, response.id());
        assertEquals("reader", response.nickname());
        assertEquals(7L, response.reviewCount());
        assertFalse(response.isFollowing());
        assertFalse(response.isMe());

        verify(followRepository, never())
                .existsByFollowerIdAndFollowingId(
                        null,
                        PROFILE_USER_ID
                );
    }

    @Test
    void returnsFollowingProfile() {
        givenProfile();

        when(followRepository
                .existsByFollowerIdAndFollowingId(
                        VIEWER_ID,
                        PROFILE_USER_ID
                ))
                .thenReturn(true);

        UserProfileResponse response =
                service.getProfile(
                        PROFILE_USER_ID,
                        VIEWER_ID
                );

        assertTrue(response.isFollowing());
        assertFalse(response.isMe());
    }

    @Test
    void returnsOwnProfile() {
        givenProfile();

        UserProfileResponse response =
                service.getProfile(
                        PROFILE_USER_ID,
                        PROFILE_USER_ID
                );

        assertFalse(response.isFollowing());
        assertTrue(response.isMe());

        verify(followRepository, never())
                .existsByFollowerIdAndFollowingId(
                        PROFILE_USER_ID,
                        PROFILE_USER_ID
                );
    }

    @Test
    void rejectsMissingUser() {
        when(userRepository.findByIdAndDeletedAtIsNull(
                PROFILE_USER_ID
        )).thenReturn(Optional.empty());

        assertThrows(
                BusinessException.class,
                () -> service.getProfile(
                        PROFILE_USER_ID,
                        VIEWER_ID
                )
        );
    }

    private void givenProfile() {
        when(userRepository.findByIdAndDeletedAtIsNull(
                PROFILE_USER_ID
        )).thenReturn(Optional.of(profileUser));

        when(profileUser.getId()).thenReturn(PROFILE_USER_ID);
        when(profileUser.getNickname()).thenReturn("reader");
        when(profileUser.getProfileImageUrl())
                .thenReturn("https://example.com/profile.jpg");
        when(profileUser.getBio()).thenReturn("책을 좋아합니다.");
        when(profileUser.getFollowerCount()).thenReturn(30);
        when(profileUser.getFollowingCount()).thenReturn(12);

        when(reviewRepository
                .countByUser_IdAndStatusAndDeletedAtIsNull(
                        PROFILE_USER_ID,
                        ReviewStatus.PUBLISHED
                ))
                .thenReturn(7L);
    }
}