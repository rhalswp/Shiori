ALTER TABLE notification_settings
    ADD COLUMN version BIGINT NOT NULL DEFAULT 0;
/* 기존 데이터도 version = 0으로 초기화 */