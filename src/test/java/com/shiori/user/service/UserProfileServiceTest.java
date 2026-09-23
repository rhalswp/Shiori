package com.shiori.user.service;

import com.shiori.auth.dto.response.NicknameCheckResponse;
import com.shiori.emotion.repository.EmotionRepository;
import com.shiori.genre.repository.GenreRepository;
import com.shiori.user.entity.Gender;
import com.shiori.user.entity.User;
import com.shiori.user.repository.UserRepository;
import com.shiori.global.exception.BusinessException;
import com.shiori.global.exception.ErrorCode;
import com.shiori.user.dto.request.UpdateMyProfileRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserProfileServiceTest {

    private static final Long USER_ID = Long.valueOf(1);

    @Mock
    private UserRepository userRepository;

    @Mock
    private GenreRepository genreRepository;

    @Mock
    private EmotionRepository emotionRepository;

    @InjectMocks
    private UserProfileService userProfileService;

    private User user;

    @BeforeEach
    void setUp() {
        user = User.createLocal(
                "user@example.com",
                "encoded-password",
                "reader",
                (short) 2000,
                Gender.NONE,
                10
        );

        when(userRepository.findByIdAndDeletedAtIsNull(USER_ID))
                .thenReturn(Optional.of(user));
    }

    @Test
    void currentNicknameIsAvailable() {
        NicknameCheckResponse response =
                userProfileService.checkNickname(
                        USER_ID,
                        "reader"
                );

        assertTrue(response.available());
        assertEquals("사용 가능합니다.", response.message());

        verify(userRepository)
                .findByIdAndDeletedAtIsNull(USER_ID);
    }

    @Test
    void newNicknameIsAvailableWhenNotUsed() {
        when(userRepository.existsByNicknameAndIdNot(
                "newReader",
                USER_ID
        )).thenReturn(false);

        NicknameCheckResponse response =
                userProfileService.checkNickname(
                        USER_ID,
                        "newReader"
                );

        assertTrue(response.available());
        assertEquals("사용 가능합니다.", response.message());

        verify(userRepository)
                .existsByNicknameAndIdNot("newReader", USER_ID);
    }

    @Test
    void newNicknameIsUnavailableWhenAlreadyUsed() {
        when(userRepository.existsByNicknameAndIdNot(
                "alreadyUsed",
                USER_ID
        )).thenReturn(true);

        NicknameCheckResponse response =
                userProfileService.checkNickname(
                        USER_ID,
                        "alreadyUsed"
                );

        assertFalse(response.available());
        assertEquals("중복되는 닉네임입니다.", response.message());

        verify(userRepository)
                .existsByNicknameAndIdNot("alreadyUsed", USER_ID);
    }

    @Test
    void updatesProfileFields() {
        UpdateMyProfileRequest request =
                new UpdateMyProfileRequest(
                        "newReader",
                        "책을 좋아하는 사람",
                        20,
                        null,
                        null
                );

        userProfileService.updateMyProfile(
                USER_ID,
                request
        );

        assertEquals("newReader", user.getNickname());
        assertEquals("책을 좋아하는 사람", user.getBio());
        assertEquals(20, user.getMonthlyGoal());
    }

    @Test
    void rejectsBlankNicknameWhenUpdatingProfile() {
        UpdateMyProfileRequest request =
                new UpdateMyProfileRequest(
                        "   ",
                        null,
                        null,
                        null,
                        null
                );

        BusinessException exception =
                assertThrows(
                        BusinessException.class,
                        () -> userProfileService.updateMyProfile(
                                USER_ID,
                                request
                        )
                );

        assertEquals(
                ErrorCode.INVALID_INPUT,
                exception.getErrorCode()
        );
    }

    @Test
    void rejectsDuplicateNicknameWhenUpdatingProfile() {
        when(userRepository.existsByNicknameAndIdNot(
                "alreadyUsed",
                USER_ID
        )).thenReturn(true);

        UpdateMyProfileRequest request =
                new UpdateMyProfileRequest(
                        "alreadyUsed",
                        null,
                        null,
                        null,
                        null
                );

        BusinessException exception =
                assertThrows(
                        BusinessException.class,
                        () -> userProfileService.updateMyProfile(
                                USER_ID,
                                request
                        )
                );

        assertEquals(
                ErrorCode.DUPLICATE_NICKNAME,
                exception.getErrorCode()
        );
    }
}
