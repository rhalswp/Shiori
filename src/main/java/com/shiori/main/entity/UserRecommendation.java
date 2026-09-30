package com.shiori.main.entity;

import com.shiori.book.entity.Book;
import com.shiori.user.entity.User;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.Objects;

@Getter
@Entity
@Table(name = "user_recommendations")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class UserRecommendation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "book_id", nullable = false)
    private Book book;

    @Column(nullable = false, precision = 6, scale = 4)
    private BigDecimal score;

    @Column(length = 200)
    private String reason;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private RecommendationStrategy strategy;

    @Column(name = "generated_at", nullable = false)
    private OffsetDateTime generatedAt;

    @Column(name = "expires_at", nullable = false)
    private OffsetDateTime expiresAt;

    public static UserRecommendation create(
            User user,
            Book book,
            BigDecimal score,
            RecommendationStrategy strategy,
            OffsetDateTime generatedAt
    ) {
        UserRecommendation recommendation = new UserRecommendation();
        recommendation.user = Objects.requireNonNull(user);
        recommendation.book = Objects.requireNonNull(book);
        recommendation.score = Objects.requireNonNull(score);
        recommendation.strategy = Objects.requireNonNull(strategy);
        recommendation.generatedAt = Objects.requireNonNull(generatedAt);
        recommendation.expiresAt = generatedAt.plusDays(7);
        return recommendation;
    }
}