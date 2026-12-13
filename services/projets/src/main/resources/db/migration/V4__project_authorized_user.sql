-- Rule R8: users authorized by name on a CONFIDENTIAL project (filled by story A06).
CREATE TABLE project_authorized_user (
    project_id UUID NOT NULL REFERENCES project (id),
    user_id    UUID NOT NULL,
    PRIMARY KEY (project_id, user_id)
);
