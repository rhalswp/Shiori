package com.shiori.user.entity;

import com.shiori.emotion.entity.Emotion;
import com.shiori.genre.entity.Genre;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Collections;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

@Getter
@Entity
@Table(name = "users")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Version
    @Column(nullable = false)
    private Long version;

    @Column(nullable = false, length = 255, unique = true)
    private String email;

    @Column(length = 255)
    private String password;

    @Column(nullable = false, length = 20, unique = true)
    private String nickname;

    @Column(name = "profile_image_url", length = 500)
    private String profileImageUrl;

    @Column(length = 100)
    private String bio;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private AuthProvider provider;

    @Column(name = "provider_id", length = 255)
    private String providerId;

    @Column(name = "birth_year", nullable = false)
    private Short birthYear;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private Gender gender;

    @Column(name = "monthly_goal", nullable = false)
    private Integer monthlyGoal;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private UserRole role;

    @Column(name = "follower_count", nullable = false)
    private Integer followerCount;

    @Column(name = "following_count", nullable = false)
    private Integer followingCount;

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

    @Column(name = "deleted_at")
    private OffsetDateTime deletedAt;

    @Getter(AccessLevel.NONE)
    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
            name = "user_genres",
            joinColumns = @JoinColumn(name = "user_id"),
            inverseJoinColumns = @JoinColumn(name = "genre_id")
    )
    private Set<Genre> genres = new HashSet<>();

    @Getter(AccessLevel.NONE)
    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
            name = "user_emotions",
            joinColumns = @JoinColumn(name = "user_id"),
            inverseJoinColumns = @JoinColumn(name = "emotion_id")
    )
    private Set<Emotion> emotions = new HashSet<>();

    protected User() {
    }

    private User(
            String email,
            String password,
            String nickname,
            Short birthYear,
            Gender gender,
            Integer monthlyGoal
    ) {
        this.email = Objects.requireNonNull(email);
        this.password = Objects.requireNonNull(password);
        this.nickname = Objects.requireNonNull(nickname);
        this.birthYear = Objects.requireNonNull(birthYear);
        this.gender = Objects.requireNonNull(gender);
        this.monthlyGoal = Objects.requireNonNull(monthlyGoal);
        this.provider = AuthProvider.LOCAL;
        this.role = UserRole.USER;
        this.followerCount = 0;
        this.followingCount = 0;
    }

    public static User createLocal(
            String email,
            String encodedPassword,
            String nickname,
            Short birthYear,
            Gender gender,
            Integer monthlyGoal
    ) {
        if (monthlyGoal < 1 || monthlyGoal > 99) {
            throw new IllegalArgumentException(
                    "월간 독서 목표는 1권 이상 99권 이하여야 합니다."
            );
        }

        return new User(
                email,
                encodedPassword,
                nickname,
                birthYear,
                gender,
                monthlyGoal
        );
    }

    public void selectGenres(Set<Genre> genres) {
        if (genres == null || genres.isEmpty()) {
            throw new IllegalArgumentException(
                    "장르를 한 개 이상 선택해야 합니다."
            );
        }

        this.genres.clear();
        this.genres.addAll(genres);
    }

    public void selectEmotions(Set<Emotion> emotions) {
        if (emotions == null || emotions.isEmpty()) {
            throw new IllegalArgumentException(
                    "감정을 한 개 이상 선택해야 합니다."
            );
        }

        this.emotions.clear();
        this.emotions.addAll(emotions);
    }

    public void updateProfile(
            String nickname,
            String bio,
            Integer monthlyGoal
    ) {
        if (nickname != null) {
            this.nickname = nickname;
        }

        if (bio != null) {
            this.bio = bio;
        }

        if (monthlyGoal != null) {
            if (monthlyGoal < 1 || monthlyGoal > 99) {
                throw new IllegalArgumentException(
                        "월간 독서 목표는 1권 이상 99권 이하여야 합니다."
                );
            }

            this.monthlyGoal = monthlyGoal;
        }
    }

    public void updateProfileImage(
            String profileImageUrl
    ) {
        this.profileImageUrl =
                Objects.requireNonNull(profileImageUrl);
    }

    public void updatePassword(String encodedPassword) {
        this.password = Objects.requireNonNull(encodedPassword);
    }

    public void withdraw() {
        this.deletedAt = OffsetDateTime.now(ZoneOffset.UTC);
    }

    public Set<Genre> getGenres() {
        return Collections.unmodifiableSet(genres);
    }

    public Set<Emotion> getEmotions() {
        return Collections.unmodifiableSet(emotions);
    }

    @PrePersist
    private void prePersist() {
        OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC);
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    private void preUpdate() {
        this.updatedAt = OffsetDateTime.now(ZoneOffset.UTC);
    }
}
