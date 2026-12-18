CREATE TABLE task_status_history (

    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,

    task_id BIGINT NOT NULL,

    previous_status VARCHAR(20) NOT NULL,

    new_status VARCHAR(20) NOT NULL,

    changed_by_id VARCHAR(255) NOT NULL,

    changed_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_task_status_history_task
        FOREIGN KEY (task_id)
        REFERENCES tasks(id)
        ON DELETE CASCADE,

    CONSTRAINT chk_history_previous_status
        CHECK (previous_status IN (
            'TODO', 'IN_PROGRESS', 'BLOCKED', 'DONE'
        )),

    CONSTRAINT chk_history_new_status
        CHECK (new_status IN (
            'TODO', 'IN_PROGRESS', 'BLOCKED', 'DONE'
        )),

    CONSTRAINT chk_history_status_changed
        CHECK (previous_status <> new_status)
);

CREATE INDEX idx_task_status_history_task_changed
    ON task_status_history (task_id, changed_at DESC, id DESC);