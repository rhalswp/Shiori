ALTER TABLE search_index_tasks
DROP CONSTRAINT ck_search_index_tasks_type;

ALTER TABLE search_index_tasks
    ADD CONSTRAINT ck_search_index_tasks_type
        CHECK (
            document_type IN (
                              'BOOK',
                              'REVIEW',
                              'USER',
                              'HASHTAG'
                )
            );