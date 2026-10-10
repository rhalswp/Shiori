package com.shiori.book.entity;

import com.shiori.user.entity.User;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Objects;

@Getter
@Entity
@Table(name = "user_books")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class UserBook {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "book_id", nullable = false)
    private Book book;

    @Enumerated(EnumType.STRING)
    @Column(name = "shelf_status", nullable = false, length = 10)
    private ShelfStatus shelfStatus;

    @Column(name = "read_at")
    private OffsetDateTime readAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    /** 읽고 싶은 책을 서재에 처음 기록한다. */
    public static UserBook wish(
            User user,
            Book book
    ) {
        UserBook entry = new UserBook();
        entry.user = Objects.requireNonNull(user);
        entry.book = Objects.requireNonNull(book);
        entry.shelfStatus = ShelfStatus.WISH;
        entry.readAt = null;
        return entry;
    }

    /** 리뷰 발행 시 서재에 없는 책을 읽음 상태로 처음 기록한다. */
    public static UserBook read(User user, Book book, OffsetDateTime readAt) {
        UserBook entry = new UserBook();
        entry.user = Objects.requireNonNull(user);
        entry.book = Objects.requireNonNull(book);
        entry.shelfStatus = ShelfStatus.READ;
        entry.readAt = Objects.requireNonNull(readAt);
        return entry;
    }

    /** 이미 읽은 책의 날짜는 유지하고, 읽고 싶은 책만 읽음 상태로 바꾼다. */
    public boolean markRead(OffsetDateTime at) {
        if (shelfStatus == ShelfStatus.READ) {
            return false;
        }
        this.shelfStatus = ShelfStatus.READ;
        this.readAt = Objects.requireNonNull(at);
        return true;
    }

    @PrePersist
    private void prePersist() {
        this.createdAt = OffsetDateTime.now(ZoneOffset.UTC);
    }
}
