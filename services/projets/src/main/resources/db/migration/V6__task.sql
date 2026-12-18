-- Story C04: tasks of a project; states of the task state diagram (TO_DO by default).
CREATE TABLE task (
    id          UUID PRIMARY KEY,
    project_id  UUID          NOT NULL REFERENCES project (id),
    title       VARCHAR(200)  NOT NULL,
    description VARCHAR(2000),
    assignee_id UUID,
    status      VARCHAR(20)   NOT NULL DEFAULT 'TO_DO'
        CHECK (status IN ('TO_DO', 'IN_PROGRESS', 'IN_REVIEW', 'DONE'))
);

CREATE INDEX task_project_idx ON task (project_id);
CREATE INDEX task_assignee_idx ON task (assignee_id);
