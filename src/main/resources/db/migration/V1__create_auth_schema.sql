CREATE TABLE genres (
                        id BIGSERIAL PRIMARY KEY,
                        code SMALLINT NOT NULL,
                        name VARCHAR(30) NOT NULL,
                        display_order INTEGER NOT NULL DEFAULT 0,

                        CONSTRAINT ck_genres_code
                            CHECK (code = -1 OR code BETWEEN 0 AND 9)
);

CREATE UNIQUE INDEX ux_genres_code
    ON genres (code);

CREATE UNIQUE INDEX ux_genres_name
    ON genres (name);


CREATE TABLE emotions (
                          id BIGSERIAL PRIMARY KEY,
                          name VARCHAR(30) NOT NULL,
                          emoji VARCHAR(10),
                          display_order INTEGER NOT NULL DEFAULT 0,
                          created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
                          updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE UNIQUE INDEX ux_emotions_name
    ON emotions (name);


CREATE TABLE users (
                       id BIGSERIAL PRIMARY KEY,
                       email VARCHAR(255) NOT NULL,
                       password VARCHAR(255),
                       nickname VARCHAR(20) NOT NULL,
                       profile_image_url VARCHAR(500),
                       bio VARCHAR(100),
                       provider VARCHAR(20) NOT NULL DEFAULT 'LOCAL',
                       provider_id VARCHAR(255),
                       birth_year SMALLINT NOT NULL,
                       gender VARCHAR(10) NOT NULL DEFAULT 'NONE',
                       monthly_goal INTEGER NOT NULL DEFAULT 1,
                       role VARCHAR(20) NOT NULL DEFAULT 'USER',
                       follower_count INTEGER NOT NULL DEFAULT 0,
                       following_count INTEGER NOT NULL DEFAULT 0,
                       created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
                       updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
                       deleted_at TIMESTAMPTZ,

                       CONSTRAINT ck_users_auth CHECK (
                           (
                               provider = 'LOCAL'
                                   AND password IS NOT NULL
                                   AND provider_id IS NULL
                               )
                               OR
                           (
                               provider <> 'LOCAL'
                                   AND password IS NULL
                                   AND provider_id IS NOT NULL
                               )
                           ),

                       CONSTRAINT ck_users_goal
                           CHECK (monthly_goal BETWEEN 1 AND 99),

                       CONSTRAINT ck_users_gender
                           CHECK (gender IN ('MALE', 'FEMALE', 'NONE')),

                       CONSTRAINT ck_users_role
                           CHECK (role IN ('USER', 'ADMIN'))
);

CREATE UNIQUE INDEX ux_users_email
    ON users (email);

CREATE UNIQUE INDEX ux_users_nickname
    ON users (nickname);

CREATE UNIQUE INDEX ux_users_provider
    ON users (provider, provider_id)
    WHERE provider <> 'LOCAL';


CREATE TABLE user_genres (
                             user_id BIGINT NOT NULL,
                             genre_id BIGINT NOT NULL,

                             CONSTRAINT pk_user_genres
                                 PRIMARY KEY (user_id, genre_id),

                             CONSTRAINT fk_user_genres_user
                                 FOREIGN KEY (user_id)
                                     REFERENCES users (id)
                                     ON DELETE CASCADE,

                             CONSTRAINT fk_user_genres_genre
                                 FOREIGN KEY (genre_id)
                                     REFERENCES genres (id)
);


CREATE TABLE user_emotions (
                               user_id BIGINT NOT NULL,
                               emotion_id BIGINT NOT NULL,

                               CONSTRAINT pk_user_emotions
                                   PRIMARY KEY (user_id, emotion_id),

                               CONSTRAINT fk_user_emotions_user
                                   FOREIGN KEY (user_id)
                                       REFERENCES users (id)
                                       ON DELETE CASCADE,

                               CONSTRAINT fk_user_emotions_emotion
                                   FOREIGN KEY (emotion_id)
                                       REFERENCES emotions (id)
);


CREATE TABLE notification_settings (
                                       user_id BIGINT PRIMARY KEY,
                                       like_enabled BOOLEAN NOT NULL DEFAULT true,
                                       comment_enabled BOOLEAN NOT NULL DEFAULT true,
                                       reply_enabled BOOLEAN NOT NULL DEFAULT true,
                                       follow_enabled BOOLEAN NOT NULL DEFAULT true,
                                       new_review_enabled BOOLEAN NOT NULL DEFAULT true,

                                       CONSTRAINT fk_notification_settings_user
                                           FOREIGN KEY (user_id)
                                               REFERENCES users (id)
                                               ON DELETE CASCADE
);