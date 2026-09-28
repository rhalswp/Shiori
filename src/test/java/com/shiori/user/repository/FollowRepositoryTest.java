package com.shiori.user.repository;

import com.shiori.user.entity.FollowId;
import com.shiori.user.entity.Gender;
import com.shiori.user.entity.User;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@Transactional
class FollowRepositoryTest {

    @Autowired
    private FollowRepository followRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void savesFollowOnce() {
        User follower = createUser("follower");
        User following = createUser("following");

        int first = followRepository.insertIfAbsent(
                follower.getId(),
                following.getId()
        );

        int second = followRepository.insertIfAbsent(
                follower.getId(),
                following.getId()
        );

        entityManager.flush();
        entityManager.clear();

        FollowId id = new FollowId(
                follower.getId(),
                following.getId()
        );

        assertEquals(1, first);
        assertEquals(0, second);
        assertTrue(followRepository.existsById(id));
        assertTrue(
                followRepository
                        .existsByFollowerIdAndFollowingId(
                                follower.getId(),
                                following.getId()
                        )
        );
    }

    @Test
    void deletesFollowOnce() {
        User follower = createUser("remove-from");
        User following = createUser("remove-to");

        followRepository.insertIfAbsent(
                follower.getId(),
                following.getId()
        );

        int first = followRepository.deleteByUserIds(
                follower.getId(),
                following.getId()
        );

        int second = followRepository.deleteByUserIds(
                follower.getId(),
                following.getId()
        );

        entityManager.flush();
        entityManager.clear();

        assertEquals(1, first);
        assertEquals(0, second);
        assertFalse(
                followRepository
                        .existsByFollowerIdAndFollowingId(
                                follower.getId(),
                                following.getId()
                        )
        );
    }

    @Test
    void rejectsSelfFollow() {
        User user = createUser("self");

        assertThrows(
                DataIntegrityViolationException.class,
                () -> {
                    followRepository.insertIfAbsent(
                            user.getId(),
                            user.getId()
                    );
                    entityManager.flush();
                }
        );
    }

    private User createUser(String prefix) {
        String suffix = UUID.randomUUID()
                .toString()
                .substring(0, 8);

        return userRepository.saveAndFlush(
                User.createLocal(
                        prefix + "-" + suffix + "@example.com",
                        "encoded-password",
                        prefix + "-" + suffix,
                        (short) 2000,
                        Gender.NONE,
                        5
                )
        );
    }
}