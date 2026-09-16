INSERT INTO genres (
    code,
    name,
    display_order
)
VALUES
    (0, '총류', 1),
    (1, '철학', 2),
    (2, '종교', 3),
    (3, '사회과학', 4),
    (4, '자연과학', 5),
    (5, '기술과학', 6),
    (6, '예술', 7),
    (7, '언어', 8),
    (8, '문학', 9),
    (9, '역사', 10),
    (-1, '미분류', 99);

INSERT INTO emotions (
    name,
    emoji,
    display_order
)
VALUES
    ('위로', NULL, 1),
    ('공감', NULL, 2),
    ('감동', NULL, 3),
    ('즐거움', NULL, 4),
    ('설렘', NULL, 5),
    ('긴장', NULL, 6),
    ('슬픔', NULL, 7),
    ('두려움', NULL, 8),
    ('호기심', NULL, 9),
    ('영감', NULL, 10),
    ('동기부여', NULL, 11),
    ('사색', NULL, 12);