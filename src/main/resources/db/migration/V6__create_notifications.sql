CREATE TABLE notifications (
                               id BIGSERIAL PRIMARY KEY,

                               recipient_user_id BIGINT NOT NULL,
                               actor_user_id BIGINT NOT NULL,

                               type VARCHAR(20) NOT NULL,
                               target_type VARCHAR(20) NOT NULL,
                               target_id BIGINT NOT NULL,

                               message VARCHAR(300) NOT NULL,
                               read_at TIMESTAMPTZ,
                               created_at TIMESTAMPTZ NOT NULL DEFAULT now(),

                               CONSTRAINT fk_notifications_recipient
                                   FOREIGN KEY (recipient_user_id)
                                       REFERENCES users (id)
                                       ON DELETE CASCADE,

                               CONSTRAINT fk_notifications_actor
                                   FOREIGN KEY (actor_user_id)
                                       REFERENCES users (id)
                                       ON DELETE CASCADE,

                               CONSTRAINT ck_notifications_type
                                   CHECK (
                                       type IN (
                                                'LIKE', --리뷰 ID
                                                'COMMENT', --리뷰 ID
                                                'REPLY', --댓글 ID
                                                'FOLLOW', --사용자 ID
                                                'NEW_REVIEW' --리뷰 ID
                                           )
                                       ),

                               CONSTRAINT ck_notifications_target_type
                                   CHECK (
                                       target_type IN (
                                                       'REVIEW',
                                                       'COMMENT',
                                                       'USER'
                                           )
                                       )
);

CREATE INDEX ix_notifications_recipient_created
    ON notifications (recipient_user_id, created_at DESC);

CREATE INDEX ix_notifications_recipient_unread
    ON notifications (recipient_user_id, read_at, created_at DESC);