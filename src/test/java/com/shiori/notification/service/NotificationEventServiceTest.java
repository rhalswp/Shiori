package com.shiori.notification.service;

import com.shiori.notification.entity.NotificationTargetType;
import com.shiori.notification.entity.NotificationType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class NotificationEventServiceTest {

    private static final Long RECIPIENT_ID = Long.valueOf(1);
    private static final Long ACTOR_ID = Long.valueOf(2);
    private static final Long REVIEW_ID = Long.valueOf(10);
    private static final Long COMMENT_ID = Long.valueOf(20);

    @Mock
    private NotificationCreationService
            notificationCreationService;

    @InjectMocks
    private NotificationEventService notificationEventService;

    @Test
    void createsLikeNotification() {
        notificationEventService.createLikeNotification(
                RECIPIENT_ID,
                ACTOR_ID,
                REVIEW_ID
        );

        verify(notificationCreationService)
                .createIfEnabled(
                        RECIPIENT_ID,
                        ACTOR_ID,
                        NotificationType.LIKE,
                        NotificationTargetType.REVIEW,
                        REVIEW_ID,
                        "회원님의 리뷰에 좋아요가 추가되었습니다."
                );
    }

    @Test
    void createsCommentNotification() {
        notificationEventService.createCommentNotification(
                RECIPIENT_ID,
                ACTOR_ID,
                REVIEW_ID
        );

        verify(notificationCreationService)
                .createIfEnabled(
                        RECIPIENT_ID,
                        ACTOR_ID,
                        NotificationType.COMMENT,
                        NotificationTargetType.REVIEW,
                        REVIEW_ID,
                        "회원님의 리뷰에 댓글이 작성되었습니다."
                );
    }

    @Test
    void createsReplyNotification() {
        notificationEventService.createReplyNotification(
                RECIPIENT_ID,
                ACTOR_ID,
                COMMENT_ID
        );

        verify(notificationCreationService)
                .createIfEnabled(
                        RECIPIENT_ID,
                        ACTOR_ID,
                        NotificationType.REPLY,
                        NotificationTargetType.COMMENT,
                        COMMENT_ID,
                        "회원님의 댓글에 답글이 작성되었습니다."
                );
    }

    @Test
    void createsFollowNotification() {
        notificationEventService.createFollowNotification(
                RECIPIENT_ID,
                ACTOR_ID
        );

        verify(notificationCreationService)
                .createIfEnabled(
                        RECIPIENT_ID,
                        ACTOR_ID,
                        NotificationType.FOLLOW,
                        NotificationTargetType.USER,
                        ACTOR_ID,
                        "새로운 팔로워가 생겼습니다."
                );
    }

    @Test
    void createsNewReviewNotification() {
        notificationEventService.createNewReviewNotification(
                RECIPIENT_ID,
                ACTOR_ID,
                REVIEW_ID
        );

        verify(notificationCreationService)
                .createIfEnabled(
                        RECIPIENT_ID,
                        ACTOR_ID,
                        NotificationType.NEW_REVIEW,
                        NotificationTargetType.REVIEW,
                        REVIEW_ID,
                        "팔로우한 사용자가 새 리뷰를 작성했습니다."
                );
    }
}