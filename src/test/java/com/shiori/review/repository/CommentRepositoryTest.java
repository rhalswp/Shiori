package com.shiori.review.repository;

import com.shiori.review.entity.Comment;
import com.shiori.review.entity.Review;
import com.shiori.user.entity.Gender;
import com.shiori.user.entity.User;
import com.shiori.user.repository.UserRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

@SpringBootTest
@Transactional
class CommentRepositoryTest {

    @Autowired
    private CommentRepository commentRepository;

    @Autowired
    private ReviewRepository reviewRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void savesComment() {
        User author = saveUser("author");
        Review review = reviewRepository.save(
                Review.draft(author)
        );

        Comment comment = commentRepository.save(
                Comment.create(
                        review,
                        author,
                        "좋은 리뷰네요."
                )
        );

        entityManager.flush();
        entityManager.clear();

        Comment saved =
                commentRepository
                        .findByIdForUpdate(
                                comment.getId()
                        )
                        .orElseThrow();

        assertAll(
                () -> assertEquals(
                        review.getId(),
                        saved.getReview().getId()
                ),
                () -> assertEquals(
                        author.getId(),
                        saved.getUser().getId()
                ),
                () -> assertEquals(
                        "좋은 리뷰네요.",
                        saved.getContent()
                ),
                () -> assertNull(saved.getParent()),
                () -> assertNull(
                        saved.getReplyToUser()
                )
        );
    }

    @Test
    void savesReply() {
        User author = saveUser("author");
        User replier = saveUser("replier");

        Review review = reviewRepository.save(
                Review.draft(author)
        );

        Comment parent = commentRepository.save(
                Comment.create(
                        review,
                        author,
                        "부모 댓글"
                )
        );

        Comment reply = commentRepository.save(
                Comment.reply(
                        review,
                        replier,
                        parent,
                        author,
                        "답글입니다."
                )
        );

        entityManager.flush();
        entityManager.clear();

        Comment saved =
                commentRepository
                        .findByIdForUpdate(
                                reply.getId()
                        )
                        .orElseThrow();

        assertAll(
                () -> assertEquals(
                        parent.getId(),
                        saved.getParent().getId()
                ),
                () -> assertEquals(
                        author.getId(),
                        saved.getReplyToUser().getId()
                ),
                () -> assertEquals(
                        replier.getId(),
                        saved.getUser().getId()
                ),
                () -> assertEquals(
                        "답글입니다.",
                        saved.getContent()
                )
        );
    }

    private User saveUser(String prefix) {
        String suffix = UUID.randomUUID()
                .toString()
                .substring(0, 8);

        return userRepository.save(
                User.createLocal(
                        prefix + "-" + suffix
                                + "@example.com",
                        "encoded-password",
                        prefix + "-" + suffix,
                        (short) 2000,
                        Gender.NONE,
                        5
                )
        );
    }
}