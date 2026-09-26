package com.shiori.user.repository;

import com.shiori.user.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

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
        SELECT user
        FROM User user
        WHERE user.id = :userId
        """)

    Optional<User> findByIdForUpdate(
            @Param("userId") Long userId
    );

    @Query("""
            SELECT user
            FROM User user
            WHERE user.deletedAt IS NULL
            """)
    List<User> findActiveUsers();
}