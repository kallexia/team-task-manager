CREATE TABLE task_comments (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,

    task_id BIGINT NOT NULL,

    content VARCHAR(2000) NOT NULL,

    created_by_id VARCHAR(255) NOT NULL,

    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_task_comments_task
        FOREIGN KEY (task_id)
        REFERENCES tasks(id)
        ON DELETE CASCADE,

    CONSTRAINT chk_task_comments_content
        CHECK (CHAR_LENGTH(BTRIM(content)) > 0)
);

CREATE INDEX idx_task_comments_task_created
    ON task_comments (task_id, created_at, id);