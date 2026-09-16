package com.shiori.user.repository;

import com.shiori.user.entity.Gender;
import com.shiori.user.entity.User;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@Transactional
class UserRepositoryTest {

    private final UserRepository userRepository;

    @Autowired
    UserRepositoryTest(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Test
    void savesLocalUser() {
        String suffix = UUID.randomUUID()
                .toString()
                .substring(0, 8);

        String email = "user-" + suffix + "@example.com";
        String nickname = "user-" + suffix;

        User user = User.createLocal(
                email,
                "encoded-password",
                nickname,
                (short) 2000,
                Gender.NONE,
                5
        );

        User savedUser = userRepository.saveAndFlush(user);

        assertAll(
                () -> assertNotNull(savedUser.getId()),
                () -> assertEquals(email, savedUser.getEmail()),
                () -> assertEquals(nickname, savedUser.getNickname()),
                () -> assertNotNull(savedUser.getCreatedAt()),
                () -> assertNotNull(savedUser.getUpdatedAt()),
                () -> assertTrue(userRepository.existsByEmail(email)),
                () -> assertTrue(userRepository.existsByNickname(nickname))
        );
    }
}