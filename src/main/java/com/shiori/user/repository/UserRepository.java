package com.shiori.user.repository;

import com.shiori.user.entity.User;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    boolean existsByEmail(String email);

    boolean existsByNickname(String nickname);

    boolean existsByNicknameAndIdNot(
            String nickname,
            Long id
    );

    Optional<User> findByEmailAndDeletedAtIsNull(String email);

    Optional<User> findByIdAndDeletedAtIsNull(Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select user
            from User user
            where user.id = :userId
            """)
    Optional<User> findByIdForUpdate(
            @Param("userId") Long userId
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select user
            from User user
            where user.id in :userIds
            order by user.id
            """)
    List<User> findAllByIdForUpdate(
            @Param("userIds") Collection<Long> userIds
    );

    @Modifying
    @Query("""
        update User user
        set user.followerCount = user.followerCount + 1,
            user.version = user.version + 1
        where user.id = :userId
        """)
    int incrementFollowerCount(
            @Param("userId") Long userId
    );

    @Modifying
    @Query("""
        update User user
        set user.followerCount = user.followerCount - 1,
            user.version = user.version + 1
        where user.id = :userId
          and user.followerCount > 0
        """)
    int decrementFollowerCount(
            @Param("userId") Long userId
    );

    @Modifying
    @Query("""
        update User user
        set user.followingCount = user.followingCount + 1,
            user.version = user.version + 1
        where user.id = :userId
        """)
    int incrementFollowingCount(
            @Param("userId") Long userId
    );

    @Modifying
    @Query("""
        update User user
        set user.followingCount = user.followingCount - 1,
            user.version = user.version + 1
        where user.id = :userId
          and user.followingCount > 0
        """)
    int decrementFollowingCount(
            @Param("userId") Long userId
    );
    @Query("""
            select user.followerCount
            from User user
            where user.id = :userId
            """)
    Optional<Integer> findFollowerCount(
            @Param("userId") Long userId
    );

    @Query("""
            select user
            from User user
            where user.deletedAt is null
            """)
    List<User> findActiveUsers();
}
