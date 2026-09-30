package com.shiori.user.repository;

import com.shiori.user.entity.FollowId;
import com.shiori.user.entity.Gender;
import com.shiori.user.entity.User;
import com.shiori.user.entity.Follow;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;

import java.util.UUID;
import java.util.List;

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

    @Test
    void findsFollowers() {
        User owner = createUser("owner");
        User first = createUser("follower1");
        User second = createUser("follower2");

        followRepository.insertIfAbsent(
                first.getId(),
                owner.getId()
        );
        followRepository.insertIfAbsent(
                second.getId(),
                owner.getId()
        );

        entityManager.flush();
        entityManager.clear();

        Page<Follow> result = followRepository.findFollowers(
                owner.getId(),
                PageRequest.of(0, 1)
        );

        assertEquals(1, result.getContent().size());
        assertEquals(2L, result.getTotalElements());
        assertEquals(2, result.getTotalPages());
        assertTrue(result.isFirst());
        assertTrue(result.hasNext());
        assertEquals(
                second.getId(),
                result.getContent()
                        .getFirst()
                        .getFollower()
                        .getId()
        );
    }

    @Test
    void findsFollowings() {
        User owner = createUser("owner2");
        User first = createUser("follower1");
        User second = createUser("follower2");
        followRepository.insertIfAbsent(
                owner.getId(),
                first.getId()
        );
        followRepository.insertIfAbsent(
                owner.getId(),
                second.getId()
        );

        entityManager.flush();
        entityManager.clear();

        Page<Follow> result = followRepository.findFollowings(
                owner.getId(),
                PageRequest.of(0, 1)
        );

        assertEquals(1, result.getContent().size());
        assertEquals(2L, result.getTotalElements());
        assertEquals(2, result.getTotalPages());
        assertTrue(result.isFirst());
        assertTrue(result.hasNext());
        assertEquals(
                second.getId(),
                result.getContent()
                        .getFirst()
                        .getFollowing()
                        .getId()
        );
    }

    @Test
    void findsFollowingIds() {
        User viewer = createUser("viewer");
        User followed = createUser("followed");
        User other = createUser("other");

        followRepository.insertIfAbsent(
                viewer.getId(),
                followed.getId()
        );

        entityManager.flush();
        entityManager.clear();

        List<Long> result =
                followRepository.findFollowingIds(
                        viewer.getId(),
                        List.of(
                                followed.getId(),
                                other.getId()
                        )
                );

        assertEquals(
                List.of(followed.getId()),
                result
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