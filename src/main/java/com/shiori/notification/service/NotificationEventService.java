package com.shiori.notification.service;

import com.shiori.notification.entity.NotificationTargetType;
import com.shiori.notification.entity.NotificationType;
import org.springframework.stereotype.Service;

// 현재 좋아요·댓글·팔로우 기능 자체가 아직 없으므로, 나중에 각 기능에서 호출할 연결 지점을 먼저 만듬.

@Service
public class NotificationEventService {

    private final NotificationCreationService
            notificationCreationService;

    public NotificationEventService(
            NotificationCreationService notificationCreationService
    ) {
        this.notificationCreationService =
                notificationCreationService;
    }

    public void createLikeNotification(
            Long reviewOwnerId,
            Long actorUserId,
            Long reviewId
    ) {
        notificationCreationService.createIfEnabled(
                reviewOwnerId,
                actorUserId,
                NotificationType.LIKE, // 리뷰
                NotificationTargetType.REVIEW,
                reviewId,
                "회원님의 리뷰에 좋아요가 추가되었습니다."
        );
    }

    public void createCommentNotification(
            Long reviewOwnerId,
            Long actorUserId,
            Long reviewId
    ) {
        notificationCreationService.createIfEnabled(
                reviewOwnerId,
                actorUserId,
                NotificationType.COMMENT, // 리뷰
                NotificationTargetType.REVIEW,
                reviewId,
                "회원님의 리뷰에 댓글이 작성되었습니다."
        );
    }

    public void createReplyNotification(
            Long commentOwnerId,
            Long actorUserId,
            Long commentId
    ) {
        notificationCreationService.createIfEnabled(
                commentOwnerId,
                actorUserId,
                NotificationType.REPLY, // 댓글
                NotificationTargetType.COMMENT,
                commentId,
                "회원님의 댓글에 답글이 작성되었습니다."
        );
    }

    public void createFollowNotification(
            Long followedUserId,
            Long followerUserId
    ) {
        notificationCreationService.createIfEnabled(
                followedUserId,
                followerUserId,
                NotificationType.FOLLOW, // 사용자
                NotificationTargetType.USER,
                followerUserId,
                "새로운 팔로워가 생겼습니다."
        );
    }

    public void createNewReviewNotification(
            Long followerUserId,
            Long reviewAuthorId,
            Long reviewId
    ) {
        notificationCreationService.createIfEnabled(
                followerUserId,
                reviewAuthorId,
                NotificationType.NEW_REVIEW, // 리뷰
                NotificationTargetType.REVIEW,
                reviewId,
                "팔로우한 사용자가 새 리뷰를 작성했습니다."
        );
    }
}